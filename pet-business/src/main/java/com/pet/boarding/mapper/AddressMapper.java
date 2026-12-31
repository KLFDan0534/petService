package com.pet.boarding.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.pet.boarding.entity.Address;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

@Mapper
public interface AddressMapper extends BaseMapper<Address> {
    // 首次新增时还没有可锁的联系人，同一用户的默认项变更按账号串行。
    @Select("SELECT id_wsh FROM user_wsh WHERE id_wsh = #{userId} FOR UPDATE")
    Long lockOwner(@Param("userId") Long userId);
}
