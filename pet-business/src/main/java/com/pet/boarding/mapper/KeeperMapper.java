package com.pet.boarding.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.pet.boarding.entity.Keeper;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface KeeperMapper extends BaseMapper<Keeper> {

    @Update("""
            UPDATE keeper_wsh SET max_pets_wsh = #{maxPets}
            WHERE id_wsh = #{id} AND deleted_wsh = 0
              AND merchant_id_wsh IN (SELECT id_wsh FROM merchant_wsh
                                      WHERE user_id_wsh = #{merchantUserId} AND deleted_wsh = 0)
            """)
    int updateMaxPets(@Param("id") Long id, @Param("maxPets") int maxPets, @Param("merchantUserId") Long merchantUserId);

    @Select("SELECT max_pets_wsh FROM keeper_wsh WHERE id_wsh = #{id} AND deleted_wsh = 0 FOR UPDATE")
    Integer selectMaxPetsForUpdate(@Param("id") Long id);
}
