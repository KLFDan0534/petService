package com.pet.admin;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.pet.boarding.constant.MerchantStoreConstants;
import com.pet.boarding.entity.Merchant;
import com.pet.boarding.entity.BusinessHours;
import java.time.LocalTime;
import com.pet.boarding.mapper.BusinessHoursMapper;
import com.pet.boarding.mapper.MerchantMapper;
import com.pet.boarding.service.KeeperService;
import com.pet.boarding.service.impl.MerchantServiceImpl;
import com.pet.common.StatusCode;
import com.pet.operation.service.ReviewResultNotifier;
import com.pet.qualification.service.QualificationService;
import com.pet.system.mapper.UserMapper;
import com.pet.system.service.RoleGrantService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MerchantStoreStateTest {

    @Mock private MerchantMapper merchantMapper;
    @Mock private QualificationService qualificationService;
    @Mock private BusinessHoursMapper businessHoursMapper;
    @Mock private KeeperService keeperService;
    @Mock private UserMapper userMapper;
    @Mock private RoleGrantService roleGrantService;
    @Mock private ReviewResultNotifier reviewResultNotifier;

    @Test
    void approvedMerchantWithoutBusinessHoursStaysClosedByDefault() {
        Merchant merchant = new Merchant();
        merchant.setId_wsh(10L);
        merchant.setStatus_wsh(StatusCode.MERCHANT_PENDING.getValue());
        merchant.setStore_status_wsh(MerchantStoreConstants.STATUS_CLOSED);

        when(merchantMapper.selectById(10L)).thenReturn(merchant);
        when(businessHoursMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of());

        service().approve(10L);

        assertEquals(StatusCode.MERCHANT_APPROVED.getValue(), merchant.getStatus_wsh());
        assertEquals(MerchantStoreConstants.MODE_AUTO, merchant.getStore_mode_wsh());
        assertEquals(MerchantStoreConstants.STATUS_CLOSED, merchant.getStore_status_wsh());
        verify(keeperService, never()).syncMerchantStoreStatus(10L, true);
    }

    @Test
    void approvingMerchantGrantsMerchantRoleToOwner() {
        Merchant merchant = new Merchant();
        merchant.setId_wsh(10L);
        merchant.setUser_id_wsh(77L);
        merchant.setStatus_wsh(StatusCode.MERCHANT_PENDING.getValue());
        merchant.setStore_status_wsh(MerchantStoreConstants.STATUS_CLOSED);
        when(merchantMapper.selectById(10L)).thenReturn(merchant);
        when(businessHoursMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of());

        service().approve(10L);

        verify(roleGrantService).grantRoleToUser(77L, "MERCHANT");
        verify(reviewResultNotifier).notifyResult(77L, 10L, "商家入驻申请", true, null);
    }

    @Test
    void rejectingMerchantNotifiesOwner() {
        Merchant merchant = new Merchant();
        merchant.setId_wsh(10L);
        merchant.setUser_id_wsh(77L);
        merchant.setStatus_wsh(StatusCode.MERCHANT_PENDING.getValue());
        when(merchantMapper.selectById(10L)).thenReturn(merchant);

        service().reject(10L);

        verify(reviewResultNotifier).notifyResult(77L, 10L, "商家入驻申请", false, null);
    }

    @Test
    void loadsAutomaticHoursOnceAndOnlySyncsChangedStores() {
        List<Merchant> stores = List.of(new Merchant(), new Merchant(), new Merchant());
        for (int i = 0; i < stores.size(); i++) {
            Merchant store = stores.get(i);
            store.setId_wsh((long) i);
            store.setStatus_wsh(StatusCode.MERCHANT_APPROVED.getValue());
            store.setStore_status_wsh(MerchantStoreConstants.STATUS_CLOSED);
        }
        stores.get(2).setStore_mode_wsh(MerchantStoreConstants.MODE_MANUAL_OPEN);
        BusinessHours hours = new BusinessHours();
        hours.setMerchant_id_wsh(1L);
        hours.setOpen_time_wsh(LocalTime.NOON);
        hours.setClose_time_wsh(LocalTime.NOON);
        when(merchantMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(stores);
        when(businessHoursMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(List.of(hours));

        service().refreshAllStoreStates();

        verify(businessHoursMapper).selectList(any(LambdaQueryWrapper.class));
        verify(keeperService, never()).syncMerchantStoreStatus(0L, false);
        verify(keeperService).syncMerchantStoreStatus(1L, true);
        verify(keeperService).syncMerchantStoreStatus(2L, true);
    }

    private MerchantServiceImpl service() {
        return new MerchantServiceImpl(merchantMapper, qualificationService, businessHoursMapper, keeperService, userMapper, roleGrantService, reviewResultNotifier);
    }
}
