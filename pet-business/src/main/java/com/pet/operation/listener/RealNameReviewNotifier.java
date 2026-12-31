package com.pet.operation.listener;

import com.pet.operation.service.ReviewResultNotifier;
import com.pet.system.event.RealNameReviewResultEvent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

/**
 * 实名认证审核结果通知监听器。
 * <p>
 * 业务作用：pet-core 发布 {@link RealNameReviewResultEvent} 且事务提交后，
 * 给申请人写一条站内通知（通过/驳回及原因）。
 * 异常处理：任何异常只记录日志，不影响审核主流程。
 */
@Component
@Slf4j
@RequiredArgsConstructor
public class RealNameReviewNotifier {

    private final ReviewResultNotifier reviewResultNotifier;

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void onRealNameReviewed(RealNameReviewResultEvent event) {
        try {
            reviewResultNotifier.notifyResult(event.userId(), event.userId(),
                    "实名认证", event.approved(), event.remark());
        } catch (Exception e) {
            log.warn("实名认证审核结果通知发送失败，用户ID: {}", event.userId(), e);
        }
    }
}
