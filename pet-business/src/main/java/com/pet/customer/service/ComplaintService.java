package com.pet.customer.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.pet.customer.dto.ComplaintCreateRequestDTO;
import com.pet.customer.dto.ComplaintDTO;
import com.pet.customer.dto.ComplaintEvidenceDTO;
import com.pet.customer.dto.TicketListRequestDTO;
import com.pet.customer.dto.ComplaintMessageDTO;
import com.pet.customer.dto.ComplaintTargetsDTO;

import java.util.List;

public interface ComplaintService {
    List<ComplaintDTO> listByOwner(Long ownerId);
    ComplaintTargetsDTO getTargets(Long ownerId);
    ComplaintDTO create(ComplaintCreateRequestDTO request, Long ownerId);
    List<ComplaintMessageDTO> listMessages(Long id, Long userId, boolean admin);

    IPage<ComplaintDTO> listPageForStaff(TicketListRequestDTO pageParam, boolean admin);
    ComplaintEvidenceDTO getEvidenceForStaff(Long id, boolean admin);
    ComplaintDTO accept(Long id, boolean admin);
    ComplaintDTO processForStaff(Long id, String result, String status, boolean admin);
}
