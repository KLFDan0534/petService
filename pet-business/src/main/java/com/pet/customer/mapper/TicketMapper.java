package com.pet.customer.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.pet.customer.entity.Ticket;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

@Mapper
public interface TicketMapper extends BaseMapper<Ticket> {

    @Select("SELECT * FROM ticket_wsh WHERE kind_wsh = 'complaint' AND deleted_wsh = 0 "
            + "AND (legacy_complaint_id_wsh = #{id} OR (legacy_complaint_id_wsh IS NULL AND id_wsh = #{id}))")
    Ticket selectComplaintById(@Param("id") Long id);

    @Update("UPDATE ticket_wsh SET status_wsh = #{status}, result_wsh = #{result}, updated_at_wsh = NOW() "
            + "WHERE id_wsh = #{id} AND kind_wsh = 'complaint' AND status_wsh = #{expectedStatus} AND deleted_wsh = 0")
    int casUpdateStatus(@Param("id") Long id, @Param("expectedStatus") String expectedStatus,
                        @Param("status") String status, @Param("result") String result);
}
