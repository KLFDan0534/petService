package com.pet.admin;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.TableInfoHelper;
import com.pet.boarding.dto.KeeperCreateRequestDTO;
import com.pet.boarding.dto.KeeperUpdateRequestDTO;
import com.pet.boarding.entity.Keeper;
import com.pet.boarding.entity.Merchant;
import com.pet.boarding.mapper.KeeperMapper;
import com.pet.boarding.mapper.MerchantMapper;
import com.pet.boarding.mapper.ServiceItemMapper;
import com.pet.boarding.service.impl.KeeperServiceImpl;
import com.pet.common.BusinessException;
import com.pet.common.StatusCode;
import com.pet.operation.service.ReviewResultNotifier;
import com.pet.order.mapper.OrderMapper;
import com.pet.qualification.service.QualificationService;
import com.pet.system.entity.Role;
import com.pet.system.entity.UserRole;
import com.pet.system.mapper.RoleMapper;
import com.pet.system.mapper.UserMapper;
import com.pet.system.mapper.UserRoleMapper;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.ArgumentCaptor;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class KeeperEmploymentServiceTest {

    private static final long KEEPER_ID = 10L;
    private static final long KEEPER_USER_ID = 20L;
    private static final long MERCHANT_ID = 30L;
    private static final long MERCHANT_USER_ID = 40L;
    private static final long KEEPER_ROLE_ID = 50L;

    @Mock private KeeperMapper keeperMapper;
    @Mock private MerchantMapper merchantMapper;
    @Mock private RoleMapper roleMapper;
    @Mock private UserRoleMapper userRoleMapper;
    @Mock private com.pet.operation.service.FileRecordService fileRecordService;
    @Mock private QualificationService qualificationService;
    @Mock private OrderMapper orderMapper;
    @Mock private UserMapper userMapper;
    @Mock private ServiceItemMapper serviceItemMapper;
    @Mock private ReviewResultNotifier reviewResultNotifier;

    @BeforeAll
    static void initMappings() {
        var assistant = new org.apache.ibatis.builder.MapperBuilderAssistant(new com.baomidou.mybatisplus.core.MybatisConfiguration(), "");
        TableInfoHelper.initTableInfo(assistant, Merchant.class);
        TableInfoHelper.initTableInfo(assistant, Keeper.class);
    }

    @Test
    void directoryLoadsMerchantNamesOnceAndLeavesCertificatesForDetails() {
        var store = merchant(MERCHANT_ID);
        store.setName_wsh("门店");
        when(merchantMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(java.util.List.of(store));
        var service = service();
        var items = java.util.List.of(service.toListItem(activeKeeper()), service.toListItem(activeKeeper()));
        service.fillMerchantInfo(items);
        assertEquals("门店", items.get(1).getMerchant_name_wsh());
        verify(merchantMapper).selectList(any(LambdaQueryWrapper.class));
        org.mockito.Mockito.verifyNoInteractions(qualificationService);
    }

    @Test
    void completedOrderStatsAreOnlyIncludedForCurrentKeeper() {
        Keeper keeper = activeKeeper();
        when(keeperMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(keeper);
        when(orderMapper.selectKeeperStats(KEEPER_ID)).thenReturn(
                new OrderMapper.KeeperStats(3, new BigDecimal("108.50")));
        var service = service();
        var current = service.getCurrentKeeper(KEEPER_USER_ID);
        assertEquals(3L, current.getCompleted_orders_wsh());
        assertEquals(new BigDecimal("108.50"), current.getCompleted_amount_wsh());
        assertNull(service.toDTO(keeper).getCompleted_amount_wsh());
    }

    @Test
    void keeperCanResignWhenNoUnfinishedOrders() {
        Keeper keeper = activeKeeper();
        when(keeperMapper.selectById(KEEPER_ID)).thenReturn(keeper);
        when(orderMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(0L);
        when(roleMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(keeperRole());

        service().resign(KEEPER_ID, KEEPER_USER_ID);

        assertEquals(StatusCode.KEEPER_RESIGNED.getValue(), keeper.getStatus_wsh());
        verify(keeperMapper).updateById(keeper);
        verify(userRoleMapper).delete(any(LambdaQueryWrapper.class));
    }

    @Test
    void keeperCannotResignAnotherKeeperProfile() {
        when(keeperMapper.selectById(KEEPER_ID)).thenReturn(activeKeeper());

        BusinessException exception = assertThrows(BusinessException.class,
                () -> service().resign(KEEPER_ID, 999L));

        assertEquals(403, exception.getCode());
        verify(keeperMapper, never()).updateById(any(Keeper.class));
        verify(userRoleMapper, never()).delete(any(LambdaQueryWrapper.class));
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(ints = {0, 2, 5, 6})
    void keeperCannotResignWhenStatusIsNotEmploymentState(Integer status) {
        Keeper keeper = activeKeeper();
        keeper.setStatus_wsh(status);
        when(keeperMapper.selectById(KEEPER_ID)).thenReturn(keeper);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> service().resign(KEEPER_ID, KEEPER_USER_ID));

        assertEquals(400, exception.getCode());
        verify(orderMapper, never()).selectCount(any(LambdaQueryWrapper.class));
        verify(keeperMapper, never()).updateById(any(Keeper.class));
        verify(userRoleMapper, never()).delete(any(LambdaQueryWrapper.class));
    }

    @ParameterizedTest
    @ValueSource(ints = {3, 4})
    void keeperCanResignWhenOfflineOrBusyAndNoUnfinishedOrders(int status) {
        Keeper keeper = activeKeeper();
        keeper.setStatus_wsh(status);
        when(keeperMapper.selectById(KEEPER_ID)).thenReturn(keeper);
        when(orderMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(0L);
        when(roleMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(keeperRole());

        service().resign(KEEPER_ID, KEEPER_USER_ID);

        assertEquals(StatusCode.KEEPER_RESIGNED.getValue(), keeper.getStatus_wsh());
        verify(keeperMapper).updateById(keeper);
        verify(userRoleMapper).delete(any(LambdaQueryWrapper.class));
    }

    @Test
    void resignationIsBlockedByUnfinishedOrders() {
        when(keeperMapper.selectById(KEEPER_ID)).thenReturn(activeKeeper());
        when(orderMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(1L);

        BusinessException exception = assertThrows(BusinessException.class,
                () -> service().resign(KEEPER_ID, KEEPER_USER_ID));

        assertEquals(400, exception.getCode());
        verify(keeperMapper, never()).updateById(any(Keeper.class));
        verify(userRoleMapper, never()).delete(any(LambdaQueryWrapper.class));
    }

    @Test
    void merchantCanTerminateOwnedKeeper() {
        Keeper keeper = activeKeeper();
        when(keeperMapper.selectById(KEEPER_ID)).thenReturn(keeper);
        when(merchantMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(merchant(MERCHANT_ID));
        when(orderMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(0L);
        when(roleMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(keeperRole());

        service().terminateByMerchant(KEEPER_ID, MERCHANT_USER_ID);

        assertEquals(StatusCode.KEEPER_TERMINATED.getValue(), keeper.getStatus_wsh());
        verify(keeperMapper).updateById(keeper);
        verify(userRoleMapper).delete(any(LambdaQueryWrapper.class));
    }

    @Test
    void merchantCannotTerminateOtherMerchantKeeper() {
        when(keeperMapper.selectById(KEEPER_ID)).thenReturn(activeKeeper());
        when(merchantMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(merchant(999L));

        BusinessException exception = assertThrows(BusinessException.class,
                () -> service().terminateByMerchant(KEEPER_ID, MERCHANT_USER_ID));

        assertEquals(403, exception.getCode());
        verify(keeperMapper, never()).updateById(any(Keeper.class));
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(ints = {0, 2, 5, 6})
    void merchantCannotTerminateWhenKeeperStatusIsNotEmploymentState(Integer status) {
        Keeper keeper = activeKeeper();
        keeper.setStatus_wsh(status);
        when(keeperMapper.selectById(KEEPER_ID)).thenReturn(keeper);
        when(merchantMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(merchant(MERCHANT_ID));

        BusinessException exception = assertThrows(BusinessException.class,
                () -> service().terminateByMerchant(KEEPER_ID, MERCHANT_USER_ID));

        assertEquals(400, exception.getCode());
        verify(orderMapper, never()).selectCount(any(LambdaQueryWrapper.class));
        verify(keeperMapper, never()).updateById(any(Keeper.class));
        verify(userRoleMapper, never()).delete(any(LambdaQueryWrapper.class));
    }

    @Test
    void approvingAfterResignationRestoresSoftDeletedKeeperRoleBeforeInsert() {
        Keeper keeper = new Keeper();
        keeper.setId_wsh(KEEPER_ID);
        keeper.setUser_id_wsh(KEEPER_USER_ID);
        keeper.setMerchant_id_wsh(MERCHANT_ID);
        keeper.setStatus_wsh(StatusCode.KEEPER_PENDING.getValue());

        when(keeperMapper.selectById(KEEPER_ID)).thenReturn(keeper);
        when(merchantMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(merchant(MERCHANT_ID));
        when(roleMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(keeperRole());
        when(userRoleMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(0L);
        when(userRoleMapper.restoreUserRole(KEEPER_USER_ID, KEEPER_ROLE_ID)).thenReturn(1);

        service().approveByMerchant(KEEPER_ID, MERCHANT_USER_ID);

        assertEquals(StatusCode.KEEPER_ACTIVE.getValue(), keeper.getStatus_wsh());
        verify(qualificationService).approvePendingByOwner(
                QualificationService.OWNER_TYPE_KEEPER, KEEPER_ID, MERCHANT_USER_ID);
        verify(reviewResultNotifier).notifyResult(KEEPER_USER_ID, KEEPER_ID, "看护者入驻申请", true, null);
        verify(userRoleMapper, never()).insert(any(UserRole.class));
    }

    @Test
    void rejectingKeeperNotifiesApplicant() {
        Keeper keeper = new Keeper();
        keeper.setId_wsh(KEEPER_ID);
        keeper.setUser_id_wsh(KEEPER_USER_ID);
        keeper.setMerchant_id_wsh(MERCHANT_ID);
        keeper.setStatus_wsh(StatusCode.KEEPER_PENDING.getValue());
        when(keeperMapper.selectById(KEEPER_ID)).thenReturn(keeper);
        when(merchantMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(merchant(MERCHANT_ID));

        service().rejectByMerchant(KEEPER_ID, MERCHANT_USER_ID);

        assertEquals(StatusCode.KEEPER_REJECTED.getValue(), keeper.getStatus_wsh());
        verify(reviewResultNotifier).notifyResult(KEEPER_USER_ID, KEEPER_ID, "看护者入驻申请", false, null);
    }

    @Test
    void resignationChecksBlockingOrdersBeforeUpdatingAndRevokingRole() {
        Keeper keeper = activeKeeper();
        when(keeperMapper.selectById(KEEPER_ID)).thenReturn(keeper);
        when(orderMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(0L);
        when(roleMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(keeperRole());

        service().resign(KEEPER_ID, KEEPER_USER_ID);

        ArgumentCaptor<LambdaQueryWrapper> captor = ArgumentCaptor.forClass(LambdaQueryWrapper.class);
        verify(orderMapper).selectCount(captor.capture());
        InOrder inOrder = inOrder(orderMapper, keeperMapper, userRoleMapper);
        inOrder.verify(orderMapper).selectCount(any(LambdaQueryWrapper.class));
        inOrder.verify(keeperMapper).updateById(keeper);
        inOrder.verify(userRoleMapper).delete(any(LambdaQueryWrapper.class));
    }

    @ParameterizedTest
    @ValueSource(ints = {2, 5, 6})
    void reapplicationReusesProfileWithNewStoreCapacity(int status) {
        Keeper existing = activeKeeper();
        existing.setStatus_wsh(status);
        existing.setMax_pets_wsh(3);

        KeeperCreateRequestDTO request = keeperCreateRequest(99L);
        Merchant nextStore = merchant(99L);
        nextStore.setDefault_max_pets_wsh(7);
        when(merchantMapper.selectById(99L)).thenReturn(nextStore);
        when(keeperMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(existing);

        Keeper result = service().create(request, KEEPER_USER_ID);

        assertEquals(existing.getId_wsh(), result.getId_wsh());
        assertEquals(99L, existing.getMerchant_id_wsh());
        assertEquals(7, existing.getMax_pets_wsh());
        assertEquals("new keeper", existing.getName_wsh());
        assertEquals(StatusCode.KEEPER_PENDING.getValue(), existing.getStatus_wsh());
        verify(fileRecordService).requireQualificationImages(KEEPER_USER_ID, request.getQualification_image_wsh());
        verify(keeperMapper).update(eq(existing), argThat(change -> change.getSqlSet().contains("max_pets_wsh")));
        verify(keeperMapper, never()).insert(any(Keeper.class));
        verify(qualificationService).createOrUpdatePending(any(), any(), any(), any(), any(), any(), any());
    }

    @Test
    void createUsesMerchantDefaultCapacity() {
        Merchant store = merchant(MERCHANT_ID);
        store.setDefault_max_pets_wsh(20);
        when(merchantMapper.selectById(MERCHANT_ID)).thenReturn(store);
        when(keeperMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(null);

        Keeper result = service().create(keeperCreateRequest(MERCHANT_ID), KEEPER_USER_ID);

        store.setDefault_max_pets_wsh(8);
        assertEquals(20, result.getMax_pets_wsh());
        verify(keeperMapper).insert(result);
    }

    @Test
    void profileEditLeavesCapacityAloneAndReturnsTheLatestLimit() {
        Keeper current = activeKeeper();
        current.setMax_pets_wsh(9);
        when(keeperMapper.selectById(KEEPER_ID)).thenReturn(current);
        var edit = new KeeperUpdateRequestDTO();
        edit.setName_wsh("changed");

        assertEquals(9, service().update(KEEPER_ID, edit).getMax_pets_wsh());
        var calls = inOrder(keeperMapper);
        calls.verify(keeperMapper).updateById(argThat((Keeper patch) ->
                "changed".equals(patch.getName_wsh()) && patch.getMax_pets_wsh() == null));
        calls.verify(keeperMapper).selectById(KEEPER_ID);
    }

    @Test
    void onlyOwningMerchantCanSetIndividualCapacity() {
        when(keeperMapper.updateMaxPets(KEEPER_ID, 4, MERCHANT_USER_ID)).thenReturn(1);
        Keeper keeper = activeKeeper();
        keeper.setMax_pets_wsh(4);
        when(keeperMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(keeper);
        when(orderMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(4L);
        service().setMaxPets(KEEPER_ID, 4, MERCHANT_USER_ID);
        assertEquals(4, keeper.getCurrent_pets_wsh());
        assertEquals(StatusCode.KEEPER_BUSY.getValue(), keeper.getStatus_wsh());
        BusinessException denied = assertThrows(BusinessException.class,
                () -> service().setMaxPets(KEEPER_ID, 4, 999L));
        assertEquals(403, denied.getCode());
    }

    @Test
    void raisingCapacityRestoresAvailableKeeperButPreservesManualOffline() {
        Keeper keeper = activeKeeper();
        keeper.setStatus_wsh(StatusCode.KEEPER_BUSY.getValue());
        keeper.setMax_pets_wsh(6);
        Merchant store = merchant(MERCHANT_ID);
        store.setStatus_wsh(StatusCode.MERCHANT_APPROVED.getValue());
        store.setStore_status_wsh(1);
        when(merchantMapper.selectById(MERCHANT_ID)).thenReturn(store);
        when(keeperMapper.updateMaxPets(KEEPER_ID, 6, MERCHANT_USER_ID)).thenReturn(1);
        when(keeperMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(keeper);
        when(orderMapper.selectCount(any(LambdaQueryWrapper.class))).thenReturn(4L);

        service().setMaxPets(KEEPER_ID, 6, MERCHANT_USER_ID);
        assertEquals(StatusCode.KEEPER_ACTIVE.getValue(), keeper.getStatus_wsh());

        keeper.setStatus_wsh(StatusCode.KEEPER_OFFLINE.getValue());
        keeper.setOffline_source_wsh(KeeperServiceImpl.OFFLINE_SOURCE_MANUAL);
        service().setMaxPets(KEEPER_ID, 6, MERCHANT_USER_ID);
        assertEquals(StatusCode.KEEPER_OFFLINE.getValue(), keeper.getStatus_wsh());
    }

    @Test
    void capacityMustBeAPositiveInteger() {
        for (Number invalid : new Number[]{null, 0, -1, 1.5, 2147483648L}) {
            BusinessException error = assertThrows(BusinessException.class,
                    () -> service().setMaxPets(KEEPER_ID, invalid, MERCHANT_USER_ID));
            assertEquals(400, error.getCode());
        }
        org.mockito.Mockito.verifyNoInteractions(keeperMapper);
    }

    @ParameterizedTest
    @ValueSource(ints = {0, 1, 3, 4})
    void createBlocksWhenExistingKeeperIsPendingOrStillEmployed(int status) {
        Keeper existing = activeKeeper();
        existing.setStatus_wsh(status);

        when(merchantMapper.selectById(MERCHANT_ID)).thenReturn(merchant(MERCHANT_ID));
        when(keeperMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(existing);

        assertThrows(BusinessException.class,
                () -> service().create(keeperCreateRequest(MERCHANT_ID), KEEPER_USER_ID));

        verify(keeperMapper, never()).update(any(), any());
        verify(keeperMapper, never()).insert(any(Keeper.class));
        verify(qualificationService, never()).createOrUpdatePending(any(), any(), any(), any(), any(), any(), any());
    }

    private KeeperServiceImpl service() {
        return new KeeperServiceImpl(
                keeperMapper,
                merchantMapper,
                roleMapper,
                userRoleMapper,
                qualificationService,
                orderMapper,
                userMapper,
                fileRecordService,
                serviceItemMapper,
                reviewResultNotifier);
    }

    @Test
    void setOnlineStatusToOfflineRecordsManualSource() {
        Keeper keeper = activeKeeper();
        when(keeperMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(keeper);

        service().setOnlineStatus(KEEPER_ID, StatusCode.KEEPER_OFFLINE.getValue());

        assertEquals(KeeperServiceImpl.OFFLINE_SOURCE_MANUAL, keeper.getOffline_source_wsh());
        verify(keeperMapper).updateById(keeper);
    }

    @Test
    void setOnlineStatusToActiveClearsManualSource() {
        Keeper keeper = activeKeeper();
        keeper.setStatus_wsh(StatusCode.KEEPER_OFFLINE.getValue());
        keeper.setOffline_source_wsh(KeeperServiceImpl.OFFLINE_SOURCE_MANUAL);
        when(keeperMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(keeper);

        service().setOnlineStatus(KEEPER_ID, StatusCode.KEEPER_ACTIVE.getValue());

        assertEquals(KeeperServiceImpl.OFFLINE_SOURCE_SYSTEM, keeper.getOffline_source_wsh());
        assertEquals(StatusCode.KEEPER_ACTIVE.getValue(), keeper.getStatus_wsh());
        verify(keeperMapper).updateById(keeper);
    }

    @Test
    void fullKeeperStaysBusyWhenGoingOnlineOrOpeningTheStore() {
        Keeper keeper = activeKeeper();
        keeper.setStatus_wsh(StatusCode.KEEPER_OFFLINE.getValue());
        keeper.setMax_pets_wsh(2);
        keeper.setCurrent_pets_wsh(3);
        when(keeperMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(keeper);
        stubStoreKeeper(keeper);

        service().setOnlineStatus(KEEPER_ID, StatusCode.KEEPER_ACTIVE.getValue());
        assertEquals(StatusCode.KEEPER_BUSY.getValue(), keeper.getStatus_wsh());
        keeper.setStatus_wsh(StatusCode.KEEPER_OFFLINE.getValue());
        service().syncMerchantStoreStatus(MERCHANT_ID, true);
        assertEquals(StatusCode.KEEPER_BUSY.getValue(), keeper.getStatus_wsh());
    }

    @Test
    void statusChangesRespectFullOccupancyCommittedBeforeTheLock() {
        Keeper keeper = activeKeeper();
        keeper.setMax_pets_wsh(1);
        keeper.setCurrent_pets_wsh(1);
        keeper.setStatus_wsh(StatusCode.KEEPER_BUSY.getValue());
        when(keeperMapper.selectOne(any(LambdaQueryWrapper.class))).thenReturn(keeper);
        stubStoreKeeper(keeper);

        var service = service();
        service.syncMerchantStoreStatus(MERCHANT_ID, false);
        assertThrows(BusinessException.class, () -> service.setOnlineStatus(KEEPER_ID, StatusCode.KEEPER_OFFLINE.getValue()));

        verify(keeperMapper).selectList(argThat(q -> q.getSqlSegment().endsWith("FOR UPDATE")));
        verify(keeperMapper).selectOne(argThat(q -> q.getSqlSegment().endsWith("FOR UPDATE")));
        verify(keeperMapper, never()).updateById(any(Keeper.class));
    }

    private void stubStoreKeeper(Keeper keeper) {
        when(keeperMapper.selectObjs(any(LambdaQueryWrapper.class))).thenReturn(java.util.List.of(KEEPER_ID));
        when(keeperMapper.selectList(any(LambdaQueryWrapper.class))).thenReturn(java.util.List.of(keeper));
    }

    @Test
    void storeOpenSyncDoesNotResetManualOfflineKeeper() {
        Keeper keeper = activeKeeper();
        keeper.setStatus_wsh(StatusCode.KEEPER_OFFLINE.getValue());
        keeper.setOffline_source_wsh(KeeperServiceImpl.OFFLINE_SOURCE_MANUAL);
        stubStoreKeeper(keeper);

        service().syncMerchantStoreStatus(MERCHANT_ID, true);

        assertEquals(StatusCode.KEEPER_OFFLINE.getValue(), keeper.getStatus_wsh());
        assertEquals(KeeperServiceImpl.OFFLINE_SOURCE_MANUAL, keeper.getOffline_source_wsh());
        verify(keeperMapper, never()).updateById(any(Keeper.class));
    }

    @Test
    void storeOpenSyncResetsSystemOfflineKeeperToActive() {
        Keeper keeper = activeKeeper();
        keeper.setStatus_wsh(StatusCode.KEEPER_OFFLINE.getValue());
        keeper.setOffline_source_wsh(KeeperServiceImpl.OFFLINE_SOURCE_SYSTEM);
        stubStoreKeeper(keeper);

        service().syncMerchantStoreStatus(MERCHANT_ID, true);

        assertEquals(StatusCode.KEEPER_ACTIVE.getValue(), keeper.getStatus_wsh());
        assertEquals(KeeperServiceImpl.OFFLINE_SOURCE_SYSTEM, keeper.getOffline_source_wsh());
        verify(keeperMapper).updateById(keeper);
    }

    @Test
    void storeCloseSyncMarksActiveKeeperOfflineWithSystemSource() {
        Keeper keeper = activeKeeper();
        keeper.setOffline_source_wsh(KeeperServiceImpl.OFFLINE_SOURCE_MANUAL);
        stubStoreKeeper(keeper);

        service().syncMerchantStoreStatus(MERCHANT_ID, false);

        assertEquals(StatusCode.KEEPER_OFFLINE.getValue(), keeper.getStatus_wsh());
        assertEquals(KeeperServiceImpl.OFFLINE_SOURCE_SYSTEM, keeper.getOffline_source_wsh());
        verify(keeperMapper).updateById(keeper);
    }

    private Keeper activeKeeper() {
        Keeper keeper = new Keeper();
        keeper.setId_wsh(KEEPER_ID);
        keeper.setUser_id_wsh(KEEPER_USER_ID);
        keeper.setMerchant_id_wsh(MERCHANT_ID);
        keeper.setStatus_wsh(StatusCode.KEEPER_ACTIVE.getValue());
        return keeper;
    }

    private Merchant merchant(Long id) {
        Merchant merchant = new Merchant();
        merchant.setId_wsh(id);
        merchant.setUser_id_wsh(MERCHANT_USER_ID);
        return merchant;
    }

    private Role keeperRole() {
        Role role = new Role();
        role.setId_wsh(KEEPER_ROLE_ID);
        role.setCode_wsh("KEEPER");
        return role;
    }

    private KeeperCreateRequestDTO keeperCreateRequest(Long merchantId) {
        KeeperCreateRequestDTO request = new KeeperCreateRequestDTO();
        request.setMerchant_id_wsh(merchantId);
        request.setName_wsh("new keeper");
        request.setPhone_wsh("13800000000");
        request.setExperience_years_wsh(3);
        request.setBio_wsh("careful");
        request.setQualification_image_wsh("front.png,back.png");
        return request;
    }

}
