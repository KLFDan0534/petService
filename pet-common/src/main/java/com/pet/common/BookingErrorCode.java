package com.pet.common;

/**
 * 【预约业务稳定错误标识】
 * <p>
 * 定义位置：pet-common/src/main/java/com/pet/common/BookingErrorCode.java。
 * 实现形式：final class + public static final String（非 enum、非状态值）。
 * DB 存储：不适用——本类为机器可读错误码，不写入任何状态列，也不参与状态流转；
 * 全项目数据库无 CHECK 约束，但错误码本身不经 DB 持久化。
 * 合法值全集：本类声明的全部常量（FUTURE_BOOKING_DISABLED、FULFILLMENT_OUTSIDE_BUSINESS_HOURS、
 * CAPACITY_EXCEEDED、KEEPER_NOT_BOOKABLE、MERCHANT_NOT_APPROVED、SERVICE_NOT_FOUND、SERVICE_OFF_SHELF、
 * SERVICE_MERCHANT_MISMATCH、UNSUPPORTED_SERVICE_UNIT、UNIT_MISMATCH、QUANTITY_INVALID、DURATION_INVALID、
 * SLOT_UNAVAILABLE、PRICE_INVALID、CATEGORY_NOT_FOUND、CATEGORY_DISABLED、INVALID_STATUS、INVALID_PRODUCT_ID、
 * MERCHANT_REST_DAY、KEEPER_MERCHANT_MISMATCH、KEEPER_NOT_QUALIFIED、KEEPER_ON_LEAVE、PRICE_CHANGED、
 * ORDER_NOT_COMPLETED、RATING_TARGET_MISMATCH、RATING_ALREADY_EXISTS、INVALID_SORT_PARAM、
 * AVAILABILITY_RANGE_INVALID、INVALID_AVAILABILITY_PARAM、MEDIA_LIMIT_EXCEEDED、MEDIA_DUPLICATE_FILE、
 * MEDIA_INVALID_ORDER、MEDIA_INVALID_COVER、MEDIA_FILE_NOT_FOUND、MEDIA_FILE_PURPOSE_MISMATCH、
 * MEDIA_FILE_MERCHANT_MISMATCH、IMAGE_FORMAT_UNSUPPORTED、IMAGE_DECODE_FAILED、IMAGE_TOO_LARGE、
 * IMAGE_DIMENSIONS_EXCEEDED、IMAGE_CONTENT_SUSPICIOUS、PRODUCT_IMAGE_RECORD_FAILED），
 * 发布后不可变更；各常量的触发角色/前置态/后继态以业务代码为准。
 * <p>
 * 业务作用：
 * 为预约流程（创建、支付确认、看护员容量等）提供稳定的机器可读错误标识，
 * 前端按此标识映射为用户可理解的提示，不依赖易变的中文消息内容。
 * <p>
 * 约定：
 * - 标识字符串一经发布不得随意变更，新增时需在此枚举登记。
 * - 与 HTTP 状态码配合使用：code 决定 HTTP 状态，errorCode 决定前端提示映射。
 */
public final class BookingErrorCode {

    /**
     * 业务作用：阻止实例化，保证该类只作为常量容器使用。
     * 业务规则：常量类不允许创建实例。
     * 注意事项：新增标识需在此登记，且发布后不可变更。
     */
    private BookingErrorCode() {
    }

    /**
     * 值：FUTURE_BOOKING_DISABLED。业务含义：商家未开放未来预约（future_booking_enabled_wsh != 1）。
     * 触发角色/前置态/后继态：以业务代码为准（错误码非状态，不参与状态流转）。
     */
    public static final String FUTURE_BOOKING_DISABLED = "FUTURE_BOOKING_DISABLED";

    /**
     * 值：FULFILLMENT_OUTSIDE_BUSINESS_HOURS。业务含义：送达/接回时间不在目标日期营业时段内。
     * 触发角色/前置态/后继态：以业务代码为准（错误码非状态，不参与状态流转）。
     */
    public static final String FULFILLMENT_OUTSIDE_BUSINESS_HOURS = "FULFILLMENT_OUTSIDE_BUSINESS_HOURS";

    /**
     * 值：CAPACITY_EXCEEDED。业务含义：看护者容量不足或与既有排班冲突。
     * 触发角色/前置态/后继态：以业务代码为准（错误码非状态，不参与状态流转）。
     */
    public static final String CAPACITY_EXCEEDED = "CAPACITY_EXCEEDED";

