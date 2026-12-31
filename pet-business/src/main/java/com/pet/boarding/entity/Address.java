package com.pet.boarding.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonIgnore;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

/** 预约联系人沿用原表，保留历史联系人的姓名、电话和默认标记。 */
@Getter
@Setter
@TableName("address_wsh")
public class Address {
    @TableId(type = IdType.AUTO, value = "id_wsh")
    private Long id_wsh;

    @TableField("user_id_wsh")
    private Long user_id_wsh;

    @TableField("name_wsh")
    private String name_wsh;

    @TableField("phone_wsh")
    private String phone_wsh;

    // 兼容旧表的非空列，新增写空串，历史地址不读取、不覆盖。
    @JsonIgnore
    @TableField(value = "address_wsh", select = false, updateStrategy = FieldStrategy.NEVER)
    private String address_wsh = "";

    @TableField("is_default_wsh")
    private Integer is_default_wsh;

    @JsonIgnore
    @TableLogic
    @TableField("deleted_wsh")
    private Integer deleted_wsh;

    @TableField(value = "created_at_wsh", fill = FieldFill.INSERT)
    private LocalDateTime created_at_wsh;

    @TableField(value = "updated_at_wsh", fill = FieldFill.INSERT_UPDATE)
    private LocalDateTime updated_at_wsh;
}
