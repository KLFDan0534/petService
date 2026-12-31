package com.pet.boarding.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.pet.boarding.dto.MerchantCreateRequestDTO;
import com.pet.boarding.dto.MerchantDTO;
import com.pet.boarding.dto.MerchantUpdateRequestDTO;
import com.pet.boarding.entity.BusinessHours;
import com.pet.boarding.entity.Keeper;
import com.pet.boarding.entity.Merchant;
import com.pet.boarding.mapper.BusinessHoursMapper;
import com.pet.boarding.mapper.MerchantMapper;
import com.pet.boarding.service.MerchantService;
import com.pet.boarding.service.KeeperService;
import com.pet.boarding.constant.MerchantStoreConstants;
import com.pet.common.BusinessException;
import com.pet.common.BookingErrorCode;
import com.pet.common.StatusCode;
import com.pet.common.geo.GeoDistanceUtils;
import com.pet.operation.service.ReviewResultNotifier;
import com.pet.qualification.service.QualificationService;
import com.pet.system.entity.User;
import com.pet.system.mapper.UserMapper;
import com.pet.system.service.RoleGrantService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.List;

/**
 * 商家管理服务实现。
 * <p>
 * 负责商家入驻、审核、信息维护、店铺营业模式切换以及店铺营业状态的实时计算。
 * 店铺营业状态由 审核状态 + 营业模式 + 营业时间配置 三者联动决定。
 */
@Service
@Slf4j
@RequiredArgsConstructor
public class MerchantServiceImpl implements MerchantService {

    private final MerchantMapper merchantMapper;
    private final QualificationService qualificationService;
    private final BusinessHoursMapper businessHoursMapper;
    private final KeeperService keeperService;
    private final UserMapper userMapper;
    private final RoleGrantService roleGrantService;
    private final ReviewResultNotifier reviewResultNotifier;

    /**
     * 【未来预约资格判定（唯一业务实现）】
     * 只判定「审核通过」与「开放未来预约」两条规则，不查库、不处理商家不存在。
     * 调用方（OrderServiceImpl / ServiceAvailabilityServiceImpl）各自保留
     * 「商家不存在」的 HTTP 码 / 错误码 / 文案差异，本方法统一后两条判定。
     */
    public static void assertFutureBookingEligible(Merchant merchant) {
        assertMerchantApproved(merchant);
        if (merchant.getFuture_booking_enabled_wsh() == null
                || merchant.getFuture_booking_enabled_wsh() != 1) {
            throw new BusinessException(400, BookingErrorCode.FUTURE_BOOKING_DISABLED, "商家未开放未来预约");
        }
    }

    /**
     * 【商家审核状态判定】新订单准入与存量订单履约共用。
     * 只校验审核状态，不含未来预约开关——开关只约束新订单准入（规则 A）。
     */
    public static void assertMerchantApproved(Merchant merchant) {
        if (merchant == null || merchant.getStatus_wsh() == null
                || merchant.getStatus_wsh() != StatusCode.MERCHANT_APPROVED.getValue()) {
            throw new BusinessException(400, BookingErrorCode.MERCHANT_NOT_APPROVED, "商家未通过审核");
        }
    }

    /**
     * 业务作用：获取系统中所有商家的全量列表。
     * 业务规则：返回所有状态的商家（含待审核、已驳回、已通过），不做状态过滤。
     * 注意事项：数据量大时需要考虑分页。
     */
    @Override
    public List<Merchant> listAll() {
        log.info("listAll() 被调用");
        return merchantMapper.selectList(
                new LambdaQueryWrapper<Merchant>().orderByDesc(Merchant::getCreated_at_wsh));
    }

    /**
     * 业务作用：根据主键ID查询商家信息，是其他业务方法的底层依赖。
     * 业务规则：查询结果为 null 时抛出 BusinessException，确保调用方获得有效的商家实体。
     * 异常情况：商家不存在时抛出 BusinessException("商家不存在")。
     */
    @Override
    public Merchant getById(Long id) {
        log.info("getById() 被调用");
        Merchant merchant = merchantMapper.selectById(id);
        if (merchant == null) {
            throw new BusinessException("商家不存在");
        }
        return merchant;
    }