    /**
     * 值：KEEPER_NOT_BOOKABLE。业务含义：看护者当前不可服务（离职、终止、未审核等），
     * 对应 StatusCode.KEEPER_BOOKABLE_STATUSES 白名单之外的值。
     * 触发角色/前置态/后继态：以业务代码为准（错误码非状态，不参与状态流转）。
     */
    public static final String KEEPER_NOT_BOOKABLE = "KEEPER_NOT_BOOKABLE";

    /**
     * 值：MERCHANT_NOT_APPROVED。业务含义：商家未通过审核。
     * 触发角色/前置态/后继态：以业务代码为准（错误码非状态，不参与状态流转）。
     */
    public static final String MERCHANT_NOT_APPROVED = "MERCHANT_NOT_APPROVED";

    /**
     * 值：SERVICE_NOT_FOUND。业务含义：服务不存在。
     * 触发角色/前置态/后继态：以业务代码为准（错误码非状态，不参与状态流转）。
     */
    public static final String SERVICE_NOT_FOUND = "SERVICE_NOT_FOUND";

    /**
     * 值：SERVICE_OFF_SHELF。业务含义：服务已下架（StatusCode.SERVICE_DISABLED=0 时不可下单）。
     * 触发角色/前置态/后继态：以业务代码为准（错误码非状态，不参与状态流转）。
     */
    public static final String SERVICE_OFF_SHELF = "SERVICE_OFF_SHELF";

    /**
     * 值：SERVICE_MERCHANT_MISMATCH。业务含义：客户端提交的商家与服务归属不一致。
     * 触发角色/前置态/后继态：以业务代码为准（错误码非状态，不参与状态流转）。
     */
    public static final String SERVICE_MERCHANT_MISMATCH = "SERVICE_MERCHANT_MISMATCH";

    /**
     * 值：UNSUPPORTED_SERVICE_UNIT。业务含义：服务计价单位为空/未知/不支持
     * （既不是 BookingUnit 注册表 night/session/hour 的任一规范化形式）。
     * 触发角色/前置态/后继态：以业务代码为准（错误码非状态，不参与状态流转）。
     */
    public static final String UNSUPPORTED_SERVICE_UNIT = "UNSUPPORTED_SERVICE_UNIT";

    /**
     * 值：UNIT_MISMATCH。业务含义：请求提交的计费单位与客户端单位不一致/与订单语义冲突。
     * 触发角色/前置态/后继态：以业务代码为准（错误码非状态，不参与状态流转）。
     */
    public static final String UNIT_MISMATCH = "UNIT_MISMATCH";

    /**
     * 值：QUANTITY_INVALID。业务含义：请求提交的计费数量不合法（session 必须为 1、hour 必须大于 0 且不超过上限等）。
     * 触发角色/前置态/后继态：以业务代码为准（错误码非状态，不参与状态流转）。
     */
    public static final String QUANTITY_INVALID = "QUANTITY_INVALID";

    /**
     * 值：DURATION_INVALID。业务含义：服务时长不合法（非 15..1440 分钟、按小时非整小时等）。
     * 触发角色/前置态/后继态：以业务代码为准（错误码非状态，不参与状态流转）。
     */
    public static final String DURATION_INVALID = "DURATION_INVALID";

    /**
     * 值：SLOT_UNAVAILABLE。业务含义：选择的槽位不可用（已被占用/不在营业时段/时长覆盖不完整）。
     * 触发角色/前置态/后继态：以业务代码为准（错误码非状态，不参与状态流转）。
     */
    public static final String SLOT_UNAVAILABLE = "SLOT_UNAVAILABLE";

    /**
     * 值：PRICE_INVALID。业务含义：服务价格不合法（负数、超上限或超过两位小数精度）。
     * 触发角色/前置态/后继态：以业务代码为准（错误码非状态，不参与状态流转）。
     */
    public static final String PRICE_INVALID = "PRICE_INVALID";

    /**
     * 值：CATEGORY_NOT_FOUND。业务含义：服务分类不存在。
     * 触发角色/前置态/后继态：以业务代码为准（错误码非状态，不参与状态流转）。
     */
    public static final String CATEGORY_NOT_FOUND = "CATEGORY_NOT_FOUND";

    /**
     * 值：CATEGORY_DISABLED。业务含义：服务分类已禁用。
     * 触发角色/前置态/后继态：以业务代码为准（错误码非状态，不参与状态流转）。
     */
    public static final String CATEGORY_DISABLED = "CATEGORY_DISABLED";

