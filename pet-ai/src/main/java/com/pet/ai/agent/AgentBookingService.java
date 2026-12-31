package com.pet.ai.agent;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.pet.boarding.dto.AddressCreateRequestDTO;
import com.pet.boarding.dto.ServiceProductDetailVO;
import com.pet.boarding.service.ServiceAvailabilityService;
import com.pet.boarding.service.ServiceItemService;
import com.pet.common.BookingUnit;
import com.pet.common.BusinessException;
import com.pet.marketing.service.CouponService;
import com.pet.order.dto.OrderCreateRequestDTO;
import com.pet.order.dto.OrderPreviewRequestDTO;
import com.pet.order.dto.OrderQuoteDTO;
import com.pet.order.service.OrderService;
import com.pet.pet.dto.PetDTO;
import com.pet.pet.service.PetService;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.BeanUtils;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/** 只有确认接口能消费报价，工具无法访问确认凭证、联系人或付款。 */
@Service
@RequiredArgsConstructor
public class AgentBookingService {
    private final PetService pets;
    private final ServiceItemService services;
    private final ServiceAvailabilityService availability;
    private final OrderService orders;
    private final CouponService coupons;
    private final StringRedisTemplate redis;
    private final ObjectMapper json;

    public record Coupon(Long id_wsh, String name_wsh, BigDecimal threshold_wsh, BigDecimal amount_wsh) {}
    public record Preview(UUID token_wsh, String pet_wsh, String merchant_wsh, String service_wsh, OrderQuoteDTO quote_wsh,
                          List<Coupon> coupons_wsh, Long coupon_id_wsh) {}
    public record ChangeCoupon(@NotNull UUID token_wsh, Long coupon_id_wsh) {}
    public record Confirm(@NotNull UUID token_wsh, @NotBlank @Size(max = 50) String contact_wsh,
                          @NotBlank @Pattern(regexp = AddressCreateRequestDTO.PHONE_PATTERN) String phone_wsh) {}
    private record Draft(OrderPreviewRequestDTO request, BigDecimal amount) {}

    String slots(long serviceId, LocalDate date) {
        var day = availability.getAvailability(serviceId, date, date, null).getDays_wsh().get(0);
        if (!Boolean.TRUE.equals(day.getBookable_wsh())) return "当天不可预约";
        return "营业窗口及可选开始时刻（以报价校验为准）：" + day.getWindows_wsh().stream()
                .map(w -> w.getStart_wsh() + " 至 " + w.getEnd_wsh() + " " + w.getSlots_wsh()).toList();
    }

    Preview preview(Long user, long petId, long serviceId, LocalDateTime start, int quantity, LocalDateTime pickup) {
        ServiceProductDetailVO service = services.getPublicDetail(serviceId);
        var date = start.toLocalDate();
        var schedule = availability.getAvailability(serviceId, date, date, null);
        var day = schedule.getDays_wsh().get(0);
        boolean night = BookingUnit.NIGHT.equals(schedule.getUnit_wsh());
        if (quantity < 1 || !Boolean.TRUE.equals(day.getBookable_wsh())
                || !date.plusDays(night ? quantity : 0).isBefore(LocalDate.now().plusDays(schedule.getBooking_window_days_wsh()))) {
            throw new BusinessException(400, "数量或日期不在可预约范围内");
        }
        var request = new OrderPreviewRequestDTO();
        request.setPet_id_wsh(petId);
        request.setService_id_wsh(serviceId);
        request.setMerchant_id_wsh(service.getMerchant_id_wsh());
        request.setService_version_wsh(service.getService_version_wsh());
        request.setExpected_unit_price_wsh(service.getPrice_wsh());
        request.setBilling_unit_wsh(schedule.getUnit_wsh());
        request.setQuantity_wsh(quantity);
        if (night) {
            request.setStart_date_wsh(date);
            request.setDelivery_time_wsh(start);
            request.setPickup_time_wsh(pickup);
        } else {
            boolean available = day.getWindows_wsh().stream().flatMap(w -> w.getSlots_wsh().stream())
                    .map(LocalDateTime::parse).anyMatch(start::equals);
            if (!available) throw new BusinessException(400, "请选择可预约的开始时刻");
            request.setStart_time_wsh(start);
        }
        return quote(user, request, service);
    }

    private Preview quote(Long user, OrderPreviewRequestDTO request, ServiceProductDetailVO service) {
        OrderQuoteDTO quote = orders.previewOrder(user, request);
        PetDTO pet = pets.getPetsByOwner(user).stream().filter(p -> p.getId_wsh().equals(request.getPet_id_wsh()))
                .findFirst().orElseThrow(() -> new BusinessException(400, "请重新选择宠物"));
        List<Coupon> options = coupons.listAvailableCoupons(user, request.getMerchant_id_wsh(), quote.getTotal_amount_wsh())
                .stream().map(c -> new Coupon(c.getId_wsh(), c.getName_wsh(),
                        c.getThreshold_amount_wsh(), c.getDiscount_amount_template_wsh())).toList();
        request.setEnd_time_wsh(quote.getPickup_time_wsh());
        request.setPickup_time_wsh(quote.getPickup_time_wsh());
        UUID token = UUID.randomUUID();
        try {
            String value = json.writeValueAsString(new Draft(request, quote.getFinal_amount_wsh()));
            redis.opsForValue().set(key(user, token), value, Duration.ofMinutes(10));
        } catch (JsonProcessingException ex) {
            throw new IllegalStateException("无法保存预约预览", ex);
        }
        return new Preview(token, pet.getName_wsh(), service.getMerchant_name_wsh(), service.getName_wsh(),
                quote, options, request.getUser_coupon_id_wsh());
    }

    public Preview changeCoupon(Long user, ChangeCoupon body) {
        var request = consume(user, body.token_wsh()).request();
        request.setUser_coupon_id_wsh(body.coupon_id_wsh());
        return quote(user, request, services.getPublicDetail(request.getService_id_wsh()));
    }

    public Long confirm(Long user, Confirm body) {
        Draft draft = consume(user, body.token_wsh());
        var order = new OrderCreateRequestDTO();
        BeanUtils.copyProperties(draft.request(), order);
        order.setExpected_final_amount_wsh(draft.amount());
        order.setEmergency_contact_name_wsh(body.contact_wsh().trim());
        order.setEmergency_contact_phone_wsh(body.phone_wsh().trim());
        return orders.createOrder(user, order).getId_wsh();
    }

    private String key(Long user, UUID token) {
        return "agent:booking:" + user + ":" + token;
    }

    private Draft consume(Long user, UUID token) {
        String value = redis.opsForValue().getAndDelete(key(user, token));
        if (value == null) throw new BusinessException(409, "预约预览已失效或已提交，请先查看我的订单");
        try {
            return json.readValue(value, Draft.class);
        } catch (JsonProcessingException ex) {
            throw new BusinessException(409, "请重新获取预约预览");
        }
    }
}
