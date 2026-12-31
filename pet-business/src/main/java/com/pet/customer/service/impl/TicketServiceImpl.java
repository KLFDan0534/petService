package com.pet.customer.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.pet.boarding.entity.Merchant;
import com.pet.boarding.mapper.MerchantMapper;
import com.pet.common.BusinessException;
import com.pet.customer.dto.TicketDTO;
import com.pet.customer.dto.TicketListRequestDTO;
import com.pet.customer.dto.TicketMessageDTO;
import com.pet.customer.entity.Ticket;
import com.pet.customer.entity.TicketMessage;
import com.pet.customer.mapper.TicketMapper;
import com.pet.customer.mapper.TicketMessageMapper;
import com.pet.customer.service.TicketService;
import com.pet.system.entity.User;
import com.pet.system.mapper.UserMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
@RequiredArgsConstructor
public class TicketServiceImpl implements TicketService {

    private final TicketMapper ticketMapper;
    private final TicketMessageMapper ticketMessageMapper;
    private final UserMapper userMapper;
    private final MerchantMapper merchantMapper;

    @Override
    public List<TicketDTO> listByUser(Long userId) {
        return ticketMapper.selectList(IssueQueries.ofKind("ticket")
                        .eq(Ticket::getUser_id_wsh, userId)
                        .orderByDesc(Ticket::getCreated_at_wsh))
                .stream().map(this::toDTO).toList();
    }

    @Override
    public IPage<TicketDTO> listPageForAdmin(TicketListRequestDTO pageParam, boolean admin) {
        if (!admin) {
            throw new BusinessException(403, "仅管理员可查询全部历史工单");
        }
        return IssueQueries.page(ticketMapper, "ticket", pageParam).convert(this::toDTO);
    }

    @Override
    public TicketDTO getByIdForUser(Long id, Long userId, boolean admin) {
        return toDTO(requireVisibleTicket(id, userId, admin));
    }

    @Override
    public List<TicketMessageDTO> listMessagesForUser(Long ticketId, Long userId, boolean admin) {
        requireVisibleTicket(ticketId, userId, admin);
        return IssueQueries.messages(ticketMessageMapper, ticketId).stream().map(this::toMessageDTO).toList();
    }

    private Ticket requireVisibleTicket(Long id, Long userId, boolean admin) {
        Ticket ticket = ticketMapper.selectById(id);
        if (ticket == null || !"ticket".equals(ticket.getKind_wsh())) {
            throw new BusinessException(404, "工单不存在");
        }
        if (!admin && (userId == null || !userId.equals(ticket.getUser_id_wsh()))) {
            throw new BusinessException(403, "无权查看该工单");
        }
        return ticket;
    }

    private TicketDTO toDTO(Ticket ticket) {
        if (ticket == null) {
            return null;
        }
        TicketDTO dto = new TicketDTO();
        dto.setId_wsh(ticket.getId_wsh());
        dto.setUser_id_wsh(ticket.getUser_id_wsh());
        dto.setMerchant_id_wsh(ticket.getMerchant_id_wsh());
        dto.setOrder_id_wsh(ticket.getOrder_id_wsh());
        dto.setTitle_wsh(ticket.getTitle_wsh());
        dto.setContent_wsh(ticket.getContent_wsh());
        dto.setCategory_wsh(ticket.getCategory_wsh());
        dto.setPriority_wsh(ticket.getPriority_wsh());
        dto.setStatus_wsh(ticket.getStatus_wsh());
        dto.setResult_wsh(ticket.getResult_wsh());
        dto.setAssignee_id_wsh(ticket.getAssignee_id_wsh());
        dto.setCreated_at_wsh(ticket.getCreated_at_wsh());
        dto.setUpdated_at_wsh(ticket.getUpdated_at_wsh());

        // 回填用户昵称与商家名称，缺失时留空
        User user = ticket.getUser_id_wsh() == null ? null : userMapper.selectById(ticket.getUser_id_wsh());
        if (user != null) {
            dto.setUser_name_wsh(user.getNickname_wsh() != null ? user.getNickname_wsh() : user.getUsername_wsh());
        }
        Merchant merchant = ticket.getMerchant_id_wsh() == null
                ? null
                : merchantMapper.selectById(ticket.getMerchant_id_wsh());
        if (merchant != null) {
            dto.setMerchant_name_wsh(merchant.getName_wsh());
        }
        return dto;
    }

    private TicketMessageDTO toMessageDTO(TicketMessage msg) {
        if (msg == null) {
            return null;
        }
        TicketMessageDTO dto = new TicketMessageDTO();
        dto.setId_wsh(msg.getId_wsh());
        dto.setTicket_id_wsh(msg.getTicket_id_wsh());
        dto.setUser_id_wsh(msg.getUser_id_wsh());
        dto.setContent_wsh(msg.getContent_wsh());
        dto.setFile_url_wsh(msg.getFile_url_wsh());
        dto.setCreated_at_wsh(msg.getCreated_at_wsh());
        return dto;
    }
}