    /**
     * 业务作用：根据多个商家ID批量查询，减少数据库查询次数。
     * 业务规则：ids 为 null 或空集合时返回空列表，不做数据库查询。
     */
    @Override
    public List<Merchant> listByIds(Collection<Long> ids) {
        log.info("listByIds() 被调用");
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        return merchantMapper.selectBatchIds(ids);
    }

    /**
     * 业务作用：基于用户地理位置和半径搜索附近已审核通过的商家。
     * 业务规则：仅搜索已审核通过且未逻辑删除的商家；radius 单位为公里。
     */
    @Override
    public List<MerchantDTO> searchNearby(double lat, double lng, double radius) {
        log.info("searchNearby() 被调用");
        List<Merchant> merchants = merchantMapper.searchNearby(lat, lng, radius);
        if (merchants == null || merchants.isEmpty()) {
            return List.of();
        }
        Set<Long> openIds = openMerchantIds(merchants);
        return merchants.stream().map(m -> {
            MerchantDTO dto = toDTO(m, openIds);
            double d = GeoDistanceUtils.distanceKm(lat, lng,
                    m.getLatitude_wsh().doubleValue(), m.getLongitude_wsh().doubleValue());
            dto.setDistance_wsh(Math.round(d * 100.0) / 100.0); // Java 侧再算一次距离，保留两位小数
            return dto;
        }).toList();
    }

    /**
     * 业务作用：查询用户是否已入驻成为商家。
     * 业务规则：一个用户最多拥有一个商家账号；未找到时返回 null 而非抛异常。
     */
    @Override
    public Merchant findByUserId(Long userId) {
        log.info("findByUserId() 被调用");
        return merchantMapper.selectOne(
                new LambdaQueryWrapper<Merchant>().eq(Merchant::getUser_id_wsh, userId));
    }

    /**
     * 事务边界：
     * 商家写入 + 资质创建在同一 @Transactional 事务中。
     *
     * 业务作用：提交商家入驻申请，新建商家记录并同步创建资质审核记录。
     * 业务规则：创建后必须经 admin 审核才能营业；创建即提交资质审核。
     */
    @Override
    @Transactional
    public Merchant create(MerchantCreateRequestDTO dto, Long userId) {
        log.info("create() 被调用");
        validateLocation(dto.getAddress_wsh(), dto.getLatitude_wsh(), dto.getLongitude_wsh());
        Merchant merchant = new Merchant();
        merchant.setUser_id_wsh(userId);
        merchant.setName_wsh(dto.getName_wsh());
        merchant.setPhone_wsh(dto.getPhone_wsh());
        merchant.setAddress_wsh(dto.getAddress_wsh());
        merchant.setLatitude_wsh(dto.getLatitude_wsh());
        merchant.setLongitude_wsh(dto.getLongitude_wsh());
        merchant.setDescription_wsh(dto.getDescription_wsh());
        // 执照缺省时回退用资质图片
        merchant.setBusiness_license_wsh(firstText(dto.getBusiness_license_wsh(), dto.getQualification_image_wsh()));
        merchant.setStatus_wsh(StatusCode.MERCHANT_PENDING.getValue());
        merchant.setStore_mode_wsh(MerchantStoreConstants.MODE_AUTO);
        merchant.setStore_status_wsh(MerchantStoreConstants.STATUS_CLOSED);
        merchant.setFuture_booking_enabled_wsh(dto.getFuture_booking_enabled_wsh() == null
                ? 1 : dto.getFuture_booking_enabled_wsh());
        merchantMapper.insert(merchant);
        qualificationService.createPending(
                QualificationService.OWNER_TYPE_MERCHANT,
                merchant.getId_wsh(),
                userId,
                QualificationService.QUAL_TYPE_BUSINESS_LICENSE,
                "营业执照",
                merchant.getBusiness_license_wsh(),
                "商户入驻资质");
        return merchant;
    }

