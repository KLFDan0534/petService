package com.pet.boarding;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.pet.boarding.constant.MerchantStoreConstants;
import com.pet.boarding.controller.MerchantController;
import com.pet.boarding.dto.MerchantCreateRequestDTO;
import com.pet.boarding.dto.MerchantDTO;
import com.pet.boarding.dto.MerchantUpdateRequestDTO;
import com.pet.boarding.entity.Merchant;
import com.pet.boarding.mapper.BusinessHoursMapper;
import com.pet.boarding.mapper.MerchantMapper;
import com.pet.boarding.service.KeeperService;
import com.pet.boarding.service.MerchantService;
import com.pet.boarding.service.impl.MerchantServiceImpl;
import com.pet.common.BusinessException;
import com.pet.common.StatusCode;
import com.pet.operation.service.ReviewResultNotifier;
import com.pet.qualification.service.QualificationService;
import com.pet.security.JwtAuthenticationToken;
import com.pet.system.mapper.UserMapper;
import com.pet.system.service.RoleGrantService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MerchantFutureBookingPolicyTest {

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Mock private MerchantMapper merchantMapper;
    @Mock private QualificationService qualificationService;
    @Mock private BusinessHoursMapper businessHoursMapper;
    @Mock private KeeperService keeperService;
    @Mock private MerchantService merchantService;
    @Mock private UserMapper userMapper;
    @Mock private RoleGrantService roleGrantService;
    @Mock private ReviewResultNotifier reviewResultNotifier;

    @Test
    void changingStoreLocationRequiresACompleteValidPoint() {
        var create = new MerchantCreateRequestDTO();
        create.setAddress_wsh("门店");
        create.setLatitude_wsh(BigDecimal.ONE);
        assertThrows(BusinessException.class, () -> service().create(create, 1L));
        var update = new MerchantUpdateRequestDTO();
        update.setAddress_wsh("新门店");
        assertThrows(BusinessException.class, () -> service().update(10L, update));
        update.setLatitude_wsh(BigDecimal.ZERO);
        update.setLongitude_wsh(new BigDecimal("181"));
        assertThrows(BusinessException.class, () -> service().update(10L, update));
        update.setLongitude_wsh(BigDecimal.TEN);
        when(merchantMapper.selectById(10L)).thenReturn(new Merchant());
        service().update(10L, update);
        verify(merchantMapper).update(argThat(patch -> BigDecimal.ZERO.equals(patch.getLatitude_wsh())
                && BigDecimal.TEN.equals(patch.getLongitude_wsh()) && "新门店".equals(patch.getAddress_wsh())), any());
    }

    @Test
    void createDefaultsFutureBookingEnabledToOnWhenOmitted() {
        MerchantCreateRequestDTO dto = new MerchantCreateRequestDTO();
        dto.setName_wsh("未来预约店");

        Merchant merchant = service().create(dto, 10L);

        assertEquals(1, merchant.getFuture_booking_enabled_wsh());
        ArgumentCaptor<Merchant> captor = ArgumentCaptor.forClass(Merchant.class);
        verify(merchantMapper).insert(captor.capture());
        assertEquals(1, captor.getValue().getFuture_booking_enabled_wsh());
    }

    @Test
    void createHonorsExplicitFutureBookingDisabled() {
        MerchantCreateRequestDTO dto = new MerchantCreateRequestDTO();
        dto.setName_wsh("关闭预约店");
        dto.setFuture_booking_enabled_wsh(0);

        Merchant merchant = service().create(dto, 10L);

        assertEquals(0, merchant.getFuture_booking_enabled_wsh());
    }

    @Test
    void updateChangesFutureBookingPolicy() {
        when(merchantMapper.selectById(10L)).thenReturn(new Merchant());
        MerchantUpdateRequestDTO dto = new MerchantUpdateRequestDTO();
        dto.setFuture_booking_enabled_wsh(0);

        service().update(10L, dto);
        verify(merchantMapper).update(argThat(patch -> patch.getFuture_booking_enabled_wsh() == 0), any());
    }

    @Test
    void updateRejectsInvalidFutureBookingValue() {
        MerchantUpdateRequestDTO dto = new MerchantUpdateRequestDTO();
        dto.setFuture_booking_enabled_wsh(2);

        assertThrows(BusinessException.class, () -> service().update(10L, dto));
    }

    @Test
    void updateKeepsPolicyWhenFieldAbsent() {
        Merchant existing = new Merchant();
        existing.setId_wsh(10L);
        existing.setFuture_booking_enabled_wsh(1);
        when(merchantMapper.selectById(10L)).thenReturn(existing);

        MerchantUpdateRequestDTO dto = new MerchantUpdateRequestDTO();

        Merchant updated = service().update(10L, dto);

        assertEquals(1, updated.getFuture_booking_enabled_wsh());
        verify(merchantMapper).update(argThat(patch -> patch.getFuture_booking_enabled_wsh() == null),
                argThat(change -> change.getSqlSet() == null));
    }

    @Test
    void onlyExplicitPositiveIntegersChangeDefaultCapacity() throws Exception {
        com.baomidou.mybatisplus.core.metadata.TableInfoHelper.initTableInfo(
                new org.apache.ibatis.builder.MapperBuilderAssistant(new com.baomidou.mybatisplus.core.MybatisConfiguration(), ""), Merchant.class);
        when(merchantMapper.selectById(10L)).thenReturn(new Merchant());
        MerchantUpdateRequestDTO dto = objectMapper.readValue(
                "{\"default_max_pets_wsh\":8}", MerchantUpdateRequestDTO.class);
        service().update(10L, dto);
        verify(merchantMapper).update(any(), argThat(change -> change.getSqlSet().contains("default_max_pets_wsh")));
        dto.setDefault_max_pets_wsh(1.5);
        assertThrows(BusinessException.class, () -> service().update(10L, dto));
    }

    @Test
    void toDTODefaultsFutureBookingEnabledToOnForLegacyNull() {
        Merchant merchant = new Merchant();
        merchant.setId_wsh(10L);
        merchant.setStore_mode_wsh(MerchantStoreConstants.MODE_AUTO);
        merchant.setStore_status_wsh(MerchantStoreConstants.STATUS_CLOSED);
        merchant.setFuture_booking_enabled_wsh(null);
        when(qualificationService.listByOwner(any(), anyLong(), anyBoolean())).thenReturn(List.of());

        MerchantDTO dto = service().toDTO(merchant);

        assertEquals(1, dto.getFuture_booking_enabled_wsh());
    }

    @Test
    void toDTOExposesStoredPolicy() {
        Merchant merchant = new Merchant();
        merchant.setId_wsh(10L);
        merchant.setStore_mode_wsh(MerchantStoreConstants.MODE_AUTO);
        merchant.setStore_status_wsh(MerchantStoreConstants.STATUS_CLOSED);
        merchant.setFuture_booking_enabled_wsh(0);
        when(qualificationService.listByOwner(any(), anyLong(), anyBoolean())).thenReturn(List.of());

        MerchantDTO dto = service().toDTO(merchant);

        assertEquals(0, dto.getFuture_booking_enabled_wsh());
    }

    @Test
    void createRequestDeserializesSnakeCaseField() throws Exception {
        MerchantCreateRequestDTO snake = objectMapper.readValue(
                "{\"future_booking_enabled_wsh\":0}", MerchantCreateRequestDTO.class);
        assertEquals(0, snake.getFuture_booking_enabled_wsh());

        MerchantCreateRequestDTO empty = objectMapper.readValue(
                "{}", MerchantCreateRequestDTO.class);
        assertNull(empty.getFuture_booking_enabled_wsh());
    }

    @Test
    void updateRequestDeserializesSnakeCaseField() throws Exception {
        MerchantUpdateRequestDTO snake = objectMapper.readValue(
                "{\"future_booking_enabled_wsh\":1}", MerchantUpdateRequestDTO.class);
        assertEquals(1, snake.getFuture_booking_enabled_wsh());
    }

    @Test
    void storeDTOCombinesFutureBookingAndRealtimeStoreStatus() {
        Merchant merchant = new Merchant();
        merchant.setId_wsh(10L);
        merchant.setUser_id_wsh(1L);
        merchant.setName_wsh("独立语义店");
        merchant.setStatus_wsh(StatusCode.MERCHANT_APPROVED.getValue());
        merchant.setStore_mode_wsh(MerchantStoreConstants.MODE_AUTO);
        merchant.setStore_status_wsh(MerchantStoreConstants.STATUS_CLOSED);
        merchant.setFuture_booking_enabled_wsh(1);
        when(qualificationService.listByOwner(any(), anyLong(), anyBoolean())).thenReturn(List.of());

        MerchantDTO dto = service().toDTO(merchant);

        assertEquals(MerchantStoreConstants.STATUS_CLOSED, dto.getStore_status_wsh());
        assertEquals(1, dto.getFuture_booking_enabled_wsh());
        assertNotNull(dto.getStore_status_wsh());
        assertNotNull(dto.getFuture_booking_enabled_wsh());
    }

    @Test
    void nonOwnerCannotUpdateFutureBookingPolicy() {
        JwtAuthenticationToken owner = new JwtAuthenticationToken(1L, "user1", List.of());
        MerchantUpdateRequestDTO dto = new MerchantUpdateRequestDTO();
        dto.setFuture_booking_enabled_wsh(0);
        when(merchantService.isOwner(10L, 1L)).thenReturn(false);

        MerchantController controller = new MerchantController(merchantService);

        var result = controller.update(owner, 10L, dto);

        assertEquals(403, result.getCode());
        verify(merchantService, never()).update(any(), any());
    }

    @Test
    void ownerCanUpdateFutureBookingPolicy() {
        JwtAuthenticationToken owner = new JwtAuthenticationToken(1L, "user1", List.of());
        MerchantUpdateRequestDTO dto = new MerchantUpdateRequestDTO();
        dto.setFuture_booking_enabled_wsh(0);
        Merchant existing = new Merchant();
        existing.setId_wsh(10L);
        existing.setFuture_booking_enabled_wsh(0);
        when(merchantService.isOwner(10L, 1L)).thenReturn(true);
        when(merchantService.update(10L, dto)).thenReturn(existing);
        when(merchantService.toDTO(existing)).thenReturn(new MerchantDTO());

        MerchantController controller = new MerchantController(merchantService);

        var result = controller.update(owner, 10L, dto);

        assertEquals(200, result.getCode());
        verify(merchantService).update(10L, dto);
    }

    private MerchantServiceImpl service() {
        return new MerchantServiceImpl(merchantMapper, qualificationService, businessHoursMapper, keeperService, userMapper, roleGrantService, reviewResultNotifier);
    }
}
