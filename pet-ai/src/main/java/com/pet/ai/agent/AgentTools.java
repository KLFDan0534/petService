package com.pet.ai.agent;

import com.pet.boarding.dto.ServiceItemDTO;
import com.pet.boarding.dto.ServiceItemQueryDTO;
import com.pet.boarding.dto.ServiceQueryResultVO;
import com.pet.boarding.entity.ServiceItem;
import com.pet.boarding.service.ServiceItemService;
import com.pet.common.BookingUnit;
import com.pet.common.BusinessException;
import com.pet.order.dto.OrderDTO;
import com.pet.order.dto.OrderPreviewRequestDTO;
import com.pet.order.dto.OrderQuoteDTO;
import com.pet.order.service.OrderService;
import com.pet.pet.dto.PetDTO;
import com.pet.pet.service.PetService;
import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;
import dev.langchain4j.agent.tool.ToolMemoryId;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.util.List;

/**
 * Agent 的工具集合：每个带 @Tool 的方法都会被 AiServices 自动注册给模型。
 * <p>
 * 本类是 Spring 单例，依赖的 Service 全部由构造器注入，后续要加别的模块服务直接加构造器参数即可。
 * 当前用户 ID 通过 {@code @ToolMemoryId} 从 AiService 的 {@code @MemoryId} 参数传入，
 * 不会出现在给模型的工具参数清单里，因此模型无法伪造用户身份。
 */
@Component
@RequiredArgsConstructor
public class AgentTools {

    private final PetService petService;
    private final ServiceItemService serviceItemService;
    private final OrderService orderService;

    // 手动构造方法
/*    public AgentTools(PetService petService, ServiceItemService serviceItemService, OrderService orderService) {
        this.petService = petService;
        this.serviceItemService = serviceItemService;
        this.orderService = orderService;
    }*/

    @Tool("查询当前登录用户自己的宠物列表，返回宠物ID、名字、类型、品种、年龄。用户提到「我的宠物」「我家猫/狗」时先调用。")
    public String listMyPets(@ToolMemoryId Long userId) {
        List<PetDTO> pets = petService.getPetsByOwner(userId);
        if (pets == null || pets.isEmpty()) {
            return "当前用户还没有登记宠物。";
        }
        StringBuilder sb = new StringBuilder("当前用户的宠物：\n");
        for (PetDTO pet : pets) {
            sb.append("- petId=").append(pet.getId_wsh())
                    .append("，名字=").append(pet.getName_wsh())
                    .append("，类型=").append(pet.getType_wsh());
            if (pet.getBreed_wsh() != null && !pet.getBreed_wsh().isBlank()) {
                sb.append("，品种=").append(pet.getBreed_wsh());
            }
            if (pet.getAge_wsh() != null) {
                sb.append("，年龄=").append(pet.getAge_wsh()).append("岁");
            }
            sb.append('\n');
        }
        return sb.toString();
    }

    @Tool("按关键词搜索平台已上架的服务（如寄养、洗澡），返回服务ID、名称、价格、计费单位、商家。用户问有什么服务或价格时调用。")
    public String searchServices(@ToolMemoryId Long userId,
            @P(value = "服务关键词，如：寄养、洗澡、美容；不传则返回最新上架的服务", required = false) String keyword) {
        ServiceItemQueryDTO query = new ServiceItemQueryDTO();
        if (keyword != null && !keyword.isBlank()) {
            query.setKeyword_wsh(keyword.trim());
        }
        query.setPage_wsh(1);
        query.setSize_wsh(5);

        ServiceQueryResultVO result = serviceItemService.queryPublic(query);
        List<ServiceItemDTO> items = result == null ? null : result.getItems_wsh();
        if (items == null || items.isEmpty()) {
            return keyword == null || keyword.isBlank()
                    ? "平台暂时没有上架的服务。"
                    : "没有找到与「" + keyword + "」匹配的服务。";
        }
        StringBuilder sb = new StringBuilder("找到的服务（最多展示5条）：\n");
        for (ServiceItemDTO item : items) {
            sb.append("- serviceId=").append(item.getId_wsh())
                    .append("，名称=").append(item.getName_wsh())
                    .append("，价格=").append(item.getPrice_wsh()).append("元/").append(unitLabel(item.getUnit_wsh()))
                    .append("，计费单位=").append(item.getUnit_wsh());
            if (item.getMerchant_name_wsh() != null) {
                sb.append("，商家=").append(item.getMerchant_name_wsh());
            }
            sb.append('\n');
        }
        return sb.toString();
    }