    /**
     * 事务边界：
     * 查询 + 更新在同一事务中。
     *
     * 业务作用：修改商家的基础信息（名称、电话、地址、描述等）。
     * 业务规则：仅更新非 null 字段，不修改审核状态或营业模式。
     */
    @Override
    @Transactional
    public Merchant update(Long id, MerchantUpdateRequestDTO dto) {
        validateLocation(dto.getAddress_wsh(), dto.getLatitude_wsh(), dto.getLongitude_wsh());
        Integer enabled = dto.getFuture_booking_enabled_wsh();
        if (enabled != null && enabled != 0 && enabled != 1) {
            throw new BusinessException(400, "未来预约开关仅允许设置为 0 或 1");
        }
        Integer required = dto.getAttendance_required_wsh();
        if (required != null && required != 0 && required != 1) {
            throw new BusinessException(400, "考勤打卡开关仅允许设置为 0 或 1");
        }
        Merchant patch = new Merchant();
        patch.setName_wsh(dto.getName_wsh());
        patch.setPhone_wsh(dto.getPhone_wsh());
        patch.setAddress_wsh(dto.getAddress_wsh());
        patch.setLatitude_wsh(dto.getLatitude_wsh());
        patch.setLongitude_wsh(dto.getLongitude_wsh());
        patch.setDescription_wsh(dto.getDescription_wsh());
        patch.setFuture_booking_enabled_wsh(enabled);
        patch.setAttendance_required_wsh(required);
        var changes = new LambdaUpdateWrapper<Merchant>().eq(Merchant::getId_wsh, id);
        if (dto.getDefault_max_pets_wsh() != null) {
            changes.set(Merchant::getDefault_max_pets_wsh, KeeperService.requireMaxPets(dto.getDefault_max_pets_wsh()));
        }
        merchantMapper.update(patch, changes);
        return getById(id);
    }

    private void validateLocation(String address, BigDecimal latitude, BigDecimal longitude) {
        if (address == null && latitude == null && longitude == null) return;
        if ((address != null && address.isBlank()) || !GeoDistanceUtils.isValidCoordinate(latitude, longitude)) {
            throw new BusinessException(400, "请确认门店地址并填写有效的经纬度");
        }
    }

    /**
     * 业务作用：将商家实体转换为前端展示所需的 DTO（含资质信息和实时店铺状态）。
     * 业务规则：店铺状态实时计算而非直接使用 DB 值；仅返回启用状态的资质记录。
     */
    @Override
    public MerchantDTO toDTO(Merchant entity) {
        if (entity == null) return null;
        MerchantDTO dto = toDTO(entity, openMerchantIds(List.of(entity)));
        dto.setRating_wsh(merchantRatings().get(entity.getId_wsh()));
        return dto;
    }

    @Override
    public List<MerchantDTO> toDTOList(List<Merchant> entities) {
        if (entities == null || entities.isEmpty()) {
            return List.of();
        }
        Set<Long> openIds = openMerchantIds(entities);
        Map<Long, Double> ratings = merchantRatings();
        return entities.stream().map(e -> {
            MerchantDTO dto = toDTO(e, openIds);
            dto.setRating_wsh(ratings.get(e.getId_wsh()));
            return dto;
        }).toList();
    }

    /**
     * 商家评分 = 旗下所有服务评价的平均分；没有评价的商家不出现在 Map 中（DTO 为 null）。
     */
    private Map<Long, Double> merchantRatings() {
        Map<Long, Double> map = new HashMap<>();
        for (Map<String, Object> row : merchantMapper.selectMerchantRatings()) {
            map.put(((Number) row.get("merchantId")).longValue(), ((Number) row.get("rating")).doubleValue());
        }
        return map;
    }

    private MerchantDTO toDTO(Merchant entity, Set<Long> openIds) {
        if (entity == null) return null;
        MerchantDTO dto = new MerchantDTO();
        dto.setId_wsh(entity.getId_wsh());
        dto.setUser_id_wsh(entity.getUser_id_wsh());
        dto.setName_wsh(entity.getName_wsh());
        dto.setPhone_wsh(entity.getPhone_wsh());
        dto.setAddress_wsh(entity.getAddress_wsh());
        dto.setLatitude_wsh(entity.getLatitude_wsh());
        dto.setLongitude_wsh(entity.getLongitude_wsh());
        dto.setDescription_wsh(entity.getDescription_wsh());
        dto.setBusiness_license_wsh(entity.getBusiness_license_wsh());
        dto.setStatus_wsh(entity.getStatus_wsh());
        dto.setStore_mode_wsh(entity.getStore_mode_wsh());
        dto.setStore_status_wsh(openIds.contains(entity.getId_wsh()) ? MerchantStoreConstants.STATUS_OPEN : MerchantStoreConstants.STATUS_CLOSED);
        dto.setFuture_booking_enabled_wsh(entity.getFuture_booking_enabled_wsh() == null ? 1 : entity.getFuture_booking_enabled_wsh());
        dto.setAttendance_required_wsh(entity.getAttendance_required_wsh() == null ? 1 : entity.getAttendance_required_wsh());
        dto.setDefault_max_pets_wsh(entity.defaultMaxPets());
        fillOwnerInfo(dto, entity);
        dto.setQualifications_wsh(qualificationService.listByOwner(
                QualificationService.OWNER_TYPE_MERCHANT, entity.getId_wsh(), true));
        dto.setCreated_at_wsh(entity.getCreated_at_wsh());
        return dto;
    }

