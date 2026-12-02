package com.pet.order.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 订单快照实体，映射 order_snapshot_wsh 表，保存下单时点相关实体的不可变快照。
 * <p>
 * 订单创建时对关联实体（用户、宠物、商家、看护者、服务、地址、价格）取快照，
 * 以 JSON 文本存储。即使后续原实体被修改（如看护者改名或调价），历史订单仍可还原当时事实。
 * 每个快照字段存储下单时点对应实体的关键字段 JSON 字符串。
 * <p>
 * 注意：本类负责持久化映射，不代表所有字段可由前端直接修改；除显式说明外，
 * 字段由服务端经本映射写入，客户端可传性以请求 DTO 与 Service 覆盖逻辑为准。
 * 本表所有快照内容均由服务端生成并覆盖，客户端不可传入；order_id_wsh 上有唯一约束。
 */
@Getter
@Setter
@TableName("order_snapshot_wsh")
@Schema(description = "订单快照实体")
public class OrderSnapshot {
    /**
     * 主键：快照记录唯一标识。
     * 约束：AUTO（DB bigint AUTO_INCREMENT + @TableId(IdType.AUTO)）；由数据库分配，
     * 客户端不可传入，历史记录不可变。
     */
    @TableId(value = "id_wsh", type = IdType.AUTO)
    @Schema(description = "ID")
    private Long id_wsh;

    /**
     * 订单ID：快照归属的订单，一单一条快照记录。
     * 约束：HARD（DB bigint NOT NULL + UNIQUE）；由服务端在下单流程写入，客户端不可传入；
     * NULL 触发 1048/1364，重复触发唯一键冲突。
     */
    @Schema(description = "订单ID")
    private Long order_id_wsh;

    /**
     * 订单号：下单时生成的业务单号冗余，便于快照独立查询。
     * 约束：HARD（DB varchar(50) NOT NULL，无默认值）；由服务端按订单号规则生成写入，
     * 客户端不可传入；NULL 触发 1048/1364，超长 1406。
     */
    @Schema(description = "订单号")
    private String order_no_wsh;

    /**
     * 用户快照：下单时用户关键字段的 JSON 文本。
     * 约束：FREE（DB text，无 CHECK）；由服务端序列化生成并覆盖，客户端不可传入，
     * 超长受 text 类型上限限制。
     */
    @Schema(description = "用户快照JSON")
    private String owner_snapshot_wsh;

    /**
     * 宠物快照：下单时宠物关键字段的 JSON 文本。
     * 约束：FREE（DB text，无 CHECK）；由服务端序列化生成并覆盖，客户端不可传入。
     */
    @Schema(description = "宠物快照JSON")
    private String pet_snapshot_wsh;

    /**
     * 商家快照：下单时商家关键字段的 JSON 文本。
     * 约束：FREE（DB text，无 CHECK）；由服务端序列化生成并覆盖，客户端不可传入。
     */
    @Schema(description = "商家快照JSON")
    private String merchant_snapshot_wsh;

    /**
     * 看护者快照：下单时看护者关键字段的 JSON 文本。
     * 约束：FREE（DB text，无 CHECK）；由服务端序列化生成并覆盖，客户端不可传入。
     */
    @Schema(description = "看护者快照JSON")
    private String keeper_snapshot_wsh;

    /**
     * 服务快照：下单时服务项目关键字段的 JSON 文本。
     * 约束：FREE（DB text，无 CHECK）；由服务端序列化生成并覆盖，客户端不可传入。
     */
    @Schema(description = "服务快照JSON")
    private String service_snapshot_wsh;

    /**
     * 地址快照：下单时地址与履约信息的 JSON 文本。
     * 约束：FREE（DB text，无 CHECK）；由服务端序列化生成并覆盖，客户端不可传入。
     */
    @Schema(description = "地址快照JSON")
    private String address_snapshot_wsh;

    /**
     * 价格快照：下单时计价明细的 JSON 文本，与订单上的定价快照字段互为佐证。
     * 约束：FREE（DB text，无 CHECK）；由服务端序列化生成并覆盖，客户端不可传入。
     */
    @Schema(description = "价格快照JSON")
    private String price_snapshot_wsh;

    /**
     * 创建时间：快照生成的服务端时间。
     * 约束：AUTO（@TableField(fill=INSERT) + DB DEFAULT CURRENT_TIMESTAMP）；
     * 由 MyBatis-Plus 自动填充，仅 null 时填充，客户端不应传入。
     */
    @TableField(fill = FieldFill.INSERT)
    @Schema(description = "创建时间")
    private LocalDateTime created_at_wsh;
}
