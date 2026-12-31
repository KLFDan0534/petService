package com.pet.admin;

import com.pet.boarding.mapper.MerchantMapper;
import com.pet.common.BusinessException;
import com.pet.customer.controller.TicketController;
import com.pet.customer.dto.TicketListRequestDTO;
import com.pet.customer.entity.Ticket;
import com.pet.customer.entity.TicketMessage;
import com.pet.customer.mapper.TicketMapper;
import com.pet.customer.mapper.TicketMessageMapper;
import com.pet.customer.service.impl.TicketServiceImpl;
import com.pet.system.mapper.UserMapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.core.annotation.AnnotatedElementUtils;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class TicketServiceTest {
    @Mock private TicketMapper ticketMapper;
    @Mock private TicketMessageMapper ticketMessageMapper;
    @Mock private UserMapper userMapper;
    @Mock private MerchantMapper merchantMapper;
    @InjectMocks private TicketServiceImpl service;

    @Test
    void archiveExposesOnlyGetRequests() {
        for (var method : TicketController.class.getDeclaredMethods()) {
            var mapping = AnnotatedElementUtils.findMergedAnnotation(method, RequestMapping.class);
            if (mapping != null) {
                assertArrayEquals(new RequestMethod[]{RequestMethod.GET}, mapping.method(), method.getName());
            }
        }
    }

    @Test
    void onlyAdministratorsCanListAllTickets() {
        assertEquals(403, assertThrows(BusinessException.class,
                () -> service.listPageForAdmin(new TicketListRequestDTO(), false)).getCode());
        verifyNoInteractions(ticketMapper);
    }

    @ParameterizedTest
    @ValueSource(booleans = {false, true})
    void ownerAndAdminCanReadLegacyComplaintCategoryWithoutChangingReadFlags(boolean admin) {
        long reader = admin ? 1L : 10L;
        when(ticketMapper.selectById(7L)).thenReturn(ticket());
        TicketMessage message = new TicketMessage();
        message.setContent_wsh("历史留言");
        when(ticketMessageMapper.selectList(any())).thenReturn(List.of(message));

        assertEquals("complaint", service.getByIdForUser(7L, reader, admin).getCategory_wsh());
        var messages = service.listMessagesForUser(7L, reader, admin);
        assertEquals("历史留言", messages.get(0).getContent_wsh());
        verify(ticketMessageMapper).selectList(any());
        verifyNoMoreInteractions(ticketMessageMapper);
    }

    @Test
    void formerAssigneeHasNoAccessToOtherUsersTicketsOrMessages() {
        when(ticketMapper.selectById(7L)).thenReturn(ticket());
        assertEquals(403, assertThrows(BusinessException.class,
                () -> service.getByIdForUser(7L, 40L, false)).getCode());
        assertEquals(403, assertThrows(BusinessException.class,
                () -> service.listMessagesForUser(7L, 40L, false)).getCode());
        verifyNoInteractions(ticketMessageMapper);
    }

    @Test
    void missingTicketAndFormalComplaintAreNotInTheArchive() {
        Ticket complaint = ticket();
        complaint.setKind_wsh("complaint");
        when(ticketMapper.selectById(7L)).thenReturn(complaint);
        when(ticketMapper.selectById(8L)).thenReturn(null);
        assertEquals(404, assertThrows(BusinessException.class,
                () -> service.getByIdForUser(8L, 10L, false)).getCode());
        assertEquals(404, assertThrows(BusinessException.class,
                () -> service.getByIdForUser(7L, 1L, true)).getCode());
        assertEquals(404, assertThrows(BusinessException.class,
                () -> service.listMessagesForUser(7L, 10L, false)).getCode());
        verifyNoInteractions(ticketMessageMapper);
    }

    private Ticket ticket() {
        Ticket ticket = new Ticket();
        ticket.setId_wsh(7L);
        ticket.setUser_id_wsh(10L);
        ticket.setMerchant_id_wsh(30L);
        ticket.setAssignee_id_wsh(40L);
        ticket.setCategory_wsh("complaint");
        return ticket;
    }
}
