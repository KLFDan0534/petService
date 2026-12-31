package com.pet.customer.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.pet.customer.dto.TicketListRequestDTO;
import com.pet.customer.entity.Ticket;
import com.pet.customer.entity.TicketMessage;
import com.pet.customer.mapper.TicketMapper;
import com.pet.customer.mapper.TicketMessageMapper;

import java.util.List;

final class IssueQueries {
    static LambdaQueryWrapper<Ticket> ofKind(String kind) {
        return new LambdaQueryWrapper<Ticket>().eq(Ticket::getKind_wsh, kind);
    }

    static IPage<Ticket> page(TicketMapper mapper, String kind, TicketListRequestDTO filters) {
        Page<Ticket> page = new Page<>(filters.getPage(), filters.getSize());
        var query = ofKind(kind).orderByDesc(Ticket::getCreated_at_wsh);
        query.eq(filters.getMerchant_id_wsh() != null, Ticket::getMerchant_id_wsh, filters.getMerchant_id_wsh());
        if (filters.getStatus_wsh() != null && !filters.getStatus_wsh().isBlank()) {
            query.eq(Ticket::getStatus_wsh, filters.getStatus_wsh().trim());
        }
        if (filters.getKeyword() != null && !filters.getKeyword().isBlank()) {
            String keyword = filters.getKeyword().trim();
            query.and(w -> w.like(Ticket::getTitle_wsh, keyword).or().like(Ticket::getContent_wsh, keyword));
        }
        if ("ticket".equals(kind)) {
            query.eq(filters.getAssignee_id_wsh() != null, Ticket::getAssignee_id_wsh, filters.getAssignee_id_wsh());
            if (filters.getCategory_wsh() != null && !filters.getCategory_wsh().isBlank()) {
                query.eq(Ticket::getCategory_wsh, filters.getCategory_wsh().trim());
            }
            if (filters.getPriority_wsh() != null && !filters.getPriority_wsh().isBlank()) {
                query.eq(Ticket::getPriority_wsh, filters.getPriority_wsh().trim());
            }
        }
        return mapper.selectPage(page, query);
    }

    static List<TicketMessage> messages(TicketMessageMapper mapper, Long ticketId) {
        return mapper.selectList(new LambdaQueryWrapper<TicketMessage>()
                .eq(TicketMessage::getTicket_id_wsh, ticketId)
                .orderByAsc(TicketMessage::getCreated_at_wsh, TicketMessage::getId_wsh));
    }
}
