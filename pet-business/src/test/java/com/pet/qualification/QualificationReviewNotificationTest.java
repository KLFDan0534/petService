package com.pet.qualification;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.pet.operation.service.ReviewResultNotifier;
import com.pet.qualification.entity.Qualification;
import com.pet.qualification.mapper.QualificationMapper;
import com.pet.qualification.service.QualificationService;
import com.pet.qualification.service.impl.QualificationServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class QualificationReviewNotificationTest {

    @Mock private QualificationMapper qualificationMapper;
    @Mock private ReviewResultNotifier reviewResultNotifier;

    private QualificationServiceImpl service() {
        return new QualificationServiceImpl(qualificationMapper, reviewResultNotifier);
    }

    private Qualification pendingQualification() {
        Qualification q = new Qualification();
        q.setId_wsh(5L);
        q.setUser_id_wsh(7L);
        q.setTitle_wsh("营业执照");
        q.setStatus_wsh(QualificationService.STATUS_PENDING);
        return q;
    }

    @Test
    void approveNotifiesApplicant() {
        Qualification q = pendingQualification();
        when(qualificationMapper.selectById(5L)).thenReturn(q);

        service().approve(5L, 1L);

        verify(reviewResultNotifier).notifyResult(7L, 5L, "资质「营业执照」", true, null);
    }

    @Test
    void rejectNotifiesApplicantWithReason() {
        Qualification q = pendingQualification();
        when(qualificationMapper.selectById(5L)).thenReturn(q);

        service().reject(5L, 1L, "证件过期");

        verify(reviewResultNotifier).notifyResult(7L, 5L, "资质「营业执照」", false, "证件过期");
    }

    @Test
    void keeperApprovalTriggeredQualificationSyncDoesNotSendDuplicateNotification() {
        Qualification q = pendingQualification();
        when(qualificationMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(q));

        service().approvePendingByOwner(QualificationService.OWNER_TYPE_KEEPER, 10L, 1L);

        verify(qualificationMapper).updateById(q);
        verify(reviewResultNotifier, never()).notifyResult(any(), any(), any(), anyBoolean(), any());
    }
}
