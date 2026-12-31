package com.pet.operation.listener;

import com.pet.operation.service.ReviewResultNotifier;
import com.pet.system.event.RealNameReviewResultEvent;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.mockito.Mockito.verify;

@ExtendWith(MockitoExtension.class)
class RealNameReviewNotifierTest {

    @Mock private ReviewResultNotifier reviewResultNotifier;

    @Test
    void forwardsRealNameReviewResultToApplicant() {
        RealNameReviewNotifier notifier = new RealNameReviewNotifier(reviewResultNotifier);

        notifier.onRealNameReviewed(new RealNameReviewResultEvent(7L, 1L, false, "证件照片模糊"));

        verify(reviewResultNotifier).notifyResult(7L, 7L, "实名认证", false, "证件照片模糊");
    }
}
