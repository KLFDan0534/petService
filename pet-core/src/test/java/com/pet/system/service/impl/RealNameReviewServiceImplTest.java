package com.pet.system.service.impl;

import com.pet.common.BusinessException;
import com.pet.system.entity.User;
import com.pet.system.event.RealNameReviewResultEvent;
import com.pet.system.mapper.UserMapper;
import com.pet.system.profile.UserProfileConstants;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class RealNameReviewServiceImplTest {

    @Mock private UserMapper userMapper;
    @Mock private ApplicationEventPublisher eventPublisher;

    private RealNameReviewServiceImpl service() {
        return new RealNameReviewServiceImpl(userMapper, eventPublisher);
    }

    private User pendingUser() {
        User user = new User();
        user.setId_wsh(7L);
        user.setReal_name_status_wsh(UserProfileConstants.REAL_NAME_PENDING);
        user.setReject_reason_wsh("旧原因");
        return user;
    }

    @Test
    void approvePublishesResultEventAndClearsRejectReason() {
        User user = pendingUser();
        when(userMapper.selectById(7L)).thenReturn(user);

        service().approve(7L, 1L, null);

        assertEquals(UserProfileConstants.REAL_NAME_VERIFIED, user.getReal_name_status_wsh());
        assertNull(user.getReject_reason_wsh());
        verify(userMapper).updateById(user);
        ArgumentCaptor<Object> captor = ArgumentCaptor.forClass(Object.class);
        verify(eventPublisher).publishEvent(captor.capture());
        RealNameReviewResultEvent event = (RealNameReviewResultEvent) captor.getValue();
        assertEquals(7L, event.userId());
        assertEquals(1L, event.reviewerId());
        assertEquals(true, event.approved());
        assertNull(event.remark());
    }

    @Test
    void rejectPublishesResultEventWithReason() {
        User user = pendingUser();
        when(userMapper.selectById(7L)).thenReturn(user);

        service().reject(7L, 1L, "照片模糊");

        assertEquals(UserProfileConstants.REAL_NAME_REJECTED, user.getReal_name_status_wsh());
        assertEquals("照片模糊", user.getReject_reason_wsh());
        verify(userMapper).updateById(user);
        ArgumentCaptor<Object> captor = ArgumentCaptor.forClass(Object.class);
        verify(eventPublisher).publishEvent(captor.capture());
        RealNameReviewResultEvent event = (RealNameReviewResultEvent) captor.getValue();
        assertEquals(7L, event.userId());
        assertEquals(false, event.approved());
        assertEquals("照片模糊", event.remark());
    }

    @Test
    void rejectNonPendingUserThrowsWithoutPublishing() {
        User user = pendingUser();
        user.setReal_name_status_wsh(UserProfileConstants.REAL_NAME_VERIFIED);
        when(userMapper.selectById(7L)).thenReturn(user);

        assertThrows(BusinessException.class, () -> service().reject(7L, 1L, "x"));
    }
}
