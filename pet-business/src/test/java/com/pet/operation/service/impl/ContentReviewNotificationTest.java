package com.pet.operation.service.impl;

import com.pet.common.BusinessException;
import com.pet.operation.entity.ContentReview;
import com.pet.operation.entity.Notification;
import com.pet.operation.mapper.ContentReviewMapper;
import com.pet.operation.service.NotificationService;
import com.pet.operation.service.RoleRecipientResolver;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ContentReviewNotificationTest {

    @Mock private ContentReviewMapper contentReviewMapper;
    @Mock private RoleRecipientResolver roleRecipientResolver;
    @Mock private NotificationService notificationService;

    private ContentReviewServiceImpl service() {
        return new ContentReviewServiceImpl(contentReviewMapper, roleRecipientResolver, notificationService);
    }

    @Test
    void serviceDisputesMustUseOrderComplaints() {
        for (String type : List.of("order", "service", "merchant", " KEEPER ")) {
            var error = assertThrows(BusinessException.class, () -> service().report(type, 55L, 7L, "服务争议"));
            assertEquals(400, error.getCode());
        }
        org.mockito.Mockito.verifyNoInteractions(contentReviewMapper, roleRecipientResolver, notificationService);
    }

    @Test
    void reportNotifiesAllAdmins() {
        when(roleRecipientResolver.findActiveUserIdsByRole("ADMIN")).thenReturn(List.of(1L, 2L));

        service().report("rating", 55L, 7L, "广告刷屏");

        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(notificationService, times(2)).create(captor.capture());
        assertEquals(List.of(1L, 2L),
                captor.getAllValues().stream().map(Notification::getUser_id_wsh).toList());
        Notification notification = captor.getAllValues().get(0);
        assertEquals("新的内容举报待审核", notification.getTitle_wsh());
        assertTrue(notification.getContent_wsh().contains("一条评价"));
        assertTrue(notification.getContent_wsh().contains("广告刷屏"));
        assertEquals("report_admin", notification.getType_wsh());
    }

    @Test
    void approveNotifiesReporter() {
        ContentReview review = new ContentReview();
        review.setId_wsh(9L);
        review.setReporter_id_wsh(7L);
        review.setStatus_wsh("pending");
        when(contentReviewMapper.selectById(9L)).thenReturn(review);

        service().approve(9L, 1L, "已下架");

        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(notificationService).create(captor.capture());
        Notification notification = captor.getValue();
        assertEquals(7L, notification.getUser_id_wsh());
        assertEquals(1L, notification.getSender_id_wsh());
        assertEquals("举报处理结果", notification.getTitle_wsh());
        assertTrue(notification.getContent_wsh().contains("已核实处理"));
        assertTrue(notification.getContent_wsh().contains("已下架"));
        assertEquals("report", notification.getType_wsh());
        assertEquals(9L, notification.getRelated_id_wsh());
    }

    @Test
    void rejectNotifiesReporterWithReason() {
        ContentReview review = new ContentReview();
        review.setId_wsh(9L);
        review.setReporter_id_wsh(7L);
        review.setStatus_wsh("pending");
        when(contentReviewMapper.selectById(9L)).thenReturn(review);

        service().reject(9L, 1L, "未发现违规");

        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(notificationService).create(captor.capture());
        assertTrue(captor.getValue().getContent_wsh().contains("未通过审核"));
        assertTrue(captor.getValue().getContent_wsh().contains("未发现违规"));
    }

    @Test
    void skipsReporterNotificationWhenReporterMissing() {
        ContentReview review = new ContentReview();
        review.setId_wsh(9L);
        review.setStatus_wsh("pending");
        when(contentReviewMapper.selectById(9L)).thenReturn(review);

        service().approve(9L, 1L, null);

        verify(notificationService, never()).create(any());
    }
}
