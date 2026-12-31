package com.pet.fulfillment.mq;

import com.pet.boarding.entity.Keeper;
import com.pet.boarding.mapper.KeeperMapper;
import com.pet.config.RabbitMQConfig;
import com.pet.operation.entity.Notification;
import com.pet.operation.service.NotificationService;
import com.pet.order.entity.PetOrder;
import com.pet.order.mapper.OrderMapper;
import com.pet.pet.entity.CareRecord;
import com.pet.pet.mapper.CareRecordMapper;
import com.pet.pet.service.CareRecordTypeLabel;
import com.rabbitmq.client.Channel;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/**
 * 【消费者】care.record.notify 队列
 *
 * 生产者：MessageSender.sendCareRecordNotification()，照护动态写入事务提交后投递记录ID。
 * 业务作用：消费护理记录ID，为订单对应的宠物主创建「照护动态更新」站内通知（SSE 实时推送由通知服务负责）。
 * 异常处理：处理失败 nack 且不重新入队，由 DLX 转入 care.record.notify.dead。
 * 注意事项：消息只带记录ID，标题/内容/宠物主以数据库当前值为准，避免消息体数据过期。
 * shortcut: MQ 至少一次投递，极端重投会产生重复通知；升级时机：接入幂等键或唯一索引后改 INSERT IGNORE
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class CareRecordNotificationListener {

    private static final String TITLE = "照护动态更新";
    private static final String TYPE = "care_record";

    private final CareRecordMapper careRecordMapper;
    private final OrderMapper orderMapper;
    private final KeeperMapper keeperMapper;
    private final NotificationService notificationService;

    @RabbitListener(queues = RabbitMQConfig.QUEUE_CARE_RECORD_NOTIFY)
    public void handleCareRecordNotification(String recordId, Message message, Channel channel) {
        long deliveryTag = message.getMessageProperties().getDeliveryTag();
        try {
            process(recordId);
            channel.basicAck(deliveryTag, false);
        } catch (Exception e) {
            log.error("处理照护动态通知失败，将转入死信队列: {}", recordId, e);
            try {
                channel.basicNack(deliveryTag, false, false);
            } catch (Exception nackError) {
                log.error("照护动态通知 nack 失败: {}", recordId, nackError);
            }
        }
    }

    /**
     * 按记录ID查询订单宠物主并创建通知；记录或宠物主缺失时静默跳过。
     */
    private void process(String recordId) {
        Long id = Long.valueOf(recordId);
        CareRecord record = careRecordMapper.selectById(id);
        if (record == null) {
            log.warn("照护动态通知跳过：记录不存在, id={}", id);
            return;
        }
        PetOrder order = record.getOrder_id_wsh() == null ? null : orderMapper.selectById(record.getOrder_id_wsh());
        Long ownerId = order == null ? null : order.getOwner_id_wsh();
        if (ownerId == null) {
            log.warn("照护动态通知跳过：订单或宠物主缺失, recordId={}", id);
            return;
        }
        Notification notification = new Notification();
        notification.setUser_id_wsh(ownerId);
        notification.setSender_id_wsh(resolveSenderId(record));
        notification.setTitle_wsh(TITLE);
        notification.setContent_wsh(buildContent(record));
        notification.setType_wsh(TYPE);
        notification.setRelated_id_wsh(record.getOrder_id_wsh());
        notificationService.create(notification);
    }

    /** 通知触发者：记录所属看护者对应的用户ID，查不到则为空 */
    private Long resolveSenderId(CareRecord record) {
        if (record.getKeeper_id_wsh() == null) {
            return null;
        }
        Keeper keeper = keeperMapper.selectById(record.getKeeper_id_wsh());
        return keeper == null ? null : keeper.getUser_id_wsh();
    }

    private String buildContent(CareRecord record) {
        return "[" + CareRecordTypeLabel.labelOf(record.getType_wsh()) + "] "
                + defaultText(record.getContent_wsh(), "上传了新的照护照片");
    }

    private String defaultText(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }
}
