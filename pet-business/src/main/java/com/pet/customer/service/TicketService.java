package com.pet.customer.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.pet.customer.dto.TicketDTO;
import com.pet.customer.dto.TicketListRequestDTO;
import com.pet.customer.dto.TicketMessageDTO;

import java.util.List;

public interface TicketService {
    List<TicketDTO> listByUser(Long userId);

    IPage<TicketDTO> listPageForAdmin(TicketListRequestDTO pageParam, boolean admin);

    TicketDTO getByIdForUser(Long id, Long userId, boolean admin);

    List<TicketMessageDTO> listMessagesForUser(Long ticketId, Long userId, boolean admin);
}
