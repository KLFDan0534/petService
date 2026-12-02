package com.pet.boarding.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Getter;
import lombok.Setter;
import java.math.BigDecimal;
import java.time.LocalDateTime;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 服务项目（ServiceItem）实体，映射 pet_service_wsh 表。
 * <p>
 * 服务项目是商家提供的具体宠物服务，例如"标准洗浴 80元/次"、"过夜寄养 100元/夜"。
 * 每个服务项目归属于一个商家，并关联到一个服务分类（ServiceCategory）。
 * 分类的编码（code）会自动同步到服务项目的 type 字段，便于前端进行归类展示。
 * 服务项目可以独立启用/禁用，禁用后客户不可见。
 * <p>
 * 注意：本类负责持久化映射，不代表所有字段可由前端直接修改；除显式说明外，
 * 字段由服务端经本映射写入，客户端可传性以请求 DTO 与 Service 覆盖逻辑为准。
 * unit_wsh / booking_mode_wsh / duration_minutes_wsh 的 DB DEFAULT 已由迁移移除，必须由应用显式赋值。
 *
 * @author: wsh
 */
@Getter
@Setter
@TableName("pet_service_wsh")
@Schema(description = "服务项目实体")
public class ServiceItem {
    /**
     * 主键：服务项目唯一标识。
     * 约束：AUTO（DB bigint AUTO_INCREMENT + @TableId(IdType.AUTO)）；由数据库分配，
     * 客户端不可传入，历史记录不可变。
     */
    @TableId(value = "id_wsh", type = IdType.AUTO)
    @Schema(description = "ID")
    private Long id_wsh;

    /**
     * 商家ID：服务项目归属的商家，用于归属校验与列表筛选。
     * 约束：HARD（DB bigint NOT NULL，无默认值）；由服务端从登录态/所属商家写入，客户端不可传入；
     * NULL 触发 1048/1364。
     */
    @TableField(value = "merchant_id_wsh")
    @Schema(description = "商家ID")
    private Long merchant_id_wsh;

    /**
     * 服务分类ID：关联 service_category_wsh.id_wsh，用于归类展示。
     * 约束：SOFT（DB bigint 可空、无 CHECK）；客户端可提交，数据库可存任意值，
     * 关联有效性依赖 Service 判断。
     */
    @TableField(value = "category_id_wsh")
    @Schema(description = "服务分类ID")
    private Long category_id_wsh;

    /**
     * 服务项目名：对外展示的服务名称。
     * 约束：HARD（DB varchar(100) NOT NULL，无默认值）；由客户端业务请求提交并经 Service 写入，
     * NULL 触发 1048/1364，超长 1406。
     */
    @TableField(value = "name_wsh")
    @Schema(description = "名称")
    private String name_wsh;

    /**
     * 服务类型：兼容旧字段，新数据从 service_category_wsh.code_wsh 派生。
     * 约束：SOFT（DB varchar(50) 可空、无 CHECK）；由服务端按分类编码同步写入，
     * 客户端传入值是否被覆盖以 ServiceItemServiceImpl 为准；具体取值以业务代码为准，待确认。
     */
    @TableField(value = "type_wsh")
    @Schema(description = "类型")
    private String type_wsh;

    /**
     * 服务描述：项目详情长文本，自由输入。
     * 约束：FREE（DB text，无 CHECK）；客户端提交后原样入库，超长受 text 类型上限限制。
     */
    @TableField(value = "description_wsh")
    @Schema(description = "描述")
    private String description_wsh;

    /**
     * 服务价格：单个计费单位的标价，是下单时 unit_price_wsh 快照的来源。
     * 约束：HARD（DB decimal(10,2) NOT NULL，无默认值）；由商家配置写入，客户端不应绕过校验直接指定；
     * NULL 触发 1048/1364。
     */
    @TableField(value = "price_wsh")
    @Schema(description = "价格")
    private BigDecimal price_wsh;

