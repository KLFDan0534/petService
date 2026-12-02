package com.pet.operation.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.Setter;
import java.time.LocalDateTime;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 文件上传记录实体，映射 {@code file_record_wsh} 表，记录上传到 MinIO 的每个文件的元信息。
 * <p>
 * 包括原始文件名、MinIO 对象存储路径、文件大小、内容类型及所属用户。
 * 不包含文件二进制数据，文件流存储在 MinIO 中。
 * <p>
 * 注意：持久化映射只说明字段与数据库列对应，并不代表这些字段可由前端直接修改；
 * 对象名、归属与时间戳由服务端上传流程写入。
 */
@Getter
@Setter
@TableName("file_record_wsh")
@Schema(description = "文件记录实体")
public class FileRecord {

    /**
     * 文件记录ID。
     * 约束类型：AUTO（DB bigint AUTO_INCREMENT，由数据库分配）。
     * 数据来源：数据库自增；客户端不应传入。
     */
    @TableId(type = IdType.AUTO, value = "id_wsh")
    @Schema(description = "ID")
    private Long id_wsh;

    /**
     * 上传时的原始文件名。
     * 约束类型：FREE（DB varchar(255)，无 CHECK，超长报 1406）。
     * 数据来源：客户端上传文件携带，服务端记录元信息。
     */
    @TableField(value = "original_name_wsh")
    @Schema(description = "原始文件名")
    private String original_name_wsh;

    /**
     * MinIO 中的对象名，是定位文件二进制数据的实际键。
     * 约束类型：HARD（DB varchar(500) NOT NULL，无默认值）。
     * 数据来源：服务端上传成功后生成；客户端不应直接指定。
     */
    @TableField(value = "object_name_wsh")
    @Schema(description = "存储对象名")
    private String object_name_wsh;

    /**
     * 文件大小（字节）。
     * 约束类型：SOFT（DB bigint，可空，无 CHECK）。
     * 数据来源：服务端按上传内容计算；客户端不应指定。
     */
    @TableField(value = "size_wsh")
    @Schema(description = "文件大小(字节)")
    private Long size_wsh;

    /**
     * 文件 MIME 内容类型。
     * 约束类型：SOFT（DB varchar(100)，可空，无 CHECK）。
     * 数据来源：服务端按上传内容判定；客户端不应直接指定。
     */
    @TableField(value = "content_type_wsh")
    @Schema(description = "内容类型")
    private String content_type_wsh;

    /**
     * 文件用途：product（产品图片）/ avatar（头像）/ evidence（资质证明）/ 其他，来源：DDL 列注释。
     * 约束类型：SOFT（DB varchar(50)，可空，无 CHECK，未知值原样入库）。
     * 数据来源：服务端按上传场景写入；客户端不应随意指定用途。
     */
    @TableField(value = "purpose_wsh")
    @Schema(description = "文件用途: product-产品图片 avatar-头像 evidence-资质证明 其他")
    private String purpose_wsh;

    /**
     * 服务端归属商家ID，用于产品图片等受管文件的权限判定。
     * 约束类型：SOFT（DB bigint，可空，无 CHECK）。
     * 数据来源：服务端从上传上下文写入；客户端不应指定。
     */
    @TableField(value = "merchant_id_wsh")
    @Schema(description = "服务端归属商家ID(产品图片等受管文件)")
    private Long merchant_id_wsh;

    /**
     * 上传用户ID。
     * 约束类型：SOFT（DB bigint，可空，无 CHECK）。
     * 数据来源：服务端按当前登录用户写入；客户端不应伪装他人。
     */
    @TableField(value = "user_id_wsh")
    @Schema(description = "用户ID")
    private Long user_id_wsh;

    /**
     * 创建时间，即上传时间。
     * 约束类型：AUTO——由 MyBatis-Plus MetaObjectHandler 在 insert 时填充，DB 亦有默认值。
     * 数据来源：服务端时间；客户端无需传入，仅字段为 null 时填充。
     */
    @TableField(value = "created_at_wsh", fill = FieldFill.INSERT)
    @Schema(description = "创建时间")
    private LocalDateTime created_at_wsh;

    /**
     * 更新时间。
     * 约束类型：AUTO——由 MyBatis-Plus MetaObjectHandler 在 insert/update 时填充，DB 亦有默认值。
     * 数据来源：服务端时间；客户端无需传入。
     */
    @TableField(value = "updated_at_wsh", fill = FieldFill.INSERT_UPDATE)
    @Schema(description = "更新时间")
    private LocalDateTime updated_at_wsh;

    /**
     * 文件访问URL，非持久化字段（{@code @TableField(exist=false)}），不落库、无数据库列约束。
     * 约束类型：FREE。字段在 Entity 中无赋值点（来源：01-entity.md §八 UNKNOWN 明细），
     * 同名设置仅发生在 DTO/VO；实际地址由 MinIO 服务按 object_name_wsh 现算。
     * 数据来源与去向：客户端值不会写入本实体对应数据库列，序列化输出通常为空。
     */
    @Getter(AccessLevel.NONE)
    @TableField(exist = false)
    @Schema(description = "文件URL")
    private String url_wsh;

    /**
     * 业务作用：返回非持久化字段 url_wsh 的值，供序列化时作为文件访问地址输出。
     * 业务规则：url_wsh 标注 @TableField(exist=false)，不参与数据库读写。
     * 注意事项：
     * 字段上的 @Getter(AccessLevel.NONE) 抑制了 Lombok 生成 getter，故需手写本方法；当前代码库中未见对 url_wsh 赋值的位置，实际调用通常返回 null，真正可用的地址由 MinIO 服务按 object_name_wsh 现算。
     */
    public String getUrl_wsh() {
        return url_wsh;
    }
}
