package com.pet.operation.service;

import com.pet.operation.entity.Notification;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReviewResultNotifierTest {

    @Mock private NotificationService notificationService;

    private ReviewResultNotifier notifier() {
        return new ReviewResultNotifier(notificationService);
    }

    @Test
    void sendsApprovedNotification() {
        notifier().notifyResult(7L, 100L, "商家入驻申请", true, null);

        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(notificationService).create(captor.capture());
        Notification notification = captor.getValue();
        assertEquals(7L, notification.getUser_id_wsh());
        assertEquals("商家入驻申请审核通过", notification.getTitle_wsh());
        assertTrue(notification.getContent_wsh().contains("已审核通过"));
        assertEquals("review", notification.getType_wsh());
        assertEquals(100L, notification.getRelated_id_wsh());
        assertEquals(0, notification.getIs_read_wsh());
    }

    @Test
    void sendsRejectedNotificationWithReason() {
        notifier().notifyResult(7L, 101L, "资质「营业执照」", false, "图片不清晰");

        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(notificationService).create(captor.capture());
        Notification notification = captor.getValue();
        assertEquals("资质「营业执照」审核未通过", notification.getTitle_wsh());
        assertTrue(notification.getContent_wsh().contains("图片不清晰"));
        assertEquals("review", notification.getType_wsh());
    }

    @Test
    void sendsRejectedNotificationWithoutReason() {
        notifier().notifyResult(7L, 102L, "客服申请", false, " ");

        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(notificationService).create(captor.capture());
        assertTrue(captor.getValue().getContent_wsh().contains("未通过审核，请登录平台查看"));
    }

    @Test
    void ignoresMissingRecipient() {
        notifier().notifyResult(null, 103L, "实名认证", true, null);

        verify(notificationService, never()).create(any());
    }

    @Test
    void swallowsNotificationFailure() {
        when(notificationService.create(any(Notification.class))).thenThrow(new RuntimeException("db down"));

        assertDoesNotThrow(() -> notifier().notifyResult(7L, 104L, "实名认证", true, null));
    }
}