    /**
     * 计费单位：决定下单时如何计算数量与时长。
     * 约束：LOGICAL（DB varchar(20) 无默认值、无 CHECK；Service 显式校验）。
     * 合法值：night/session/hour（来源：BookingUnit）；
     * 非法值处理：Service 拒绝并抛 BusinessException(400)；数据库可存任意字符串，
     * 直连改库写非法值会使下单校验失败。
     */
    @TableField(value = "unit_wsh")
    @Schema(description = "单位")
    private String unit_wsh;

    /**
     * 单次服务时长：session/hour 为单次分钟数，night 固定 1440。
     * 约束：LOGICAL（DB int 无默认值、无 CHECK；Service 显式校验）。
     * 合法值：15..1440，night 固定 1440，hour 为 30 分钟步长（来源：BookingUnit）；
     * 非法值处理：Service 抛 BusinessException(400)；数据库可存任意整数，
     * 直连改库写非法值会导致槽位/计价计算异常。由商家配置写入。
     */
    @TableField(value = "duration_minutes_wsh")
    @Schema(description = "单次服务时长（分钟）；night=1440，session/hour 自定义")
    private Integer duration_minutes_wsh;

    /**
     * 预约模式：由计费单位派生，决定按连续区间还是按时长槽位预约。
     * 约束：LOGICAL（DB varchar(20) 无默认值、无 CHECK；Service 显式校验）。
     * 合法值：interval（night）/ slot（session、hour）（来源：BookingUnit.bookingMode()）；
     * 非法值处理：Service 抛 BusinessException(400)；数据库可存任意字符串，业务判断依赖 Service。
     */
    @TableField(value = "booking_mode_wsh")
    @Schema(description = "预约模式：interval（按夜连续区间）/ slot（按时长槽位）")
    private String booking_mode_wsh;

    /**
     * 图片URL列表：逗号分隔的展示图片地址，旧式图册字段。
     * 约束：FREE（DB text，无 CHECK）；客户端提交后原样入库，格式与超长无业务校验。
     */
    @TableField(value = "images_wsh")
    @Schema(description = "图片URL(逗号分隔)")
    private String images_wsh;

    /**
     * 上下架状态：0-下架 1-上架，仅上架服务可下单。
     * 约束：LOGICAL（DB tinyint DEFAULT '1'、无 CHECK）。
     * 合法值：0/1（来源：StatusCode.SERVICE_DISABLED/SERVICE_ENABLED）；
     * 非法值处理：数据库可存任意整数，非 1 时下单校验失败（BookingErrorCode.SERVICE_OFF_SHELF）。
     * 由商家/管理员在管理端写入。
     */
    @TableField(value = "status_wsh")
    @Schema(description = "状态")
    private Integer status_wsh;

    /**
     * 逻辑删除标志：0-未删除 1-已删除。
     * 约束：AUTO（@TableLogic + 全局 logic-delete-field 配置，DB tinyint DEFAULT 0）；
     * 删除时由 MyBatis-Plus 自动置 1，业务层不应手工写，@JsonIgnore 不对外输出。
     */
    @JsonIgnore
    @TableLogic
    @TableField(value = "deleted_wsh")
    @Schema(description = "逻辑删除标志")
    private Integer deleted_wsh;

    /**
     * 创建时间：服务项目创建的服务端时间。
     * 约束：AUTO（@TableField(fill=INSERT) + DB DEFAULT CURRENT_TIMESTAMP）；
     * 由 MyBatis-Plus 自动填充，仅 null 时填充，客户端不应传入。
     */
    @TableField(value = "created_at_wsh", fill = FieldFill.INSERT)
    @Schema(description = "创建时间")
    private LocalDateTime created_at_wsh;

    /**
     * 更新时间：服务项目最后更新的服务端时间。
     * 约束：AUTO（@TableField(fill=INSERT_UPDATE) + DB ON UPDATE CURRENT_TIMESTAMP）；
     * 由 MyBatis-Plus 自动填充，仅 null 时填充，客户端不应传入。
     */
    @TableField(value = "updated_at_wsh", fill = FieldFill.INSERT_UPDATE)
    @Schema(description = "更新时间")
    private LocalDateTime updated_at_wsh;
}
