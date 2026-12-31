package com.pet.admin;

import com.pet.customer.controller.ComplaintController;
import com.pet.customer.controller.CsWorkbenchController;
import com.pet.customer.controller.TicketController;
import com.pet.customer.dto.ComplaintReviewRequestDTO;
import com.pet.customer.dto.TicketListRequestDTO;
import com.pet.customer.service.ComplaintService;
import com.pet.customer.service.CsWorkbenchService;
import com.pet.customer.service.TicketService;
import com.pet.security.JwtAuthenticationToken;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;

/** 仅加载控制器与方法鉴权代理，业务数据范围由各服务测试覆盖。 */
@SpringJUnitConfig(SupportRoleAccessTest.Config.class)
class SupportRoleAccessTest {

    @Configuration(proxyBeanMethods = false)
    @EnableMethodSecurity
    @Import({CsWorkbenchController.class, TicketController.class, ComplaintController.class})
    static class Config {
        @Bean CsWorkbenchService workbenchService() { return mock(CsWorkbenchService.class); }
        @Bean TicketService ticketService() { return mock(TicketService.class); }
        @Bean ComplaintService complaintService() { return mock(ComplaintService.class); }
    }

    @Autowired CsWorkbenchController workbench;
    @Autowired TicketController tickets;
    @Autowired ComplaintController complaints;

    private JwtAuthenticationToken login(String role) {
        var token = new JwtAuthenticationToken(7L, "user", List.of(new SimpleGrantedAuthority("ROLE_" + role)));
        SecurityContextHolder.getContext().setAuthentication(token);
        return token;
    }

    @AfterEach
    void clearAuthentication() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void merchantCannotAccessSupportWorkbench() {
        var token = login("MERCHANT");
        assertThrows(AccessDeniedException.class, () -> workbench.merchants(token));
        assertThrows(AccessDeniedException.class, () -> workbench.conversations(token));
    }

    @ParameterizedTest
    @ValueSource(strings = {"MERCHANT", "CUSTOMER_SERVICE", "OWNER"})
    void onlyAdminsCanManageTicketsOrComplaints(String role) {
        var token = login(role);
        assertThrows(AccessDeniedException.class, () -> tickets.listAll(token, new TicketListRequestDTO()));
        assertThrows(AccessDeniedException.class, () -> complaints.listAll(token, new TicketListRequestDTO()));
        assertThrows(AccessDeniedException.class, () -> complaints.evidence(token, 1L));
        assertThrows(AccessDeniedException.class, () -> complaints.accept(token, 1L));
        assertThrows(AccessDeniedException.class, () -> complaints.resolve(token, 1L, new ComplaintReviewRequestDTO()));
        assertThrows(AccessDeniedException.class, () -> complaints.reject(token, 1L, new ComplaintReviewRequestDTO()));
    }

    @ParameterizedTest
    @ValueSource(strings = {"CUSTOMER_SERVICE", "ADMIN"})
    void staffCanAccessSupportWorkbench(String role) {
        var token = login(role);
        assertEquals(200, workbench.merchants(token).getCode());
        assertEquals(200, workbench.conversations(token).getCode());
    }

    @ParameterizedTest
    @ValueSource(strings = {"MERCHANT", "OWNER"})
    void usersCanStillReadTheirOwnTicketsAndComplaints(String role) {
        var token = login(role);
        assertEquals(200, tickets.listMyTickets(token).getCode());
        assertEquals(200, tickets.listMessages(token, 1L).getCode());
        assertEquals(200, complaints.listMyComplaints(token).getCode());
        assertEquals(200, complaints.listMessages(token, 1L).getCode());
    }
}
