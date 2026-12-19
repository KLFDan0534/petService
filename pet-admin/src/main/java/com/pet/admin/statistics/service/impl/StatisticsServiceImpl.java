package com.pet.admin.statistics.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.pet.order.mapper.OrderMapper;
import com.pet.pet.entity.Pet;
import com.pet.pet.mapper.PetMapper;
import com.pet.boarding.mapper.KeeperMapper;
import com.pet.boarding.mapper.MerchantMapper;
import com.pet.system.mapper.UserMapper;
import com.pet.admin.statistics.service.StatisticsService;
import org.springframework.stereotype.Service;

import com.pet.admin.statistics.vo.AdminDashboardVO;
import com.pet.admin.statistics.vo.MerchantDashboardVO;
import com.pet.admin.statistics.vo.UserDashboardVO;
import java.math.BigDecimal;
import java.util.Map;

@Service
public class StatisticsServiceImpl implements StatisticsService {

    private final OrderMapper orderMapper;
    /**
     * 四个计数 Mapper：看板的「总用户/总宠物/总商家/总看护者」只需要 COUNT，
     * 原先用 Service.listAll().size() 会把整表加载进内存，这里改为直接 COUNT。
     */
    private final UserMapper userMapper;
    private final PetMapper petMapper;
    private final MerchantMapper merchantMapper;
    private final KeeperMapper keeperMapper;

    public StatisticsServiceImpl(OrderMapper orderMapper, UserMapper userMapper,
                                  PetMapper petMapper,
                                  MerchantMapper merchantMapper,
                                  KeeperMapper keeperMapper) {
        this.orderMapper = orderMapper;
        this.userMapper = userMapper;
        this.petMapper = petMapper;
        this.merchantMapper = merchantMapper;
        this.keeperMapper = keeperMapper;
    }

    @Override
    public AdminDashboardVO getAdminDashboard() {
        AdminDashboardVO stats = new AdminDashboardVO();
        // 计数走 COUNT(*)，不再把整表加载进内存
        stats.setTotal_users_wsh(countAll(userMapper));
        stats.setTotal_pets_wsh(countAll(petMapper));
        stats.setTotal_merchants_wsh(countAll(merchantMapper));
        stats.setTotal_keepers_wsh(countAll(keeperMapper));

        // 订单四项指标由一条聚合 SQL 返回
        Map<String, Object> orderStats = orderMapper.selectPlatformStats();
        stats.setTotal_orders_wsh((int) longValue(orderStats, "total_orders_wsh"));
        stats.setTotal_revenue_wsh(bigDecimalValue(orderStats, "total_revenue_wsh"));
        stats.setPending_orders_wsh(longValue(orderStats, "pending_orders_wsh"));
        stats.setCompleted_orders_wsh(longValue(orderStats, "completed_orders_wsh"));

        return stats;
    }

    /**
     * Computes the user dashboard showing pet count, active/completed
     * orders, and total spending across all orders.
     *
     * @param userId the user ID
     * @return the user dashboard VO
     */
    /**
     * 用户个人数据看板实现
     *
     * 注意事项：仅限本人数据查询，Service层不跨用户。
     */
    @Override
    public UserDashboardVO getUserDashboard(Long userId) {
        UserDashboardVO stats = new UserDashboardVO();
        // 宠物数量：COUNT 该主人名下宠物，不再加载宠物列表
        Long petCount = petMapper.selectCount(new LambdaQueryWrapper<Pet>()
                .eq(Pet::getOwner_id_wsh, userId));
        stats.setPets_wsh(petCount == null ? 0 : petCount.intValue());

        // 订单四项指标由一条聚合 SQL 返回，只扫该用户的行
        Map<String, Object> orderStats = orderMapper.selectOwnerStats(userId);
        stats.setActive_orders_wsh(longValue(orderStats, "active_orders_wsh"));
        stats.setCompleted_orders_wsh(longValue(orderStats, "completed_orders_wsh"));
        stats.setTotal_spent_wsh(bigDecimalValue(orderStats, "total_spent_wsh"));

        return stats;
    }

