package com.pet.customer.service;

import com.pet.customer.dto.CsConversationDTO;
import com.pet.customer.dto.CsMerchantDTO;

import java.util.List;

public interface CsWorkbenchService {

    List<CsMerchantDTO> merchants(Long staffUserId);

    List<CsConversationDTO> conversations(Long userId, boolean admin);
}