    /**
     * 【填充店主信息】
     *
     * 业务作用：
     * 查询该店铺归属用户（店主）的昵称、头像，并在店主同时是看护者时
     * 填充其看护者主页ID，便于前端展示“这家店铺属于谁”并提供店主主页入口。
     *
     * 业务规则：
     * 店主用户不存在时静默跳过；店主没有看护者档案时 owner_keeper_id_wsh 保持为空。
     */
    private void fillOwnerInfo(MerchantDTO dto, Merchant entity) {
        Long ownerUserId = entity.getUser_id_wsh();
        if (ownerUserId == null) {
            return;
        }
        User owner = userMapper.selectById(ownerUserId);
        if (owner != null) {
            dto.setOwner_name_wsh(owner.getNickname_wsh() != null && !owner.getNickname_wsh().isBlank()
                    ? owner.getNickname_wsh() : owner.getUsername_wsh());
            dto.setOwner_avatar_wsh(owner.getAvatar_wsh());
        }
        Keeper ownerKeeper = keeperService.findByUserId(ownerUserId);
        if (ownerKeeper != null) {
            dto.setOwner_keeper_id_wsh(ownerKeeper.getId_wsh());
        }
    }

    /**
     * 取两个字符串中第一个非空非空白的值，如果都为空则返回 null。
     */
    private String firstText(String first, String second) {
        return first != null && !first.isBlank() ? first : second;
    }

    /**
     * 事务边界：
     * 状态更新 + 店铺刷新在同一事务中。
     *
     * 业务作用：平台管理员审核通过商家入驻申请。
     * 业务规则：审核通过后进入自动模式；立即根据当前时间计算店铺是否应该开门。
     */
    @Override
    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    @CacheEvict(cacheNames = {"service-item-page", "serviceItem"}, allEntries = true)
    public void approve(Long id) {
        log.info("approve() 被调用");
        Merchant merchant = getById(id);
        merchant.setStatus_wsh(StatusCode.MERCHANT_APPROVED.getValue());
        merchant.setStore_mode_wsh(MerchantStoreConstants.MODE_AUTO);
        merchantMapper.updateById(merchant);
        // 审核通过后才授予商家后台权限，和照护师审核的角色状态保持一致。
        if (merchant.getUser_id_wsh() != null) {
            roleGrantService.grantRoleToUser(merchant.getUser_id_wsh(), "MERCHANT");
        }
        if (merchant != null) refreshStoreStates(List.of(merchant));
        reviewResultNotifier.notifyResult(merchant.getUser_id_wsh(), merchant.getId_wsh(),
                "商家入驻申请", true, null);
    }

    /**
     * 事务边界：
     * 状态更新 + 看护者同步通知在同一事务中。
     *
     * 业务作用：平台管理员驳回商家入驻申请，强制关店并通知旗下看护者下线。
     * 业务规则：驳回后商家强制关店，旗下所有看护者自动下线（storeOpen=false）。
     */
    @Override
    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    @CacheEvict(cacheNames = {"service-item-page", "serviceItem"}, allEntries = true)
    public void reject(Long id) {
        log.info("reject() 被调用");
        Merchant merchant = getById(id);
        merchant.setStatus_wsh(StatusCode.MERCHANT_REJECTED.getValue());
        merchant.setStore_mode_wsh(MerchantStoreConstants.MODE_MANUAL_CLOSED);
        merchant.setStore_status_wsh(MerchantStoreConstants.STATUS_CLOSED);
        merchantMapper.updateById(merchant);
        keeperService.syncMerchantStoreStatus(merchant.getId_wsh(), false);
        reviewResultNotifier.notifyResult(merchant.getUser_id_wsh(), merchant.getId_wsh(),
                "商家入驻申请", false, null);
    }

