package com.pet.customer.controller;

import com.pet.boarding.controller.ServiceItemController;
import com.pet.boarding.service.MerchantScopeResolver;
import com.pet.boarding.service.MerchantService;
import com.pet.boarding.service.ServiceAvailabilityService;
import com.pet.boarding.service.ServiceItemService;
import com.pet.customer.dto.ServiceCommentDTO;
import com.pet.customer.mapper.RatingMapper;
import com.pet.operation.service.NotificationService;
import com.pet.order.mapper.OrderMapper;
import com.pet.security.JwtAuthenticationToken;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.method.annotation.AuthenticationPrincipalArgumentResolver;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class ServiceCommentMyReviewsTest {

    @Mock private RatingMapper ratingMapper;
    @Mock private OrderMapper orderMapper;
    @Mock private MerchantService merchantService;
    @Mock private NotificationService notificationService;

    @Test
    void myCommentsReturnsCurrentUsersRatings() {
        ServiceCommentDTO dto = new ServiceCommentDTO();
        dto.setId_wsh(11L);
        dto.setOrder_id_wsh(20L);
        dto.setService_id_wsh(5L);
        dto.setService_name_wsh("宠物寄养");
        dto.setScore_wsh(4);
        dto.setContent_wsh("照护细心");
        when(ratingMapper.selectMyServiceComments(7L)).thenReturn(List.of(dto));

        ServiceCommentController controller = new ServiceCommentController(
                ratingMapper, orderMapper, null, notificationService);
        JwtAuthenticationToken token = new JwtAuthenticationToken(7L, "owner", List.of());

        var result = controller.myComments(token);

        assertEquals(200, result.getCode());
        assertEquals(1, result.getData().size());
        assertEquals("宠物寄养", result.getData().get(0).getService_name_wsh());
        assertEquals(4, result.getData().get(0).getScore_wsh());
        verify(ratingMapper).selectMyServiceComments(7L);
        verifyNoInteractions(orderMapper, notificationService);
    }

    @Test
    void myCommentsRouteDoesNotCollideWithServiceItemIdRoute() throws Exception {
        when(ratingMapper.selectMyServiceComments(7L)).thenReturn(List.of());
        JwtAuthenticationToken token = new JwtAuthenticationToken(7L, "owner", List.of());
        SecurityContextHolder.getContext().setAuthentication(token);
        try {
            ServiceCommentController commentController = new ServiceCommentController(
                    ratingMapper, orderMapper, null, notificationService);
            ServiceItemController itemController = new ServiceItemController(
                    org.mockito.Mockito.mock(ServiceItemService.class), merchantService,
                    org.mockito.Mockito.mock(ServiceAvailabilityService.class),
                    new MerchantScopeResolver(merchantService));
            MockMvc mockMvc = MockMvcBuilders.standaloneSetup(commentController, itemController)
                    .setCustomArgumentResolvers(new AuthenticationPrincipalArgumentResolver())
                    .build();

            mockMvc.perform(get("/api/services/comments/mine"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.code").value(200));
        } finally {
            SecurityContextHolder.clearContext();
        }
    }
}