    @Tool("按夜寄养的价格预览（只报价，不创建订单）。需要宠物ID、服务ID、入住日期和夜数，金额以后端报价为准。")
    public String previewOrder(@ToolMemoryId Long userId,
            @P("宠物ID，来自 listMyPets 的结果") long petId,
            @P("按夜寄养服务的ID，来自 searchServices 的结果") long serviceId,
            @P("入住日期，格式 yyyy-MM-dd") String checkinDate,
            @P("寄养夜数，正整数") int nights) {
        if (nights < 1) {
            throw new BusinessException(400, "寄养夜数必须大于 0");
        }
        if (checkinDate == null) {
            throw new BusinessException(400, "入住日期格式应为 yyyy-MM-dd");
        }
        LocalDate checkin;
        try {
            checkin = LocalDate.parse(checkinDate);
        } catch (Exception e) {
            throw new BusinessException(400, "入住日期格式应为 yyyy-MM-dd");
        }

        ServiceItem service = serviceItemService.getById(serviceId);
        if (!BookingUnit.NIGHT.equals(BookingUnit.normalize(service.getUnit_wsh()))) {
            return "服务「" + service.getName_wsh() + "」的计费单位是 " + service.getUnit_wsh()
                    + "，目前报价工具只支持按夜（night）寄养服务。";
        }

        OrderPreviewRequestDTO request = new OrderPreviewRequestDTO();
        request.setPet_id_wsh(petId);
        request.setService_id_wsh(serviceId);
        request.setBilling_unit_wsh(BookingUnit.NIGHT);
        request.setStart_date_wsh(checkin);
        request.setEnd_date_wsh(checkin.plusDays(nights));
        request.setQuantity_wsh(nights);

        OrderQuoteDTO quote = orderService.previewOrder(userId, request);
        return "报价结果（仅预览，未创建订单）：\n"
                + "- 服务：" + service.getName_wsh() + "\n"
                + "- 入住日期：" + quote.getStart_date_wsh() + "，离店日期：" + quote.getEnd_date_wsh() + "\n"
                + "- 夜数：" + quote.getQuantity_wsh() + "\n"
                + "- 单价：" + quote.getUnit_price_wsh() + " 元/夜\n"
                + "- 原价：" + quote.getTotal_amount_wsh() + " 元\n"
                + "- 优惠：" + quote.getDiscount_wsh() + " 元\n"
                + "- 预计实付：" + quote.getFinal_amount_wsh() + " 元";
    }

    @Tool("查询当前登录用户最近的订单，返回订单号、服务、宠物、日期、状态、实付金额。用户问「我的订单」「之前下过什么单」时调用。")
    public String listMyOrders(@ToolMemoryId Long userId) {
        List<OrderDTO> orders = orderService.listByOwner(userId);
        if (orders == null || orders.isEmpty()) {
            return "当前用户还没有订单。";
        }
        int limit = Math.min(orders.size(), 5);
        StringBuilder sb = new StringBuilder("最近的订单（最多展示5条）：\n");
        for (int i = 0; i < limit; i++) {
            OrderDTO order = orders.get(i);
            sb.append("- 订单号=").append(order.getOrder_no_wsh())
                    .append("，服务=").append(order.getService_name_wsh())
                    .append("，宠物=").append(order.getPet_name_wsh())
                    .append("，日期=").append(order.getStart_date_wsh()).append("~").append(order.getEnd_date_wsh())
                    .append("，状态=").append(order.getStatus_wsh())
                    .append("，实付=").append(order.getFinal_amount_wsh()).append("元\n");
        }
        return sb.toString();
    }

    private String unitLabel(String unit) {
        if (BookingUnit.NIGHT.equals(unit)) return "夜";
        if (BookingUnit.HOUR.equals(unit)) return "小时";
        if (BookingUnit.SESSION.equals(unit)) return "次";
        return unit == null ? "" : unit;
    }
}