    /**
     * 业务作用：管理员直接指定商家审核状态，复用既有 approve/reject 的联动逻辑， 避免为同一状态字段再建第二套状态机。
     * 业务规则：仅支持 0（待审核）/1（已通过）/2（已拒绝）。
     * 异常情况：status 为 null 或非法值时抛 BusinessException(400)。
     */
    @Override
    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public void updateStatus(Long id, Integer status) {
        log.info("updateStatus() 被调用: id={}, status={}", id, status);
        getById(id);
        if (status == null
                || (status != StatusCode.MERCHANT_PENDING.getValue()
                && status != StatusCode.MERCHANT_APPROVED.getValue()
                && status != StatusCode.MERCHANT_REJECTED.getValue())) {
            throw new BusinessException(400, "商家状态无效");
        }
        // 已通过复用 approve 的联动逻辑
        if (status == StatusCode.MERCHANT_APPROVED.getValue()) {
            approve(id);
            return;
        }
        if (status == StatusCode.MERCHANT_REJECTED.getValue()) {
            reject(id);
            return;
        }
        Merchant merchant = getById(id);
        merchant.setStatus_wsh(StatusCode.MERCHANT_PENDING.getValue());
        merchantMapper.updateById(merchant);
    }

    /**
     * 业务作用：管理员删除违规商家，复用 @TableLogic 逻辑删除，不物理删除记录。
     * 业务规则：不物理删除；营业中的商家先关店避免删除后仍接单。
     * 异常情况：商家不存在时 getById 抛 BusinessException。
     */
    @Override
    @Transactional
    @PreAuthorize("hasRole('ADMIN')")
    public void delete(Long id) {
        log.info("delete() 被调用: id={}", id);
        Merchant merchant = getById(id);
        // 营业中先强制关店再逻辑删除
        if (merchant.getStore_status_wsh() != null
                && merchant.getStore_status_wsh() == MerchantStoreConstants.STATUS_OPEN) {
            merchant.setStore_mode_wsh(MerchantStoreConstants.MODE_MANUAL_CLOSED);
            merchant.setStore_status_wsh(MerchantStoreConstants.STATUS_CLOSED);
            merchantMapper.updateById(merchant);
            keeperService.syncMerchantStoreStatus(merchant.getId_wsh(), false);
        }
        merchantMapper.deleteById(id);
    }

    /**
     * 事务边界：
     * 模式更新 + 店铺刷新在同一事务中。
     *
     * 业务作用：切换商家店铺的营业模式（自动/手动开门/手动关店）。
     * 业务规则：仅支持 MODE_AUTO、MODE_MANUAL_OPEN、MODE_MANUAL_CLOSED 三种；非法参数直接抛异常。
     * 异常情况：storeMode 为 null 或无效枚举值时抛 BusinessException。
     */
    @Override
    @Transactional
    @PreAuthorize("hasRole('ADMIN') or hasRole('MERCHANT')")
    @CacheEvict(cacheNames = {"service-item-page", "serviceItem"}, allEntries = true)
    public Merchant updateStoreMode(Long id, Integer storeMode) {
        log.info("updateStoreMode() 被调用");
        Merchant merchant = getById(id);
        if (storeMode == null) {
            throw new BusinessException(400, "营业模式不能为空");
        }
        if (storeMode != MerchantStoreConstants.MODE_AUTO
                && storeMode != MerchantStoreConstants.MODE_MANUAL_OPEN
                && storeMode != MerchantStoreConstants.MODE_MANUAL_CLOSED) {
            throw new BusinessException(400, "营业模式无效");
        }
        merchant.setStore_mode_wsh(storeMode);
        merchantMapper.updateById(merchant);
        if (merchant != null) refreshStoreStates(List.of(merchant));
        return merchant;
    }

    /**
     * 事务边界：
     * DB 更新 + 看护者同步在同一事务中。
     *
     * 业务作用：根据商家审核状态、营业模式、营业时间配置重新计算当前店铺营业状态。
     * 业务规则：状态变化时才更新 DB；变化时同步通知旗下所有看护者上线/下线。
     */
    @Override
    @Transactional
    public void refreshStoreState(Long merchantId) {
        Merchant merchant = merchantMapper.selectById(merchantId);
        if (merchant != null) refreshStoreStates(List.of(merchant));
    }

