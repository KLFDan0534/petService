package com.pet.admin;

import com.pet.boarding.entity.Merchant;
import com.pet.boarding.mapper.MerchantMapper;
import com.pet.customer.dto.CsConversationDTO;
import com.pet.customer.dto.CsMerchantDTO;
import com.pet.customer.mapper.ChatMessageMapper;
import com.pet.customer.service.MerchantCustomerServiceService;
import com.pet.customer.service.impl.CsWorkbenchServiceImpl;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@DisplayName("客服会话")
class CsWorkbenchServiceTest {

    private static final long STAFF_ID = 40L;
    private static final long OWNER_ID = 10L;

    @Mock private MerchantMapper merchantMapper;
    @Mock private ChatMessageMapper chatMessageMapper;
    @Mock private MerchantCustomerServiceService merchantCustomerServiceService;
    @InjectMocks private CsWorkbenchServiceImpl service;

    @Test
    @DisplayName("无获聘门店时不查询商家")
    void merchantsEmptyWhenNoScope() {
        when(merchantCustomerServiceService.getApprovedMerchantIds(STAFF_ID)).thenReturn(Set.of());
        assertTrue(service.merchants(STAFF_ID).isEmpty());
        verifyNoInteractions(merchantMapper);
    }

    @Test
    @DisplayName("客服会话页只列出授权门店，不追加账号自营的门店")
    void merchantsOnlyIncludeApprovedEmployments() {
        when(merchantCustomerServiceService.getApprovedMerchantIds(STAFF_ID)).thenReturn(Set.of(31L));
        Merchant other = new Merchant();
        other.setId_wsh(31L);
        other.setName_wsh("另一家");
        when(merchantMapper.selectBatchIds(Set.of(31L))).thenReturn(List.of(other));

        List<CsMerchantDTO> result = service.merchants(STAFF_ID);

        assertEquals(List.of(31L), result.stream().map(CsMerchantDTO::getMerchant_id_wsh).toList());
        assertEquals("另一家", result.get(0).getMerchant_name_wsh());
    }

    @Test
    @DisplayName("商家已不存在时跳过，不产生空条目")
    void merchantsSkipMissing() {
        when(merchantCustomerServiceService.getApprovedMerchantIds(STAFF_ID)).thenReturn(Set.of(77L));
        when(merchantMapper.selectBatchIds(Set.of(77L))).thenReturn(List.of());

        assertTrue(service.merchants(STAFF_ID).isEmpty());
    }

    @Test
    @DisplayName("会话列表一次查询拿到头像和订单范围，不再额外查用户")
    void conversationsUseOneQuery() {
        var chat = new CsConversationDTO();
        chat.setOther_user_id_wsh(OWNER_ID);
        chat.setOther_user_avatar_wsh("/minio/pet/owner.jpg");
        chat.setOrder_id_wsh(42L);
        when(chatMessageMapper.selectConversations(STAFF_ID, false)).thenReturn(List.of(chat));
        assertEquals(List.of(chat), service.conversations(STAFF_ID, false));
        verify(chatMessageMapper).selectConversations(STAFF_ID, false);
    }
}