    /**
     * Computes the merchant dashboard showing total orders, revenue,
     * pending/active/completed breakdown, and distinct pets served.
     *
     * @param merchantId the merchant ID
     * @return the merchant dashboard VO
     */
    /**
     * 商家数据看板实现
     *
     * 注意事项：merchantId需与登录用户关联，Controller层做权限控制。
     */
    @Override
    public MerchantDashboardVO getMerchantDashboard(Long merchantId) {
        MerchantDashboardVO stats = new MerchantDashboardVO();
        // 六项指标一条聚合 SQL，只扫该商家的行；在店宠物数在 SQL 内 DISTINCT 去重
        Map<String, Object> orderStats = orderMapper.selectMerchantStats(merchantId);
        stats.setTotal_orders_wsh((int) longValue(orderStats, "total_orders_wsh"));
        stats.setTotal_revenue_wsh(bigDecimalValue(orderStats, "total_revenue_wsh"));
        stats.setPending_orders_wsh(longValue(orderStats, "pending_orders_wsh"));
        stats.setActive_orders_wsh(longValue(orderStats, "active_orders_wsh"));
        stats.setCompleted_orders_wsh(longValue(orderStats, "completed_orders_wsh"));
        stats.setPets_wsh((int) longValue(orderStats, "serving_pets_wsh"));

        return stats;
    }

    /**
     * 业务作用：统计整表行数（自动带 @TableLogic 的 deleted_wsh = 0 条件）。
     * 业务规则：null 按 0 处理。
     * 注意事项：只走 COUNT，不加载实体；替代 Service.listAll().size() 的全表加载。
     */
    private static int countAll(BaseMapper<?> mapper) {
        Long total = mapper.selectCount(null);
        return total == null ? 0 : total.intValue();
    }

    /**
     * 业务作用：从聚合查询返回的单行 Map 中读取 long 值。
     * 业务规则：null / 非数字统一按 0 处理。
     * 注意事项：MySQL 的 COUNT 返回 Long、SUM 可能返回 BigDecimal，这里统一收敛。
     */
    private static long longValue(Map<String, Object> row, String key) {
        Object value = rowValue(row, key);
        if (value == null) {
            return 0L;
        }
        if (value instanceof Number number) {
            return number.longValue();
        }
        try {
            return Long.parseLong(value.toString());
        } catch (NumberFormatException e) {
            return 0L;
        }
    }

    /**
     * 业务作用：从聚合查询返回的单行 Map 中读取金额。
     * 业务规则：null / 无法解析时按 0 处理。
     * 注意事项：SUM(DECIMAL) 返回 BigDecimal，原样返回可避免二次精度损失。
     */
    private static BigDecimal bigDecimalValue(Map<String, Object> row, String key) {
        Object value = rowValue(row, key);
        if (value == null) {
            return BigDecimal.ZERO;
        }
        if (value instanceof BigDecimal decimal) {
            return decimal;
        }
        if (value instanceof Number number) {
            return BigDecimal.valueOf(number.doubleValue());
        }
        try {
            return new BigDecimal(value.toString());
        } catch (NumberFormatException e) {
            return BigDecimal.ZERO;
        }
    }

    /**
     * 业务作用：大小写不敏感地读取 Map 中的键。
     * 业务规则：先精确匹配，再忽略大小写匹配。
     * 注意事项：部分 JDBC 驱动会把列别名转成大写，需要这层兜底。
     */
    private static Object rowValue(Map<String, Object> row, String key) {
        if (row == null || key == null) {
            return null;
        }
        if (row.containsKey(key)) {
            return row.get(key);
        }
        for (Map.Entry<String, Object> entry : row.entrySet()) {
            if (entry.getKey() != null && entry.getKey().equalsIgnoreCase(key)) {
                return entry.getValue();
            }
        }
        return null;
    }
}
