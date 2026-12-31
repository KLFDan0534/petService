package com.pet.customer.controller;

import com.pet.boarding.entity.Merchant;
import com.pet.boarding.mapper.MerchantMapper;
import com.pet.common.OrderStatus;
import com.pet.customer.dto.ServiceCommentCreateRequestDTO;
import com.pet.customer.mapper.RatingMapper;
import com.pet.operation.entity.Notification;
import com.pet.operation.service.NotificationService;
import com.pet.order.entity.PetOrder;
import com.pet.order.mapper.OrderMapper;
import com.pet.security.JwtAuthenticationToken;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ServiceCommentNotificationTest {

    @Mock private RatingMapper ratingMapper;
    @Mock private OrderMapper orderMapper;
    @Mock private MerchantMapper merchantMapper;
    @Mock private NotificationService notificationService;

    @Test
    void notifiesMerchantAfterServiceCommentSubmitted() {
        PetOrder order = new PetOrder();
        order.setId_wsh(20L);
        order.setOrder_no_wsh("ORD-COMMENT-1");
        order.setOwner_id_wsh(7L);
        order.setMerchant_id_wsh(30L);
        order.setService_id_wsh(5L);
        order.setStatus_wsh(OrderStatus.COMPLETED);
        Merchant merchant = new Merchant();
        merchant.setId_wsh(30L);
        merchant.setUser_id_wsh(40L);
        when(orderMapper.selectById(20L)).thenReturn(order);
        when(merchantMapper.selectById(30L)).thenReturn(merchant);

        ServiceCommentCreateRequestDTO body = new ServiceCommentCreateRequestDTO();
        body.setOrder_id_wsh(20L);
        body.setScore_wsh(5);
        body.setContent_wsh("照护得很细心");
        JwtAuthenticationToken token = new JwtAuthenticationToken(7L, "owner", List.of());
        ServiceCommentController controller =
                new ServiceCommentController(ratingMapper, orderMapper, merchantMapper, notificationService);

        var result = controller.create(5L, body, token);

        assertEquals(200, result.getCode());
        verify(ratingMapper).insertServiceRating(20L, 7L, 5L, 5, "照护得很细心");
        ArgumentCaptor<Notification> captor = ArgumentCaptor.forClass(Notification.class);
        verify(notificationService).create(captor.capture());
        Notification notification = captor.getValue();
        assertEquals(40L, notification.getUser_id_wsh());
        assertEquals(7L, notification.getSender_id_wsh());
        assertEquals("收到新的服务评价", notification.getTitle_wsh());
        assertTrue(notification.getContent_wsh().contains("ORD-COMMENT-1"));
        assertTrue(notification.getContent_wsh().contains("5 分"));
        assertTrue(notification.getContent_wsh().contains("照护得很细心"));
        assertEquals("service_comment", notification.getType_wsh());
        assertEquals(20L, notification.getRelated_id_wsh());
    }
}
