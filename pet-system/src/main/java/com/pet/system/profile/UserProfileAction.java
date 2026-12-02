package com.pet.system.profile;

/**
 * 【用户资料前置条件动作枚举】
 *
 * 定义位置：pet-system/src/main/java/com/pet/system/profile/UserProfileAction.java。
 * 实现形式：enum（全项目仅 2 个 enum，另一个为 StatusCode），不落库，无 DB 存储类型与 CHECK 概念。
 * 合法值全集：ADD_PET / CREATE_ORDER / APPLY_MERCHANT / APPLY_KEEPER（共 4 个）。
 *
 * 业务作用：
 * 定义需要特定用户资料（实名认证/手机绑定）前置条件的业务动作。
 * 由 UserProfileRequirementService 在校验时使用，确保用户在
 * 执行敏感操作前已完成必要的资料完善。
 *
 * 枚举项说明：
 * - ADD_PET("上传宠物")：需要实名认证，不需要手机绑定
 * - CREATE_ORDER("下单")：需要实名认证和手机绑定
 * - APPLY_MERCHANT("成为商家")：需要实名认证和手机绑定
 * - APPLY_KEEPER("成为keeper")：需要实名认证和手机绑定
 *
 * 调用链：
 * Controller/Service 执行业务前
 *   ↓
 * UserProfileRequirementService.ensureAllowed(userId, action)
 *   ↓
 * 校验不通过 → BusinessException(403, "xxx前需要先完成实名认证")
 *
 * 扩展方式：
 * 新增需要前置条件的业务动作时，在此枚举添加新常量并设置
 * requireRealName 和 requireBoundPhone 标志即可。
 */
public enum UserProfileAction {
    /**
     * 值：ADD_PET("上传宠物", true, false)。业务含义：上传宠物动作，需实名认证、不需绑定手机。
     * 触发角色/前置态/后继态：以业务代码为准（前置条件动作枚举，非状态流转）。
     */
    ADD_PET("上传宠物", true, false),
    /**
     * 值：CREATE_ORDER("下单", true, true)。业务含义：下单动作，需实名认证且需绑定手机。
     * 触发角色/前置态/后继态：以业务代码为准（前置条件动作枚举，非状态流转）。
     */
    CREATE_ORDER("下单", true, true),
    /**
     * 值：APPLY_MERCHANT("成为商家", true, true)。业务含义：成为商家动作，需实名认证且需绑定手机。
     * 触发角色/前置态/后继态：以业务代码为准（前置条件动作枚举，非状态流转）。
     */
    APPLY_MERCHANT("成为商家", true, true),
    /**
     * 值：APPLY_KEEPER("成为keeper", true, true)。业务含义：成为看护者动作，需实名认证且需绑定手机。
     * 触发角色/前置态/后继态：以业务代码为准（前置条件动作枚举，非状态流转）。
     */
    APPLY_KEEPER("成为keeper", true, true);

    private final String label;
    private final boolean requireRealName;
    private final boolean requireBoundPhone;

    /**
     * 业务作用：为每个枚举常量绑定展示名与两项前置条件标志。
     * 数据处理：三个参数直接写入不可变字段。
     * 业务规则：新增动作时必须显式声明是否需要实名与绑定手机。
     * 注意事项：常量顺序变更会影响枚举序号，历史数据若按序号存储需谨慎。
     */
    UserProfileAction(String label, boolean requireRealName, boolean requireBoundPhone) {
        this.label = label;
        this.requireRealName = requireRealName;
        this.requireBoundPhone = requireBoundPhone;
    }

    /**
     * 业务作用：返回该动作面向用户的中文名称。
     * 注意事项：文案直接暴露给用户，修改需同步前端提示。
     */
    public String getLabel() {
        return label;
    }

    /**
     * 业务作用：标识执行该动作前是否要求已完成实名认证。
     * 业务规则：四个动作均为 true（全部要求实名）。旧注释"仅 ADD_PET 为 false"与源码矛盾，
     * 已按实际取值更正：ADD_PET 的 requireRealName 同为 true，仅 requireBoundPhone 为 false。
     */
    public boolean isRequireRealName() {
        return requireRealName;
    }

    /**
     * 业务作用：标识执行该动作前是否要求已绑定手机号。
     * 业务规则：仅 ADD_PET 为 false，其余三个动作为 true。
     */
    public boolean isRequireBoundPhone() {
        return requireBoundPhone;
    }
}