    /**
     * 业务作用：遍历所有已审核通过的商家，逐个计算当前时间点的营业状态。
     * 业务规则：仅处理已审核通过且未删除的商家；仅当状态变更时才更新 DB。
     * 注意事项：商家数量多时可能耗时较长，注意定时任务频率。
     */
    @Override
    @Transactional
    public void refreshAllStoreStates() {
        List<Merchant> merchants = merchantMapper.selectList(
                new LambdaQueryWrapper<Merchant>()
                        .eq(Merchant::getStatus_wsh, StatusCode.MERCHANT_APPROVED.getValue())
                        .eq(Merchant::getDeleted_wsh, 0));
        refreshStoreStates(merchants);
    }

    /**
     * 业务作用：校验指定用户是否为指定商家的所有者，用于权限判断。
     * 业务规则：一个商家只能有一个 owner；查询不到返回 false。
     */
    @Override
    public boolean isOwner(Long merchantId, Long userId) {
        Merchant merchant = merchantMapper.selectOne(
                new LambdaQueryWrapper<Merchant>()
                        .eq(Merchant::getId_wsh, merchantId)
                        .eq(Merchant::getUser_id_wsh, userId)
                        .last("LIMIT 1"));
        return merchant != null;
    }

    private void refreshStoreStates(List<Merchant> merchants) {
        Set<Long> openIds = openMerchantIds(merchants);
        for (Merchant merchant : merchants) {
            boolean open = openIds.contains(merchant.getId_wsh());
            int status = open ? MerchantStoreConstants.STATUS_OPEN : MerchantStoreConstants.STATUS_CLOSED;
            if (Objects.equals(status, merchant.getStore_status_wsh())) continue;
            merchant.setStore_status_wsh(status);
            merchantMapper.updateById(merchant);
            keeperService.syncMerchantStoreStatus(merchant.getId_wsh(), open);
        }
    }

    // 同一批门店共用一个时间点。手动开关店无需查询营业时间。
    private Set<Long> openMerchantIds(List<Merchant> merchants) {
        Set<Long> open = new HashSet<>();
        Set<Long> auto = new HashSet<>();
        for (Merchant merchant : merchants) {
            if (merchant.getId_wsh() == null || !Objects.equals(merchant.getStatus_wsh(), StatusCode.MERCHANT_APPROVED.getValue())) continue;
            Integer mode = merchant.getStore_mode_wsh();
            if (Objects.equals(mode, MerchantStoreConstants.MODE_MANUAL_OPEN)) {
                open.add(merchant.getId_wsh());
            } else if (!Objects.equals(mode, MerchantStoreConstants.MODE_MANUAL_CLOSED)) {
                auto.add(merchant.getId_wsh());
            }
        }
        if (auto.isEmpty()) return open;
        LocalDateTime now = LocalDateTime.now();
        List<BusinessHours> hours = businessHoursMapper.selectList(new LambdaQueryWrapper<BusinessHours>()
                .in(BusinessHours::getMerchant_id_wsh, auto)
                .eq(BusinessHours::getDay_of_week_wsh, now.getDayOfWeek().getValue())
                .eq(BusinessHours::getDeleted_wsh, 0));
        for (BusinessHours h : hours) {
            if ((h.getIs_closed_wsh() == null || h.getIs_closed_wsh() == 0)
                    && isWithinRange(now.toLocalTime(), h.getOpen_time_wsh(), h.getClose_time_wsh())) {
                open.add(h.getMerchant_id_wsh());
            }
        }
        return open;
    }

    /**
     * 判断当前时间是否落在指定的营业时段内。
     * <p>
     * <b>跨天处理：</b>如果 close 小于 open（如 22:00 - 02:00），视为跨天营业，
     * 当前时间在 open ~ 次日 close 之间或在 00:00 ~ close 之间均视为在时段内。
     * <p>
     * <b>边界规则：</b>open 等于 close 时视为全天营业（返回 true）。
     *
     * @param now   当前时间
     * @param open  开门时间
     * @param close 关门时间
     * @return true 表示当前时间在营业时段内
     */
    private boolean isWithinRange(LocalTime now, LocalTime open, LocalTime close) {
        if (open == null || close == null) {
            return false;
        }
        if (open.equals(close)) {
            return true;
        }
        if (open.isBefore(close)) {
            return !now.isBefore(open) && !now.isAfter(close);
        }
        // 跨天营业，凌晨时段也算在内
        return !now.isBefore(open) || !now.isAfter(close);
    }
}
