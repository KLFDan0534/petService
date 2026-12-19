package com.pet.ai.agent;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.pet.boarding.dto.DayAvailabilityVO;
import com.pet.boarding.dto.ServiceAvailabilityVO;
import com.pet.boarding.dto.ServiceProductDetailVO;
import com.pet.boarding.service.ServiceAvailabilityService;
import com.pet.boarding.service.ServiceItemService;
import com.pet.common.BusinessException;
import com.pet.marketing.dto.UserCouponDTO;
import com.pet.marketing.service.CouponService;
import com.pet.order.dto.OrderCreateRequestDTO;
import com.pet.order.dto.OrderDTO;
import com.pet.order.dto.OrderQuoteDTO;
import com.pet.order.service.OrderService;
import com.pet.pet.dto.PetDTO;
import com.pet.pet.service.PetService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AgentBookingServiceTest {
    @Test
    @SuppressWarnings("unchecked")
    void onlyTheOwnerCanUseTheLatestCouponQuoteOnce() {
        var redis = mock(StringRedisTemplate.class);
        ValueOperations<String, String> values = mock(ValueOperations.class);
        var drafts = new HashMap<String, String>();
        when(redis.opsForValue()).thenReturn(values);
        doAnswer(call -> drafts.put(call.getArgument(0), call.getArgument(1)))
                .when(values).set(anyString(), anyString(), eq(Duration.ofMinutes(10)));
        when(values.getAndDelete(anyString())).thenAnswer(call -> drafts.remove((String) call.getArgument(0)));
        var pets = mock(PetService.class);
        var services = mock(ServiceItemService.class);
        var availability = mock(ServiceAvailabilityService.class);
        var orders = mock(OrderService.class);
        var coupons = mock(CouponService.class);
        var bookings = new AgentBookingService(pets, services, availability, orders, coupons, redis,
                new ObjectMapper().findAndRegisterModules());
        var pet = new PetDTO();
        pet.setId_wsh(2L);
        pet.setName_wsh("汤圆");
        when(pets.getPetsByOwner(1L)).thenReturn(List.of(pet));
        var service = new ServiceProductDetailVO();
        service.setMerchant_id_wsh(4L);
        service.setPrice_wsh(BigDecimal.TEN);
        when(services.getPublicDetail(3L)).thenReturn(service);
        var date = LocalDate.now().plusDays(1);
        var day = new DayAvailabilityVO();
        day.setBookable_wsh(true);
        var schedule = new ServiceAvailabilityVO();
        schedule.setDays_wsh(List.of(day));
        schedule.setBooking_window_days_wsh(91);
        schedule.setUnit_wsh("night");
        when(availability.getAvailability(3L, date, date, null)).thenReturn(schedule);
        var coupon = new UserCouponDTO();
        coupon.setId_wsh(8L);
        when(coupons.listAvailableCoupons(1L, 4L, BigDecimal.TEN)).thenReturn(List.of(coupon));
        var quote = new OrderQuoteDTO();
        quote.setTotal_amount_wsh(BigDecimal.TEN);
        quote.setFinal_amount_wsh(BigDecimal.TEN);
        quote.setPickup_time_wsh(date.plusDays(1).atTime(14, 0));
        when(orders.previewOrder(eq(1L), any())).thenReturn(quote);
        var card = bookings.preview(1L, 2L, 3L, date.atTime(14, 0), 1, null);
        assertEquals(8L, card.coupons_wsh().get(0).id_wsh());
        quote.setFinal_amount_wsh(BigDecimal.ONE);
        var revised = bookings.changeCoupon(1L, new AgentBookingService.ChangeCoupon(card.token_wsh(), 8L));
        var body = new AgentBookingService.Confirm(revised.token_wsh(), "张三", "13800000000");
        assertThrows(BusinessException.class, () -> bookings.confirm(2L, body));
        assertThrows(BusinessException.class, () -> bookings.confirm(1L,
                new AgentBookingService.Confirm(card.token_wsh(), "张三", "13800000000")));
        verify(orders, never()).createOrder(any(), any());
        var order = new OrderDTO();
        order.setId_wsh(99L);
        when(orders.createOrder(eq(1L), any())).thenReturn(order);
        assertEquals(99L, bookings.confirm(1L, body));
        assertThrows(BusinessException.class, () -> bookings.confirm(1L, body));
        var payload = ArgumentCaptor.forClass(OrderCreateRequestDTO.class);
        verify(orders).createOrder(eq(1L), payload.capture());
        assertEquals(8L, payload.getValue().getUser_coupon_id_wsh());
        assertEquals(BigDecimal.ONE, payload.getValue().getExpected_final_amount_wsh());
        assertEquals(date, payload.getValue().getStart_date_wsh());
        assertEquals("张三", payload.getValue().getEmergency_contact_name_wsh());
        day.setBookable_wsh(false);
        assertThrows(BusinessException.class, () -> bookings.preview(1L, 2L, 3L, date.atTime(14, 0), 1, null));
    }
}