    /**
     * 值：INVALID_STATUS。业务含义：服务状态不合法（仅允许启用/禁用，对应 StatusCode 0/1）。
     * 触发角色/前置态/后继态：以业务代码为准（错误码非状态，不参与状态流转）。
     */
    public static final String INVALID_STATUS = "INVALID_STATUS";

    /**
     * 值：INVALID_PRODUCT_ID。业务含义：服务/商家/分类路径参数不是正数。
     * 触发角色/前置态/后继态：以业务代码为准（错误码非状态，不参与状态流转）。
     */
    public static final String INVALID_PRODUCT_ID = "INVALID_PRODUCT_ID";

    /**
     * 值：MERCHANT_REST_DAY。业务含义：目标日期为商家休息日。
     * 触发角色/前置态/后继态：以业务代码为准（错误码非状态，不参与状态流转）。
     */
    public static final String MERCHANT_REST_DAY = "MERCHANT_REST_DAY";

    /**
     * 值：KEEPER_MERCHANT_MISMATCH。业务含义：看护员不属于服务所属商家。
     * 触发角色/前置态/后继态：以业务代码为准（错误码非状态，不参与状态流转）。
     */
    public static final String KEEPER_MERCHANT_MISMATCH = "KEEPER_MERCHANT_MISMATCH";

    /**
     * 值：KEEPER_NOT_QUALIFIED。业务含义：看护员资质未通过。
     * 触发角色/前置态/后继态：以业务代码为准（错误码非状态，不参与状态流转）。
     */
    public static final String KEEPER_NOT_QUALIFIED = "KEEPER_NOT_QUALIFIED";

    /**
     * 值：KEEPER_ON_LEAVE。业务含义：看护员请假。
     * 触发角色/前置态/后继态：以业务代码为准（错误码非状态，不参与状态流转）。
     */
    public static final String KEEPER_ON_LEAVE = "KEEPER_ON_LEAVE";

    /**
     * 值：PRICE_CHANGED。业务含义：服务价格或版本已变化，需要前端刷新确认。
     * 触发角色/前置态/后继态：以业务代码为准（错误码非状态，不参与状态流转）。
     */
    public static final String PRICE_CHANGED = "PRICE_CHANGED";

    /**
     * 值：ORDER_NOT_COMPLETED。业务含义：订单未完成，不能评价。
     * 触发角色/前置态/后继态：以业务代码为准（错误码非状态，不参与状态流转）。
     */
    public static final String ORDER_NOT_COMPLETED = "ORDER_NOT_COMPLETED";

    /**
     * 值：RATING_TARGET_MISMATCH。业务含义：评价目标与订单归属不一致。
     * 触发角色/前置态/后继态：以业务代码为准（错误码非状态，不参与状态流转）。
     */
    public static final String RATING_TARGET_MISMATCH = "RATING_TARGET_MISMATCH";

    /**
     * 值：RATING_ALREADY_EXISTS。业务含义：同一订单同一维度评价已存在。
     * 触发角色/前置态/后继态：以业务代码为准（错误码非状态，不参与状态流转）。
     */
    public static final String RATING_ALREADY_EXISTS = "RATING_ALREADY_EXISTS";

    /**
     * 值：INVALID_SORT_PARAM。业务含义：服务列表排序参数非法。
     * 触发角色/前置态/后继态：以业务代码为准（错误码非状态，不参与状态流转）。
     */
    public static final String INVALID_SORT_PARAM = "INVALID_SORT_PARAM";

    /**
     * 值：AVAILABILITY_RANGE_INVALID。业务含义：可用性查询日期范围非法。
     * 触发角色/前置态/后继态：以业务代码为准（错误码非状态，不参与状态流转）。
     */
    public static final String AVAILABILITY_RANGE_INVALID = "AVAILABILITY_RANGE_INVALID";

    /**
     * 值：INVALID_AVAILABILITY_PARAM。业务含义：可预约查询参数非法（keeper 不属于服务商家等）。
     * 触发角色/前置态/后继态：以业务代码为准（错误码非状态，不参与状态流转）。
     */
    public static final String INVALID_AVAILABILITY_PARAM = "INVALID_AVAILABILITY_PARAM";

    /**
     * 值：MEDIA_LIMIT_EXCEEDED。业务含义：产品图册超过最大数量。
     * 触发角色/前置态/后继态：以业务代码为准（错误码非状态，不参与状态流转）。
     */
    public static final String MEDIA_LIMIT_EXCEEDED = "MEDIA_LIMIT_EXCEEDED";

