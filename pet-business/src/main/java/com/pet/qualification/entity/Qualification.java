package com.pet.qualification.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 资质实体，映射 qualification_wsh 表，保存商家或看护者上传的证照/资质文件
 * （如营业执照、看护者证书）及其审核信息。
 * <p>
 * 审核生命周期为 pending → approved / rejected；可见范围决定对外展示时是否脱敏文件 URL。
 * <p>
 * 注意：本类负责持久化映射，不代表所有字段可由前端直接修改；除显式说明外，
 * 字段由服务端经本映射写入，客户端可传性以请求 DTO 与 Service 覆盖逻辑为准。
 * 已知缺口：visibility_wsh 约定 masked_public 脱敏，但 QualificationServiceImpl.maskUrl
 * 实际直接返回原 URL；审核状态等取值由私有常量/字面量维护，数据库无 CHECK（来源：04-status §8）。
 */
@Getter
@Setter
@TableName("qualification_wsh")
@Schema(description = "资质实体")
public class Qualification {
    /**
     * 主键：资质记录唯一标识。
     * 约束：AUTO（DB bigint AUTO_INCREMENT + @TableId(IdType.AUTO)）；由数据库分配，
     * 客户端不可传入，历史记录不可变。
     */
    @TableId(value = "id_wsh", type = IdType.AUTO)
    @Schema(description = "ID")
    private Long id_wsh;

    /**
     * 所属者类型：资质归属的业务主体类别。
     * 约束：HARD（DB varchar(30) NOT NULL，无默认值）。
     * 合法值：DDL 注释 merchant/keeper/adopter；Service 常量仅定义 merchant/keeper
     * （来源：QualificationService.OWNER_TYPE_*），adopter 是否有写入路径 UNKNOWN，待确认。
     * 非法值处理：数据库可存任意字符串，超长 1406，业务判断依赖 Service 白名单/前置态校验。
     */
    @Schema(description = "所属者类型")
    private String owner_type_wsh;

    /**
     * 所属业务主体ID：资质归属的商家/看护者/领养人记录ID。
     * 约束：HARD（DB bigint NOT NULL，无默认值）；客户端可提交，由 Service 按 owner_type 写入；
     * NULL 触发 1048/1364，主体一致性依赖 Service 校验。
     */
    @Schema(description = "宠物主用户ID")
    private Long owner_id_wsh;

    /**
     * 提交用户ID：实际上传资质的系统账号。
     * 约束：SOFT（DB bigint 可空、无 CHECK）；由服务端从登录态写入，客户端不应指定，
     * 未发现值域校验。
     */
    @Schema(description = "用户ID")
    private Long user_id_wsh;

    /**
     * 资质类型：区分营业执照、看护者证书等。
     * 约束：HARD（DB varchar(50) NOT NULL，无默认值）。
     * 合法值：DDL 仅写"资质类型"；Service 常量定义 business_license/keeper_certificate
     * （来源：QualificationService.QUAL_TYPE_*）；其他取值以业务代码为准，待确认（UNKNOWN）。
     * 非法值处理：数据库可存任意字符串，超长 1406。
     */
    @Schema(description = "资质类型")
    private String qual_type_wsh;

    /**
     * 展示标题：资质对外展示名称，为空时由 Service 按资质类型生成默认值。
     * 约束：SOFT（DB varchar(100) 可空、无 CHECK）；客户端可提交，为空由服务端补齐，超长 1406。
     */
    @Schema(description = "标题")
    private String title_wsh;

    /**
     * 资质文件URL：上传后的文件访问地址。
     * 约束：FREE（DB varchar(1000) 可空、无 CHECK）；由文件上传流程回填，客户端不应直接指定；
     * 对外展示时按 visibility_wsh 决定是否脱敏，但当前 maskUrl 实现直接返回原地址（已知缺口）。
     */
    @Schema(description = "文件URL")
    private String file_url_wsh;

    /**
     * 资质摘要：资质内容简述。
     * 约束：FREE（DB varchar(500) 可空、无 CHECK）；客户端可提交后原样入库，超长 1406。
     */
    @Schema(description = "资质摘要")
    private String summary_wsh;

    /**
     * 审核状态：资质审核进度。
     * 约束：HARD（DB varchar(20) NOT NULL DEFAULT 'pending'）+ LOGICAL（Service 前置态判断）。
     * 合法值：pending/approved/rejected（来源：QualificationService.STATUS_* 与 ReviewStatus 同字面量）；
     * 仅 pending 可转 approved/rejected，重提回到 pending。
     * 非法值处理：数据库无 CHECK 可存任意字符串，审核前置态判断会漏过，资质长期挂起；
     * 客户端不可直接指定。
     */
    @Schema(description = "状态")
    private String status_wsh;

    /**
     * 可见范围：决定文件 URL 对外展示时是否脱敏。
     * 约束：HARD（DB varchar(20) NOT NULL DEFAULT 'masked_public'，无 CHECK）。
     * 合法值：DDL 注释 private/masked_public/public；Service 创建时固定写 masked_public
     * （来源：QualificationService.VISIBILITY_MASKED_PUBLIC），其他取值是否有写入路径 UNKNOWN，待确认。
     * 非法值处理：数据库可存任意字符串，业务判断依赖 Service 常量比较。
     */
    @Schema(description = "可见范围")
    private String visibility_wsh;

    /**
     * 审核人ID：执行通过/驳回操作的管理员账号。
     * 约束：SOFT（DB bigint 可空、无 CHECK）；由服务端从登录态写入，客户端不可指定。
     */
    @Schema(description = "审核人ID")
    private Long reviewer_id_wsh;

    /**
     * 审核备注：驳回等原因说明，自由文本。
     * 约束：FREE（DB varchar(500) 可空、无 CHECK）；由管理端填写后原样入库，超长 1406。
     */
    @Schema(description = "审核备注")
    private String review_remark_wsh;

    /**
     * 逻辑删除标志：0-未删除 1-已删除。
     * 约束：AUTO（@TableLogic + 全局 logic-delete-field 配置，DB tinyint DEFAULT 0）；
     * 删除时由 MyBatis-Plus 自动置 1，业务层不应手工写，@JsonIgnore 不对外输出。
     */
    @JsonIgnore
    @TableLogic
    @Schema(description = "逻辑删除标志")
    private Integer deleted_wsh;

    /**
     * 创建时间：资质记录创建的服务端时间。
     * 约束：AUTO（@TableField(fill=INSERT) + DB DEFAULT CURRENT_TIMESTAMP）；
     * 由 MyBatis-Plus 自动填充，仅 null 时填充，客户端不应传入。
     */
    @TableField(fill = FieldFill.INSERT)
    @Schema(description = "创建时间")
    private LocalDateTime created_at_wsh;

    /**
     * 更新时间：资质记录最后更新的服务端时间（如审核状态变更）。
     * 约束：AUTO（@TableField(fill=INSERT_UPDATE) + DB ON UPDATE CURRENT_TIMESTAMP）；
     * 由 MyBatis-Plus 自动填充，仅 null 时填充，客户端不应传入。
     */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    @Schema(description = "更新时间")
    private LocalDateTime updated_at_wsh;
}
