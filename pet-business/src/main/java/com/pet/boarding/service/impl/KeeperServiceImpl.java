package com.pet.boarding.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.pet.boarding.dto.KeeperCreateRequestDTO;
import com.pet.boarding.dto.KeeperUpdateRequestDTO;
import com.pet.boarding.entity.Keeper;
import com.pet.boarding.entity.ServiceItem;
import com.pet.boarding.entity.Merchant;
import com.pet.boarding.mapper.KeeperMapper;
import com.pet.boarding.mapper.MerchantMapper;
import com.pet.boarding.service.KeeperService;
import com.pet.boarding.vo.KeeperVO;
import com.pet.common.BusinessException;
import com.pet.common.StatusCode;
import com.pet.common.geo.GeoDistanceUtils;
import com.pet.operation.service.FileRecordService;
import com.pet.operation.service.ReviewResultNotifier;
import com.pet.order.entity.PetOrder;
import com.pet.order.mapper.OrderMapper;
import com.pet.order.occupancy.OrderOccupancy;
import com.pet.qualification.service.QualificationService;
import com.pet.system.entity.Role;
import com.pet.system.entity.User;
import com.pet.system.entity.UserRole;
import com.pet.system.mapper.RoleMapper;
import com.pet.system.mapper.UserMapper;
import com.pet.system.mapper.UserRoleMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 看护者（Keeper）管理服务实现。
 * <p>
 * 负责看护者从入驻申请 → 审核（平台/商家双通道）→ 在职（ACTIVE/OFFLINE/BUSY）→ 离职（辞职/解雇）的全生命周期管理。
 * 同时维护看护者与商家之间的归属关系，以及看护者在系统中的角色权限。
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class KeeperServiceImpl implements KeeperService {

    private final KeeperMapper keeperMapper;
    private final MerchantMapper merchantMapper;
    private final RoleMapper roleMapper;
    private final UserRoleMapper userRoleMapper;
    private final QualificationService qualificationService;
    private final OrderMapper orderMapper;
    private final UserMapper userMapper;
    private final FileRecordService fileRecordService;
    private final com.pet.boarding.mapper.ServiceItemMapper serviceItemMapper;
    private final ReviewResultNotifier reviewResultNotifier;

    @Override
    public List<Keeper> listAll(boolean includeAll) {
        return keeperMapper.selectList(new LambdaQueryWrapper<Keeper>()
                .in(!includeAll, Keeper::getStatus_wsh, StatusCode.KEEPER_BOOKABLE_STATUSES)
                .orderByDesc(Keeper::getCreated_at_wsh));
    }

    /**
     * 业务作用：查询所有待审核的看护者申请。
     * 业务规则：仅返回待审核状态的看护者。
     */
    @Override
    public List<Keeper> listPending() {
        log.info("listPending() 被调用");
        return keeperMapper.selectList(
                new LambdaQueryWrapper<Keeper>().eq(Keeper::getStatus_wsh, StatusCode.KEEPER_PENDING.getValue()));
    }

    /**
     * 业务作用：根据主键ID查询看护者信息，是其他业务方法的底层依赖。
     * 业务规则：查询结果为 null 时抛出 BusinessException。
     * 异常情况：看护者不存在时抛 BusinessException("看护者不存在")。
     */
    @Override
    public Keeper getById(Long id) {
        log.info("getById() 被调用");
        Keeper keeper = keeperMapper.selectById(id);
        if (keeper == null) {
            throw new BusinessException("看护者不存在");
        }
        return keeper;
    }

    /**
     * 业务作用：根据多个看护者ID批量查询。
     * 业务规则：ids 为 null 或空集合时返回空列表。
     */
    @Override
    public List<Keeper> listByIds(Collection<Long> ids) {
        log.info("listByIds() 被调用");
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        return keeperMapper.selectBatchIds(ids);
    }

    /**
     * 业务作用：查询指定商家旗下所有未逻辑删除的看护者。
     * 业务规则：仅返回未逻辑删除（deleted=0）的看护者。
     */
    @Override
    public List<Keeper> findByMerchantId(Long merchantId) {
        log.info("findByMerchantId() 被调用");
        return keeperMapper.selectList(
                new LambdaQueryWrapper<Keeper>()
                        .eq(Keeper::getMerchant_id_wsh, merchantId)
                        .in(Keeper::getStatus_wsh, StatusCode.KEEPER_BOOKABLE_STATUSES)
                        .eq(Keeper::getDeleted_wsh, 0));
    }

    /**
     * 业务作用：基于用户地理位置搜索附近商家下的活跃看护者。
     * 业务规则：仅搜索已审核通过商家下的活跃看护者；距离使用 Haversine 公式。
     */
    @Override
    public List<KeeperVO> searchNearby(double lat, double lng, double radius) {
        log.info("searchNearby() 被调用");
        List<Merchant> nearbyMerchants = merchantMapper.searchNearby(lat, lng, radius);
        if (nearbyMerchants.isEmpty()) {
            return new ArrayList<>();
        }
        Map<Long, Merchant> merchantMap = nearbyMerchants.stream()
                .collect(Collectors.toMap(Merchant::getId_wsh, m -> m));
        List<Long> merchantIds = nearbyMerchants.stream().map(Merchant::getId_wsh).collect(Collectors.toList());

        List<Keeper> keepers = keeperMapper.selectList(
                new LambdaQueryWrapper<Keeper>()
                        .in(Keeper::getMerchant_id_wsh, merchantIds)
                        .eq(Keeper::getStatus_wsh, StatusCode.KEEPER_ACTIVE.getValue()));

        return keepers.stream().map(k -> {
            KeeperVO vo = toListItem(k);
            Merchant m = merchantMap.get(k.getMerchant_id_wsh());
            if (m != null) {
                vo.setMerchant_name_wsh(m.getName_wsh());
                vo.setMerchant_latitude_wsh(m.getLatitude_wsh());
                vo.setMerchant_longitude_wsh(m.getLongitude_wsh());
                vo.setDistance_wsh(GeoDistanceUtils.distanceKm(lat, lng,
                        m.getLatitude_wsh().doubleValue(), m.getLongitude_wsh().doubleValue()));
            }
            return vo;
        }).collect(Collectors.toList());
    }

    /**
     * 业务作用：提交看护者入驻申请，创建或复用看护者记录并同步提交资质审核材料。
     * 被驳回、离职或解雇后重新申请时，复用原记录并重新读取所选门店的接待上限。
     * 业务规则：一个用户不可同时拥有多个待审核/已通过申请；创建后需审核才能 ACTIVE。
     * 状态影响：新增/更新看护者记录（KEEPER_PENDING）；创建/更新资质审核记录。 事务边界：看护者写入 + 资质创建在同一 @Transactional 事务中。
     */
    @Override
    @Transactional
    public Keeper create(KeeperCreateRequestDTO dto, Long userId) {
        log.info("create() 被调用");
        if (dto.getMerchant_id_wsh() == null) {
            throw new BusinessException("必须选择所属商家才能成为看护人");
        }
        Merchant merchant = merchantMapper.selectById(dto.getMerchant_id_wsh());
        if (merchant == null) {
            throw new BusinessException("所选商家不存在");
        }
        fileRecordService.requireQualificationImages(userId, dto.getQualification_image_wsh());
        Keeper keeper = findByUserId(userId);
        if (keeper == null) {
            keeper = new Keeper();
            keeper.setUser_id_wsh(userId);
        } else if (keeper.getStatus_wsh() != StatusCode.KEEPER_REJECTED.getValue()
                && keeper.getStatus_wsh() != StatusCode.KEEPER_RESIGNED.getValue()
                && keeper.getStatus_wsh() != StatusCode.KEEPER_TERMINATED.getValue()) {
            throw new BusinessException("您已有待审核或已通过的看护者申请，不能重复申请");
        }
        keeper.setMerchant_id_wsh(dto.getMerchant_id_wsh());
        keeper.setName_wsh(dto.getName_wsh());
        keeper.setPhone_wsh(resolveApplicantPhone(dto.getPhone_wsh(), userId));
        keeper.setAvatar_wsh(dto.getAvatar_wsh());
        keeper.setExperience_years_wsh(dto.getExperience_years_wsh());
        keeper.setMax_pets_wsh(merchant.defaultMaxPets());
        keeper.setBio_wsh(dto.getBio_wsh());
        keeper.setStatus_wsh(StatusCode.KEEPER_PENDING.getValue());
        if (keeper.getId_wsh() == null) {
            keeperMapper.insert(keeper);
        } else {
            keeperMapper.update(keeper, new LambdaUpdateWrapper<Keeper>()
                    .eq(Keeper::getId_wsh, keeper.getId_wsh())
                    .set(Keeper::getMax_pets_wsh, keeper.getMax_pets_wsh()));
        }
        qualificationService.createOrUpdatePending(
                QualificationService.OWNER_TYPE_KEEPER,
                keeper.getId_wsh(),
                userId,
                QualificationService.QUAL_TYPE_KEEPER_CERTIFICATE,
                "看护资质",
                dto.getQualification_image_wsh(),
                "看护者申请资质");
        return keeper;
    }

    /**
     * 解析申请人手机号：优先使用提交值，空值或脱敏值（含 *）时回退到用户账户里的真实手机号。
     * 用户端 /users/me 已做脱敏，这里保证 keeper 表仍保存完整号码。
     */
    private String resolveApplicantPhone(String submittedPhone, Long userId) {
        if (StringUtils.hasText(submittedPhone) && !submittedPhone.contains("*")) {
            return submittedPhone;
        }
        User user = userMapper.selectById(userId);
        if (user != null && StringUtils.hasText(user.getPhone_wsh())) {
            return user.getPhone_wsh();
        }
        return submittedPhone;
    }

    @Override
    @Transactional
    public Keeper update(Long id, KeeperUpdateRequestDTO dto) {
        Keeper patch = new Keeper();
        patch.setId_wsh(id);
        patch.setName_wsh(dto.getName_wsh());
        patch.setPhone_wsh(dto.getPhone_wsh());
        patch.setAvatar_wsh(dto.getAvatar_wsh());
        patch.setExperience_years_wsh(dto.getExperience_years_wsh());
        patch.setBio_wsh(dto.getBio_wsh());
        keeperMapper.updateById(patch);
        return getById(id);
    }

    @Override
    @Transactional
    public Keeper setMaxPets(Long id, Number maxPets, Long merchantUserId) {
        if (keeperMapper.updateMaxPets(id, KeeperService.requireMaxPets(maxPets), merchantUserId) == 0) {
            throw new BusinessException(403, "仅所属商家可以设置看护者接待容量");
        }
        return refreshCurrentPets(id);
    }

    private Keeper lockKeeper(Long keeperId) {
        return keeperMapper.selectOne(new LambdaQueryWrapper<Keeper>()
                .eq(Keeper::getId_wsh, keeperId).last("FOR UPDATE"));
    }

    @Override
    @Transactional
    public Keeper refreshCurrentPets(Long keeperId) {
        if (keeperId == null) return null;
        Keeper keeper = lockKeeper(keeperId);
        if (keeper == null || keeper.getStatus_wsh() == null
                || !StatusCode.KEEPER_BOOKABLE_STATUSES.contains(keeper.getStatus_wsh())) {
            return keeper;
        }
        keeper.setCurrent_pets_wsh(orderMapper.selectCount(OrderMapper.currentPets(keeperId)).intValue());
        if (Integer.valueOf(OFFLINE_SOURCE_MANUAL).equals(keeper.getOffline_source_wsh())) {
            keeper.setStatus_wsh(StatusCode.KEEPER_OFFLINE.getValue());
        } else if (keeper.atCapacity()) {
            keeper.setStatus_wsh(StatusCode.KEEPER_BUSY.getValue());
        } else {
            Merchant merchant = merchantMapper.selectById(keeper.getMerchant_id_wsh());
            boolean open = merchant != null && Integer.valueOf(StatusCode.MERCHANT_APPROVED.getValue()).equals(merchant.getStatus_wsh())
                    && Integer.valueOf(1).equals(merchant.getStore_status_wsh());
            keeper.setStatus_wsh((open ? StatusCode.KEEPER_ACTIVE : StatusCode.KEEPER_OFFLINE).getValue());
        }
        keeperMapper.updateById(keeper);
        return keeper;
    }

    /**
     * 业务作用：物理删除看护者记录并回收 KEEPER 角色。
     * 业务规则：物理删除不可恢复；删除后同步回收角色权限。
     * 状态影响：删除 keeper 记录；删除 user_role 关联。 事务边界：删除 + 角色回收在同一事务中。
     */
    @Override
    @Transactional
    public void delete(Long id) {
        log.info("delete() 被调用");
        Keeper keeper = getById(id);
        keeperMapper.deleteById(id);
        revokeKeeperRole(keeper.getUser_id_wsh());
    }

    /**
     * 业务作用：看护者主动申请离职，状态变为辞职并回收 KEEPER 角色。
     * 状态影响：status → KEEPER_RESIGNED；回收 KEEPER 角色。 事务边界：状态变更 + 角色回收在同一事务中。
     * 异常情况：非本人抛 403；状态不允许抛 400；有未完成订单抛 400。
     */
    @Override
    @Transactional
    public void resign(Long id, Long userId) {
        log.info("resign() 被调用");
        Keeper keeper = getById(id);
        if (keeper.getUser_id_wsh() == null || !keeper.getUser_id_wsh().equals(userId)) {
            throw new BusinessException(403, "仅看护者本人可以辞职");
        }
        assertEmploymentActionAllowed(keeper);
        keeper.setStatus_wsh(StatusCode.KEEPER_RESIGNED.getValue());
        keeperMapper.updateById(keeper);
        revokeKeeperRole(keeper.getUser_id_wsh());
    }

    /**
     * 业务作用：商家 owner 解雇旗下看护者，状态变为解雇并回收 KEEPER 角色。
     * 状态影响：status → KEEPER_TERMINATED；回收 KEEPER 角色。 事务边界：状态变更 + 角色回收在同一事务中。
     * 异常情况：非本商家抛 403；状态不允许抛 400；有未完成订单抛 400。
     */
    @Override
    @Transactional
    public void terminateByMerchant(Long id, Long merchantUserId) {
        log.info("terminateByMerchant() 被调用");
        Keeper keeper = getById(id);
        Merchant merchant = requireMerchantByUserId(merchantUserId);
        if (!merchant.getId_wsh().equals(keeper.getMerchant_id_wsh())) {
            throw new BusinessException(403, "仅所属商家可以终止该看护者的雇佣关系");
        }
        assertEmploymentActionAllowed(keeper);
        keeper.setStatus_wsh(StatusCode.KEEPER_TERMINATED.getValue());
        keeperMapper.updateById(keeper);
        revokeKeeperRole(keeper.getUser_id_wsh());
    }

    @Override
    @Transactional
    public void setOnlineStatus(Long id, int status) {
        log.info("setOnlineStatus() 被调用");
        if (status != StatusCode.KEEPER_ACTIVE.getValue() && status != StatusCode.KEEPER_OFFLINE.getValue()
                && status != StatusCode.KEEPER_BUSY.getValue()) {
            throw new BusinessException("无效的在线状态");
        }
        Keeper keeper = lockKeeper(id);
        if (keeper == null) throw new BusinessException("看护者不存在");
        if (keeper.getStatus_wsh() == null || !StatusCode.KEEPER_BOOKABLE_STATUSES.contains(keeper.getStatus_wsh())) {
            throw new BusinessException("当前状态不可切换在线状态");
        }
        if (keeper.getStatus_wsh() == StatusCode.KEEPER_BUSY.getValue()) {
            throw new BusinessException("忙碌状态不可手动切换，请等待当前订单完成后自动恢复");
        }
        keeper.setStatus_wsh(status == StatusCode.KEEPER_ACTIVE.getValue() && keeper.atCapacity()
                ? StatusCode.KEEPER_BUSY.getValue() : status);
        keeper.setOffline_source_wsh(status == StatusCode.KEEPER_OFFLINE.getValue()
                ? OFFLINE_SOURCE_MANUAL : OFFLINE_SOURCE_SYSTEM);
        keeperMapper.updateById(keeper);
    }

    @Override
    @Transactional
    public void syncMerchantStoreStatus(Long merchantId, boolean storeOpen) {
        log.info("syncMerchantStoreStatus() 被调用, merchantId={}, storeOpen={}", merchantId, storeOpen);
        // 门店列没有索引，先取主键，再锁定本店人员读取最新在住数，避免覆盖并发收宠。
        List<Long> ids = keeperMapper.selectObjs(new LambdaQueryWrapper<Keeper>()
                .select(Keeper::getId_wsh).eq(Keeper::getMerchant_id_wsh, merchantId));
        if (ids.isEmpty()) return;
        List<Keeper> keepers = keeperMapper.selectList(new LambdaQueryWrapper<Keeper>()
                .in(Keeper::getId_wsh, ids).eq(Keeper::getMerchant_id_wsh, merchantId).last("FOR UPDATE"));
        int from = (storeOpen ? StatusCode.KEEPER_OFFLINE : StatusCode.KEEPER_ACTIVE).getValue();
        for (Keeper keeper : keepers) {
            if (keeper.getStatus_wsh() != null && keeper.getStatus_wsh() != from) continue;
            if (storeOpen && Integer.valueOf(OFFLINE_SOURCE_MANUAL).equals(keeper.getOffline_source_wsh())) continue;
            StatusCode target = storeOpen ? StatusCode.KEEPER_ACTIVE : StatusCode.KEEPER_OFFLINE;
            if (storeOpen && keeper.atCapacity()) target = StatusCode.KEEPER_BUSY;
            keeper.setStatus_wsh(target.getValue());
            keeper.setOffline_source_wsh(OFFLINE_SOURCE_SYSTEM);
            keeperMapper.updateById(keeper);
        }
    }

    /**
     * 批量补齐所属门店和最低服务价，附近搜索已携带店名。
     */
    @Override
    public void fillMerchantInfo(List<KeeperVO> keepers) {
        if (keepers == null || keepers.isEmpty()) {
            return;
        }
        Set<Long> merchantIds = keepers.stream()
                .map(KeeperVO::getMerchant_id_wsh)
                .filter(java.util.Objects::nonNull)
                .collect(java.util.stream.Collectors.toSet());
        if (merchantIds.isEmpty()) {
            return;
        }
        if (keepers.stream().anyMatch(k -> k.getMerchant_name_wsh() == null)) {
            Map<Long, Merchant> stores = merchantMapper.selectList(new LambdaQueryWrapper<Merchant>()
                    .select(Merchant::getId_wsh, Merchant::getName_wsh)
                    .in(Merchant::getId_wsh, merchantIds)).stream()
                    .collect(Collectors.toMap(Merchant::getId_wsh, m -> m));
            for (KeeperVO keeper : keepers) {
                Merchant store = stores.get(keeper.getMerchant_id_wsh());
                if (store != null) keeper.setMerchant_name_wsh(store.getName_wsh());
            }
        }
        List<ServiceItem> items = serviceItemMapper.selectList(
                new LambdaQueryWrapper<ServiceItem>()
                        .in(ServiceItem::getMerchant_id_wsh, merchantIds)
                        .eq(ServiceItem::getStatus_wsh, StatusCode.SERVICE_ENABLED.getValue())
                        .isNotNull(ServiceItem::getPrice_wsh));
        java.util.Map<Long, java.math.BigDecimal> minByMerchant = new java.util.HashMap<>();
        for (ServiceItem item : items) {
            minByMerchant.merge(item.getMerchant_id_wsh(), item.getPrice_wsh(),
                    (a, b) -> a.compareTo(b) <= 0 ? a : b);
        }
        keepers.forEach(vo -> vo.setMin_price_wsh(minByMerchant.get(vo.getMerchant_id_wsh())));
    }

    @Override
    public KeeperVO getCurrentKeeper(Long userId) {
        KeeperVO keeper = toDTO(findByUserId(userId));
        if (keeper == null) return null;
        Merchant merchant = merchantMapper.selectById(keeper.getMerchant_id_wsh());
        if (merchant != null) keeper.setMerchant_name_wsh(merchant.getName_wsh());
        // 仅在本人工作台查询，公开列表与详情不展示订单金额。
        OrderMapper.KeeperStats stats = orderMapper.selectKeeperStats(keeper.getId_wsh());
        keeper.setCompleted_orders_wsh(stats.completed_orders_wsh());
        keeper.setCompleted_amount_wsh(stats.completed_amount_wsh());
        return keeper;
    }

    @Override
    public KeeperVO toDTO(Keeper entity) {
        if (entity == null) return null;
        KeeperVO vo = toListItem(entity);
        vo.setQualifications_wsh(qualificationService.listByOwner(
                QualificationService.OWNER_TYPE_KEEPER, entity.getId_wsh(), true));
        return vo;
    }

    /**
     * 业务作用：根据用户ID查询最新的看护者记录（支持多次申请场景）。
     * 业务规则：一个用户可以有多次看护者申请记录，按 ID 倒序取最新。
     */
    @Override
    public Keeper findByUserId(Long userId) {
        log.info("findByUserId() 被调用");
        return keeperMapper.selectOne(
                new LambdaQueryWrapper<Keeper>()
                        .eq(Keeper::getUser_id_wsh, userId)
                        .orderByDesc(Keeper::getId_wsh)
                        .last("LIMIT 1"));
    }

    /**
     * 业务作用：商家 owner 查询归属本商家的所有待审核看护者申请。
     * 业务规则：必须先校验商家身份；仅返回待审核状态的看护者。
     */
    @Override
    public List<Keeper> listPendingByMerchant(Long merchantUserId) {
        log.info("listPendingByMerchant() 被调用");
        Merchant merchant = requireMerchantByUserId(merchantUserId);
        if (merchant == null) {
            throw new BusinessException("您没有商家信息");
        }
        return keeperMapper.selectList(
                new LambdaQueryWrapper<Keeper>()
                        .eq(Keeper::getMerchant_id_wsh, merchant.getId_wsh())
                        .eq(Keeper::getStatus_wsh, StatusCode.KEEPER_PENDING.getValue()));
    }

    /**
     * 业务作用：商家 owner 审核通过归属本商家的看护者入驻申请。
     * 状态影响：status: KEEPER_PENDING → KEEPER_ACTIVE；新增 user_role 记录。 事务边界：状态变更 + 角色授予在同一事务中。
     * 异常情况：不是待审核状态抛 BusinessException；无权限审核抛 BusinessException。
     */
    @Override
    @Transactional
    public void approveByMerchant(Long id, Long merchantUserId) {
        log.info("approveByMerchant() 被调用");
        Keeper keeper = getById(id);
        if (keeper.getStatus_wsh() != StatusCode.KEEPER_PENDING.getValue()) {
            throw new BusinessException("该看护者不在待审核状态");
        }
        Merchant merchant = requireMerchantByUserId(merchantUserId);
        if (!merchant.getId_wsh().equals(keeper.getMerchant_id_wsh())) {
            throw new BusinessException("无权审核此看护者申请");
        }
        keeper.setStatus_wsh(StatusCode.KEEPER_ACTIVE.getValue());
        keeperMapper.updateById(keeper);
        grantKeeperRole(keeper.getUser_id_wsh());
        qualificationService.approvePendingByOwner(
                QualificationService.OWNER_TYPE_KEEPER, keeper.getId_wsh(), merchantUserId);
        reviewResultNotifier.notifyResult(keeper.getUser_id_wsh(), keeper.getId_wsh(),
                "看护者入驻申请", true, null);
    }

    /**
     * 业务作用：商家 owner 驳回归属本商家的看护者入驻申请。
     * 状态影响：status: KEEPER_PENDING → KEEPER_REJECTED。 事务边界：状态变更在同一事务中。
     * 异常情况：不是待审核状态抛 BusinessException；无权限审核抛 BusinessException。
     */
    @Override
    @Transactional
    public void rejectByMerchant(Long id, Long merchantUserId) {
        log.info("rejectByMerchant() 被调用");
        Keeper keeper = getById(id);
        if (keeper.getStatus_wsh() != StatusCode.KEEPER_PENDING.getValue()) {
            throw new BusinessException("该看护者不在待审核状态");
        }
        Merchant merchant = requireMerchantByUserId(merchantUserId);
        if (!merchant.getId_wsh().equals(keeper.getMerchant_id_wsh())) {
            throw new BusinessException("无权审核此看护者申请");
        }
        keeper.setStatus_wsh(StatusCode.KEEPER_REJECTED.getValue());
        keeperMapper.updateById(keeper);
        reviewResultNotifier.notifyResult(keeper.getUser_id_wsh(), keeper.getId_wsh(),
                "看护者入驻申请", false, null);
    }

    /**
     * 校验是否允许执行离职或解雇操作。
     * <p>
     * <b>前置条件：</b>
     * <ul>
     *   <li>看护者状态必须为 ACTIVE、OFFLINE 或 BUSY 之一</li>
     *   <li>看护者名下没有未完成的订单（包含 PENDING / PAID / CONFIRMED 等阻塞状态）</li>
     * </ul>
     *
     * @param keeper 看护者实体
     * @throws BusinessException 如果状态不允许或有未完成订单
     */
    private void assertEmploymentActionAllowed(Keeper keeper) {
        Integer status = keeper.getStatus_wsh();
        if (status == null
                || (status != StatusCode.KEEPER_ACTIVE.getValue()
                && status != StatusCode.KEEPER_OFFLINE.getValue()
                && status != StatusCode.KEEPER_BUSY.getValue())) {
            throw new BusinessException(400, "当前看护者状态不允许辞职或终止雇佣");
        }
        Long blockingOrders = orderMapper.selectCount(new LambdaQueryWrapper<PetOrder>()
                .eq(PetOrder::getKeeper_id_wsh, keeper.getId_wsh())
                .in(PetOrder::getStatus_wsh, OrderOccupancy.BOOKING_STATUSES));
        if (blockingOrders != null && blockingOrders > 0) {
            throw new BusinessException(400, "该看护者还有未完成的订单");
        }
    }

    /**
     * 根据用户ID查询商家并校验其存在性。
     *
     * @param merchantUserId 商家的用户ID
     * @return 商家实体
     * @throws BusinessException 如果商家不存在
     */
    private Merchant requireMerchantByUserId(Long merchantUserId) {
        Merchant merchant = merchantMapper.selectOne(
                new LambdaQueryWrapper<Merchant>()
                        .eq(Merchant::getUser_id_wsh, merchantUserId)
                        .last("LIMIT 1"));
        if (merchant == null) {
            throw new BusinessException(404, "商家不存在");
        }
        return merchant;
    }

    /**
     * 授予用户 KEEPER 角色。
     * <p>
     * <b>数据流：</b>
     * <ol>
     *   <li>查找角色表中 code = "KEEPER" 的角色</li>
     *   <li>如果用户尚无此角色，先尝试恢复已软删除的角色记录，否则新建</li>
     * </ol>
     *
     * @param userId 用户ID
     */
    private void grantKeeperRole(Long userId) {
        Role keeperRole = findKeeperRole();
        if (keeperRole != null && userId != null) {
            LambdaQueryWrapper<UserRole> qw = new LambdaQueryWrapper<UserRole>()
                    .eq(UserRole::getUser_id_wsh, userId)
                    .eq(UserRole::getRole_id_wsh, keeperRole.getId_wsh());
            if (userRoleMapper.selectCount(qw) == 0) {
                if (userRoleMapper.restoreUserRole(userId, keeperRole.getId_wsh()) > 0) {
                    return;
                }
                UserRole ur = new UserRole();
                ur.setUser_id_wsh(userId);
                ur.setRole_id_wsh(keeperRole.getId_wsh());
                userRoleMapper.insert(ur);
            }
        }
    }

    /**
     * 回收用户的 KEEPER 角色。
     *
     * @param userId 用户ID
     */
    private void revokeKeeperRole(Long userId) {
        Role keeperRole = findKeeperRole();
        if (keeperRole != null && userId != null) {
            userRoleMapper.delete(new LambdaQueryWrapper<UserRole>()
                    .eq(UserRole::getUser_id_wsh, userId)
                    .eq(UserRole::getRole_id_wsh, keeperRole.getId_wsh()));
        }
    }

    /**
     * 查找系统中 KEEPER 角色的定义。
     *
     * @return 角色实体，未配置时返回 null
     */
    private Role findKeeperRole() {
        return roleMapper.selectOne(new LambdaQueryWrapper<Role>().eq(Role::getCode_wsh, "KEEPER"));
    }

    @Override
    public KeeperVO toListItem(Keeper k) {
        KeeperVO vo = new KeeperVO();
        vo.setId_wsh(k.getId_wsh());
        vo.setMerchant_id_wsh(k.getMerchant_id_wsh());
        vo.setUser_id_wsh(k.getUser_id_wsh());
        vo.setName_wsh(k.getName_wsh());
        vo.setPhone_wsh(k.getPhone_wsh());
        vo.setAvatar_wsh(k.getAvatar_wsh());
        vo.setExperience_years_wsh(k.getExperience_years_wsh());
        vo.setCompletion_rate_wsh(k.getCompletion_rate_wsh());
        vo.setComplaint_rate_wsh(k.getComplaint_rate_wsh());
        vo.setMax_pets_wsh(k.getMax_pets_wsh());
        vo.setCurrent_pets_wsh(k.getCurrent_pets_wsh());
        vo.setBio_wsh(k.getBio_wsh());
        vo.setStatus_wsh(k.getStatus_wsh());
        return vo;
    }
}
