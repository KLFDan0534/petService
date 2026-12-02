package com.pet.boarding.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

import io.swagger.v3.oas.annotations.media.Schema;

/**
 * 看护者考勤签到（KeeperAttendance）实体，映射 keeper_attendance_wsh 表。
 * <p>
 * 记录看护者每天上下班的签到/签退信息，包含签到/签退的时间、地理位置（经纬度）、
 * 地址文本、定位精度、与商家的距离等。
 * 签到/签退时系统会校验看护者是否在商家设定的打卡半径范围内（地理围栏）。
 * 一条记录代表一个完整的班次：check_in_at（签到时间）→ check_out_at（签退时间）。
 * check_out_at 为 null 表示当前班次尚未结束（在岗）。
 * <p>
 * 注意：本类负责持久化映射，不代表所有字段可由前端直接修改；除显式说明外，
 * 字段由服务端经本映射写入，客户端可传性以请求 DTO 与 Service 覆盖逻辑为准。
 * 已知缺口：前端 AttendanceCheckRequestDTO.location_source_wsh 有提交但本实体无对应列，
 * Service 签到/签退也逐字段 set 时忽略了它，属静默丢弃（来源：05 交叉映射）。
 */
@Getter
@Setter
@TableName("keeper_attendance_wsh")
@Schema(description = "看护者签到实体")
public class KeeperAttendance {
    /**
     * 主键：考勤记录唯一标识。
     * 约束：AUTO（DB bigint AUTO_INCREMENT + @TableId(IdType.AUTO)）；由数据库分配，
     * 客户端不可传入，历史记录不可变。
     */
    @TableId(value = "id_wsh", type = IdType.AUTO)
    @Schema(description = "ID")
    private Long id_wsh;

    /**
     * 看护者ID：本条考勤记录的打卡人。
     * 约束：HARD（DB bigint NOT NULL，无默认值）；由服务端从登录态/看护者身份写入，
     * 客户端不应指定；NULL 触发 1048/1364。
     */
    @Schema(description = "看护者ID")
    private Long keeper_id_wsh;

    /**
     * 商家ID：打卡归属的商家，与看护者所属商家一起用于围栏校验。
     * 约束：HARD（DB bigint NOT NULL，无默认值）；由服务端派生写入，客户端不应指定；
     * NULL 触发 1048/1364。
     */
    @Schema(description = "商家ID")
    private Long merchant_id_wsh;

    /**
     * 签到时间：上班打卡的服务端记录时间。
     * 约束：HARD（DB datetime NOT NULL，无默认值）；由签到接口服务端生成写入，
     * 客户端不应指定；NULL 触发 1048/1364。
     */
    @Schema(description = "签到时间")
    private LocalDateTime check_in_at_wsh;

    /**
     * 签到纬度：签到位置坐标，参与地理围栏距离计算。
     * 约束：HARD（DB decimal(10,7) NOT NULL）；由客户端上报定位并经 Service 写入，
     * NULL 触发 1048/1364，数据库无 CHECK。
     */
    @Schema(description = "签到纬度")
    private BigDecimal check_in_latitude_wsh;

    /**
     * 签到经度：签到位置坐标，参与地理围栏距离计算。
     * 约束：HARD（DB decimal(10,7) NOT NULL）；由客户端上报定位并经 Service 写入，
     * NULL 触发 1048/1364，数据库无 CHECK。
     */
    @Schema(description = "签到经度")
    private BigDecimal check_in_longitude_wsh;

    /**
     * 签到地址：客户端定位反查得到的地址文本，仅作展示留痕。
     * 约束：FREE（DB varchar(500) 可空、无 CHECK）；客户端上报后原样写入，超长 1406。
     */
    @Schema(description = "签到地址")
    private String check_in_address_wsh;

    /**
     * 签到精度：定位精度（米），用于评估坐标可信度。
     * 约束：SOFT（DB decimal(10,2) 可空、无 CHECK）；客户端上报，Service 写入后原样入库，
     * 未发现值域校验。
     */
    @Schema(description = "签到精度(米)")
    private BigDecimal check_in_accuracy_wsh;

    /**
     * 签到距离：签到点与商家的距离（米），与 radius_meters_wsh 比对判断是否越界。
     * 约束：HARD（DB decimal(10,2) NOT NULL）；由服务端按坐标计算写入，客户端不应指定；
     * NULL 触发 1048/1364。
     */
    @Schema(description = "签到距离(米)")
    private BigDecimal check_in_distance_wsh;

    /**
     * 签退时间：下班打卡时间；为 null 表示当前班次尚未结束。
     * 约束：SOFT（DB datetime 可空、无 CHECK）；由签退接口服务端生成写入，
     * 客户端不应指定；未签退时保持 null，数据库可存任意时间值。
     */
    @Schema(description = "签退时间")
    private LocalDateTime check_out_at_wsh;

    /**
     * 签退纬度：签退位置坐标，用于核对是否在岗。
     * 约束：SOFT（DB decimal(10,7) 可空）；客户端上报定位并经 Service 写入，未签退时为 null。
     */
    @Schema(description = "签退纬度")
    private BigDecimal check_out_latitude_wsh;

    /**
     * 签退经度：签退位置坐标，用于核对是否在岗。
     * 约束：SOFT（DB decimal(10,7) 可空）；客户端上报定位并经 Service 写入，未签退时为 null。
     */
    @Schema(description = "签退经度")
    private BigDecimal check_out_longitude_wsh;

    /**
     * 签退地址：签退时定位反查的地址文本。
     * 约束：FREE（DB varchar(500) 可空、无 CHECK）；客户端上报后原样写入，超长 1406。
     */
    @Schema(description = "签退地址")
    private String check_out_address_wsh;

    /**
     * 签退精度：签退定位精度（米）。
     * 约束：SOFT（DB decimal(10,2) 可空、无 CHECK）；客户端上报并原样入库，未签退时为 null。
     */
    @Schema(description = "签退精度(米)")
    private BigDecimal check_out_accuracy_wsh;

    /**
     * 签退距离：签退点与商家的距离（米）。
     * 约束：SOFT（DB decimal(10,2) 可空、无 CHECK）；由服务端计算写入，未签退时为 null。
     */
    @Schema(description = "签退距离(米)")
    private BigDecimal check_out_distance_wsh;

    /**
     * 签到半径：本次打卡采用的地理围栏半径（米），取自商家配置并随记录留痕。
     * 约束：HARD（DB int NOT NULL，无默认值）；由服务端从商家配置写入，客户端不应指定；
     * NULL 触发 1048/1364。
     */
    @Schema(description = "签到半径(米)")
    private Integer radius_meters_wsh;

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
     * 创建时间：考勤记录创建的服务端时间。
     * 约束：AUTO（@TableField(fill=INSERT) + DB DEFAULT CURRENT_TIMESTAMP）；
     * 由 MyBatis-Plus 自动填充，仅 null 时填充，客户端不应传入。
     */
    @TableField(fill = FieldFill.INSERT)
    @Schema(description = "创建时间")
    private LocalDateTime created_at_wsh;

    /**
     * 更新时间：考勤记录最后更新的服务端时间（如补写签退）。
     * 约束：AUTO（@TableField(fill=INSERT_UPDATE) + DB ON UPDATE CURRENT_TIMESTAMP）；
     * 由 MyBatis-Plus 自动填充，仅 null 时填充，客户端不应传入。
     */
    @TableField(fill = FieldFill.INSERT_UPDATE)
    @Schema(description = "更新时间")
    private LocalDateTime updated_at_wsh;
}
