package com.pet.boarding.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Getter;
import lombok.Setter;
import java.math.BigDecimal;
import java.time.LocalDateTime;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 用户地址（Address）实体，映射 address_wsh 表。
 * <p>
 * 存储用户的收货/联系地址，支持多地址管理和默认地址设置。
 * 每个地址包含标签（如"家"、"公司"）、联系人、联系电话、地理坐标等信息。
 * 一个用户可以有多个地址，但最多只有一个默认地址。
 * <p>
 * 注意：本类负责持久化映射，不代表所有字段可由前端直接修改；除显式说明外，
 * 字段由服务端经本映射写入，客户端可传性以请求 DTO 与 Service 覆盖逻辑为准。
 *
 * @author: wsh
 */
@Getter
@Setter
@TableName("address_wsh")
@Schema(description = "地址实体")
public class Address {
    /**
     * 主键：地址记录唯一标识。
     * 约束：AUTO（DB bigint AUTO_INCREMENT + @TableId(IdType.AUTO)）；由数据库分配，
     * 客户端不可传入，历史记录不可变。
     */
    @TableId(type = IdType.AUTO, value = "id_wsh")
    @Schema(description = "ID")
    private Long id_wsh;

    /**
     * 用户ID：地址归属的用户，用于按登录用户隔离地址列表。
     * 约束：HARD（DB bigint NOT NULL，无默认值）；由服务端从登录态赋值，
     * AddressCreateRequestDTO 无同名字段，客户端不可传入；NULL 触发 1048/1364。
     */
    @TableField(value = "user_id_wsh")
    @Schema(description = "用户ID")
    private Long user_id_wsh;

    /**
     * 标签：地址别名（如"家""公司""学校"），便于用户识别。
     * 约束：HARD（DB varchar(50) NOT NULL DEFAULT ''，无 CHECK）；自由文本无枚举，
     * 由客户端业务请求提交并经 Service 原样写入；NULL 触发 1048/1364，超长 1406。
     */
    @TableField(value = "label_wsh")
    @Schema(description = "标签")
    private String label_wsh;

    /**
     * 收货人姓名：联系该地址时的收件人姓名。
     * 约束：HARD（DB varchar(50) NOT NULL，无默认值）；由客户端业务请求提交并原样写入，
     * NULL 触发 1048/1364，超长 1406。
     */
    @TableField(value = "name_wsh")
    @Schema(description = "名称")
    private String name_wsh;

    /**
     * 收货人电话：联系该地址的手机号，数据库只存字符串不做格式校验。
     * 约束：HARD（DB varchar(20) NOT NULL，无默认值）；由客户端业务请求提交并原样写入，
     * NULL 触发 1048/1364，超长 1406。
     */
    @TableField(value = "phone_wsh")
    @Schema(description = "手机号")
    private String phone_wsh;

    /**
     * 地址：省市区街道等主体地址文本。
     * 约束：HARD（DB varchar(500) NOT NULL，无默认值）；由客户端业务请求提交并原样写入，
     * NULL 触发 1048/1364，超长 1406。
     */
    @TableField(value = "address_wsh")
    @Schema(description = "地址")
    private String address_wsh;

    /**
     * 详细地址：门牌号、楼层等补充信息。
     * 约束：FREE（DB varchar(500) DEFAULT ''，无 CHECK）；自由文本无枚举，
     * 由客户端业务请求提交并原样写入，超长 1406，未知值原样入库。
     */
    @TableField(value = "detail_wsh")
    @Schema(description = "详细地址")
    private String detail_wsh;

    /**
     * 纬度：地址地理坐标，供距离计算与地图展示。
     * 约束：SOFT（DB decimal(10,7) 可空、无 CHECK）；数据库可存任意值，
     * 未发现 Service 做值域校验，由客户端业务请求提交并原样入库。
     */
    @TableField(value = "latitude_wsh")
    @Schema(description = "纬度")
    private BigDecimal latitude_wsh;

    /**
     * 经度：地址地理坐标，供距离计算与地图展示。
     * 约束：SOFT（DB decimal(10,7) 可空、无 CHECK）；数据库可存任意值，
     * 未发现 Service 做值域校验，由客户端业务请求提交并原样入库。
     */
    @TableField(value = "longitude_wsh")
    @Schema(description = "经度")
    private BigDecimal longitude_wsh;

    /**
     * 是否默认：标记用户默认地址，0-否 1-是。
     * 约束：HARD（DB tinyint NOT NULL DEFAULT '0'，无 CHECK）；合法值 0/1（来源：实现约定），
     * 数据库可存任意整数，业务判断依赖 Service 约定；由服务端在设默认时写入。
     */
    @TableField(value = "is_default_wsh")
    @Schema(description = "是否默认")
    private Integer is_default_wsh;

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
     * 创建时间：地址记录创建的服务端时间。
     * 约束：AUTO（@TableField(fill=INSERT) + DB DEFAULT CURRENT_TIMESTAMP）；
     * 由 MyBatis-Plus 自动填充，仅 null 时填充，客户端不应传入。
     */
    @TableField(value = "created_at_wsh", fill = FieldFill.INSERT)
    @Schema(description = "创建时间")
    private LocalDateTime created_at_wsh;

    /**
     * 更新时间：地址记录最后更新的服务端时间。
     * 约束：AUTO（@TableField(fill=INSERT_UPDATE) + DB ON UPDATE CURRENT_TIMESTAMP）；
     * 由 MyBatis-Plus 自动填充，仅 null 时填充，客户端不应传入。
     */
    @TableField(value = "updated_at_wsh", fill = FieldFill.INSERT_UPDATE)
    @Schema(description = "更新时间")
    private LocalDateTime updated_at_wsh;
}
