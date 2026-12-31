package com.pet.customer.service.impl;

import com.pet.boarding.mapper.MerchantMapper;
import com.pet.customer.dto.CsConversationDTO;
import com.pet.customer.dto.CsMerchantDTO;
import com.pet.customer.mapper.ChatMessageMapper;
import com.pet.customer.service.CsWorkbenchService;
import com.pet.customer.service.MerchantCustomerServiceService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class CsWorkbenchServiceImpl implements CsWorkbenchService {

    private final MerchantMapper merchantMapper;
    private final ChatMessageMapper chatMessageMapper;
    private final MerchantCustomerServiceService merchantCustomerServiceService;

    @Override
    public List<CsMerchantDTO> merchants(Long staffUserId) {
        Set<Long> merchantIds = merchantCustomerServiceService.getApprovedMerchantIds(staffUserId);
        if (merchantIds.isEmpty()) {
            return List.of();
        }
        return merchantMapper.selectBatchIds(merchantIds).stream().map(merchant -> {
            CsMerchantDTO dto = new CsMerchantDTO();
            dto.setMerchant_id_wsh(merchant.getId_wsh());
            dto.setMerchant_name_wsh(merchant.getName_wsh());
            dto.setMerchant_status_wsh(merchant.getStatus_wsh());
            return dto;
        }).toList();
    }

    @Override
    public List<CsConversationDTO> conversations(Long userId, boolean admin) {
        return chatMessageMapper.selectConversations(userId, admin);
    }
}