    /**
     * 值：MEDIA_DUPLICATE_FILE。业务含义：同一产品重复引用同一文件。
     * 触发角色/前置态/后继态：以业务代码为准（错误码非状态，不参与状态流转）。
     */
    public static final String MEDIA_DUPLICATE_FILE = "MEDIA_DUPLICATE_FILE";

    /**
     * 值：MEDIA_INVALID_ORDER。业务含义：产品图片排序非法（缺失/重复/非连续）。
     * 触发角色/前置态/后继态：以业务代码为准（错误码非状态，不参与状态流转）。
     */
    public static final String MEDIA_INVALID_ORDER = "MEDIA_INVALID_ORDER";

    /**
     * 值：MEDIA_INVALID_COVER。业务含义：产品封面非法（非空图册必须恰好一张封面）。
     * 触发角色/前置态/后继态：以业务代码为准（错误码非状态，不参与状态流转）。
     */
    public static final String MEDIA_INVALID_COVER = "MEDIA_INVALID_COVER";

    /**
     * 值：MEDIA_FILE_NOT_FOUND。业务含义：引用的文件记录不存在。
     * 触发角色/前置态/后继态：以业务代码为准（错误码非状态，不参与状态流转）。
     */
    public static final String MEDIA_FILE_NOT_FOUND = "MEDIA_FILE_NOT_FOUND";

    /**
     * 值：MEDIA_FILE_PURPOSE_MISMATCH。业务含义：文件不是产品用途（非 product-purpose 上传）。
     * 触发角色/前置态/后继态：以业务代码为准（错误码非状态，不参与状态流转）。
     */
    public static final String MEDIA_FILE_PURPOSE_MISMATCH = "MEDIA_FILE_PURPOSE_MISMATCH";

    /**
     * 值：MEDIA_FILE_MERCHANT_MISMATCH。业务含义：文件归属商家与产品商家不一致。
     * 触发角色/前置态/后继态：以业务代码为准（错误码非状态，不参与状态流转）。
     */
    public static final String MEDIA_FILE_MERCHANT_MISMATCH = "MEDIA_FILE_MERCHANT_MISMATCH";

    /**
     * 值：IMAGE_FORMAT_UNSUPPORTED。业务含义：上传内容不是受支持的光栅图片格式（含 SVG/HTML 伪装）。
     * 触发角色/前置态/后继态：以业务代码为准（错误码非状态，不参与状态流转）。
     */
    public static final String IMAGE_FORMAT_UNSUPPORTED = "IMAGE_FORMAT_UNSUPPORTED";

    /**
     * 值：IMAGE_DECODE_FAILED。业务含义：图片解码失败（截断/损坏）。
     * 触发角色/前置态/后继态：以业务代码为准（错误码非状态，不参与状态流转）。
     */
    public static final String IMAGE_DECODE_FAILED = "IMAGE_DECODE_FAILED";

    /**
     * 值：IMAGE_TOO_LARGE。业务含义：图片超过字节大小上限。
     * 触发角色/前置态/后继态：以业务代码为准（错误码非状态，不参与状态流转）。
     */
    public static final String IMAGE_TOO_LARGE = "IMAGE_TOO_LARGE";

    /**
     * 值：IMAGE_DIMENSIONS_EXCEEDED。业务含义：图片解码尺寸超过上限。
     * 触发角色/前置态/后继态：以业务代码为准（错误码非状态，不参与状态流转）。
     */
    public static final String IMAGE_DIMENSIONS_EXCEEDED = "IMAGE_DIMENSIONS_EXCEEDED";

    /**
     * 值：IMAGE_CONTENT_SUSPICIOUS。业务含义：图片内容可疑（HTML/脚本/多语种文件等）。
     * 触发角色/前置态/后继态：以业务代码为准（错误码非状态，不参与状态流转）。
     */
    public static final String IMAGE_CONTENT_SUSPICIOUS = "IMAGE_CONTENT_SUSPICIOUS";

    /**
     * 值：PRODUCT_IMAGE_RECORD_FAILED。业务含义：上传时文件记录落库失败，已补偿删除对象。
     * 触发角色/前置态/后继态：以业务代码为准（错误码非状态，不参与状态流转）。
     */
    public static final String PRODUCT_IMAGE_RECORD_FAILED = "PRODUCT_IMAGE_RECORD_FAILED";
}