package com.pet.common;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * 【收藏对象类型常量与工具方法】
 *
 * 定义位置：pet-common/src/main/java/com/pet/common/FavoriteTargetType.java。
 * 实现形式：final class + public static final String（非 enum），提供 normalize / isSupported /
 * requireSupported / labelOf / codes / labels / detailPath 等静态工具方法。
 * DB 存储：favorite_wsh.target_type_wsh VARCHAR(20) NOT NULL COMMENT 'merchant/keeper/service'
 * （pet-admin/src/main/resources/db/schema.sql:379）；全项目数据库无 CHECK 约束，非法值可入库，
 * 合法性依赖本类的白名单校验（isSupported / requireSupported）。
 * 合法值全集：merchant / keeper / service（共 3 个，与前端 FavoriteTargetTypeMap 完全一致）。
 * 本类非状态机：不存在状态流转、触发角色、前置态/后继态，相关语义以业务代码为准。
 *
 * 业务作用：
 * 为收藏/书签功能支持的目标类型（商家、看护者、服务）提供唯一口径，
 * 统一大小写归一化、合法性校验、中文文案与详情页路径生成。
 */
public final class FavoriteTargetType {
    /**
     * 业务作用：阻止实例化，保证该类只以静态方法形式使用。
     * 业务规则：工具类不允许创建实例。
     * 注意事项：支持的类型固定为 merchant、keeper、service 三种。
     */
    private FavoriteTargetType() {}

    /**
     * 值：merchant。业务含义：收藏目标为商家，详情页路径 /merchants/{id}，展示文案"商家"。
     * 触发角色/前置态/后继态：以业务代码为准（收藏对象类型，非状态流转）。
     */
    public static final String MERCHANT = "merchant";
    /**
     * 值：keeper。业务含义：收藏目标为看护者（寄养员），详情页路径 /keepers/{id}，展示文案"寄养员"。
     * 触发角色/前置态/后继态：以业务代码为准（收藏对象类型，非状态流转）。
     */
    public static final String KEEPER = "keeper";
    /**
     * 值：service。业务含义：收藏目标为服务，详情页路径 /services/{id}，展示文案"服务"。
     * 触发角色/前置态/后继态：以业务代码为准（收藏对象类型，非状态流转）。
     */
    public static final String SERVICE = "service";

    /** 类型值到中文展示文案的映射；仅用于 labelOf / labels，不参与状态流转。 */
    private static final Map<String, String> LABELS = new LinkedHashMap<>();

    static {
        LABELS.put(MERCHANT, "\u5546\u5bb6");
        LABELS.put(KEEPER, "\u5bc4\u517b\u5458");
        LABELS.put(SERVICE, "\u670d\u52a1");
    }

    /**
     * Normalizes a target type string by trimming and lowercasing.
     *
     * @param targetType the raw target type
     * @return the normalized value, or null if input is null
     */
    public static String normalize(String targetType) {
        return targetType == null ? null : targetType.trim().toLowerCase();
    }

    /**
     * Checks whether the given target type is a supported favorite type.
     *
     * @param targetType the target type to check
     * @return true if the type is supported
     */
    public static boolean isSupported(String targetType) {
        return LABELS.containsKey(normalize(targetType));
    }

    /**
     * Validates and normalizes a target type, throwing BusinessException
     * if the type is not supported.
     *
     * @param targetType the target type to validate
     * @return the normalized target type
     */
    public static String requireSupported(String targetType) {
        String normalized = normalize(targetType);
        if (!LABELS.containsKey(normalized)) {
            throw new BusinessException(400, "Unsupported favorite target type: " + targetType);
        }
        return normalized;
    }

    /**
     * Returns the human-readable label for the given target type.
     *
     * @param targetType the target type
     * @return the Chinese label, or "未知" if unknown
     */
    public static String labelOf(String targetType) {
        String normalized = normalize(targetType);
        return LABELS.getOrDefault(normalized, "\u672a\u77e5");
    }

    /**
     * Returns an immutable list of all supported target type codes.
     *
     * @return list of type codes
     */
    public static List<String> codes() {
        return List.copyOf(LABELS.keySet());
    }

    /**
     * Returns an immutable map of all supported target types to their labels.
     *
     * @return map of type code to display label
     */
    public static Map<String, String> labels() {
        return Map.copyOf(LABELS);
    }

    /**
     * Returns the front-end detail page path for the given target type and ID.
     *
     * @param targetType the target type
     * @param targetId   the target entity ID
     * @return the detail path, or null if the target type is unknown
     */
    public static String detailPath(String targetType, Long targetId) {
        String normalized = normalize(targetType);
        if (Objects.equals(normalized, MERCHANT)) {
            return "/merchants/" + targetId;
        }
        if (Objects.equals(normalized, KEEPER)) {
            return "/keepers/" + targetId;
        }
        if (Objects.equals(normalized, SERVICE)) {
            return "/services/" + targetId;
        }
        return null;
    }
}
