package com.pet.ai.agent;

import com.pet.common.BusinessException;
import dev.langchain4j.agent.tool.P;
import dev.langchain4j.agent.tool.Tool;
import dev.langchain4j.agent.tool.ToolMemoryId;
import lombok.RequiredArgsConstructor;

import java.time.DateTimeException;
import java.time.LocalDate;
import java.time.LocalDateTime;

/** 每轮独立，确认凭证只经 SSE 发送给本人，绝不返回给模型。 */
@RequiredArgsConstructor
public class AgentBookingTools {
    private final AgentBookingService bookings;
    private AgentBookingService.Preview preview;

    AgentBookingService.Preview preview() {
        return preview;
    }

    @Tool("查询该服务指定日期的营业窗口与可预约时段")
    public String checkAvailability(@P("服务ID") long serviceId, @P("日期 yyyy-MM-dd") String date) {
        try {
            return bookings.slots(serviceId, LocalDate.parse(date));
        } catch (DateTimeException | BusinessException ex) {
            return "无法查询：" + ex.getMessage();
        }
    }

    @Tool("校验预约并生成可选券的报价卡片，不会下单。先确定宠物、服务和日期，按次/小时从可预约时段选择开始时刻。")
    public String previewOrder(@ToolMemoryId Long userId, @P("宠物ID") long petId, @P("服务ID") long serviceId,
                               @P("开始 yyyy-MM-ddTHH:mm，寄养默认14:00") String start,
                               @P("夜数，或按次固定1，或按小时服务的时段数") int quantity,
                               @P(value = "寄养接走 yyyy-MM-ddTHH:mm，可省略", required = false) String pickup) {
        preview = null;
        try {
            preview = bookings.preview(userId, petId, serviceId, LocalDateTime.parse(start), quantity,
                    pickup == null || pickup.isBlank() ? null : LocalDateTime.parse(pickup));
            var q = preview.quote_wsh();
            return "未下单，已生成预约预览：" + preview.pet_wsh() + "，" + preview.merchant_wsh() + "，" + preview.service_wsh()
                    + "，" + q.getDelivery_time_wsh() + " 至 " + q.getPickup_time_wsh() + "，应付 "
                    + q.getFinal_amount_wsh() + " 元，可选券 " + preview.coupons_wsh().size() + " 张。";
        } catch (DateTimeException | BusinessException ex) {
            return "预览失败：" + ex.getMessage();
        }
    }
}
