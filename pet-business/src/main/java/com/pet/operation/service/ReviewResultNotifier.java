package com.pet.operation.service;

import com.pet.common.AfterCommit;
import com.pet.operation.entity.Notification;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

/**
 * 审核结果站内通知。
 * <p>
 * 业务作用：商家入驻、看护者入驻、资质、客服申请、实名认证等审核结束后，
 * 在事务提交后给申请人写一条站内通知（通过/驳回及驳回原因）。
 * 通知属于副作用：任何异常只记录日志，不影响审核主流程。
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class ReviewResultNotifier {

    private final NotificationService notificationService;

    /**
     * 给申请人发送审核结果通知。
     *
     * @param userId      接收人（申请人）用户 ID
     * @param relatedId   关联业务 ID
     * @param subject     审核事项，如「商家入驻申请」「资质「营业执照」」
     * @param approved    true=审核通过，false=审核未通过
     * @param rejectReason 驳回原因，可为空
     */
    public void notifyResult(Long userId, Long relatedId, String subject, boolean approved, String rejectReason) {
        if (userId == null) {
            return;
        }
        AfterCommit.run(() -> {
            try {
                Notification notification = new Notification();
                notification.setUser_id_wsh(userId);
                notification.setTitle_wsh(subject + (approved ? "审核通过" : "审核未通过"));
                String content;
                if (approved) {
                    content = "您的" + subject + "已审核通过，请登录平台查看。";
                } else if (rejectReason != null && !rejectReason.isBlank()) {
                    content = "您的" + subject + "未通过审核，原因：" + rejectReason.trim() + "。请修改后重新提交。";
                } else {
                    content = "您的" + subject + "未通过审核，请登录平台查看并修改后重新提交。";
                }
                notification.setContent_wsh(content);
                notification.setType_wsh("review");
                notification.setRelated_id_wsh(relatedId);
                notification.setIs_read_wsh(0);
                notificationService.create(notification);
            } catch (Exception e) {
                log.warn("发送审核结果通知失败: userId={}, subject={}", userId, subject, e);
            }
        });
    }
}
