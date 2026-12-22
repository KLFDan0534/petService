package com.pet.customer.service;

import com.pet.customer.dto.RatingCreateRequestDTO;
import com.pet.customer.dto.RatingDTO;

import java.util.List;

/**
 * 【业务模块】评价管理
 * 业务作用：提供用户对服务和照护者的评价功能，包括打分、评论内容管理和评价汇总。
 * 只允许 service（服务）和 keeper（照护者）两种评价目标；商家评分由其旗下服务评价汇总。
 */
public interface RatingService {
    /**
     * 按目标查询评价列表
     *
     * 业务作用：根据目标对象 ID 和类型查询评价列表。
     * 查询 merchant 时返回该商家旗下所有服务的评价（只读汇总，不再产生新的商家评价）。
     *
     * @param targetId   目标对象 ID（服务ID/照护者ID；merchant 作为只读汇总入口）
     * @param targetType 目标类型（service/keeper/merchant）
     * @return 评价DTO列表，按创建时间倒序
     */
    List<RatingDTO> getRatingsByTarget(Long targetId, String targetType);

    /**
     * 创建评价
     *
     * 业务作用：用户为指定已完成订单的服务或照护者创建评价。
     * 业务规则：同一订单同一维度不可重复评价；订单需已完成；评价后同步刷新照护者/商家评分。
     * 异常情况：目标为空或为商家抛异常；评分越界抛异常；订单未完成抛异常；重复评价抛异常。
     * 注意事项：服务维度评价未传订单时自动查找最近已完成订单。
     *
     * @param userId  评价人用户 ID
     * @param request 评价创建请求
     * @return 创建成功的评价 DTO
     */
    RatingDTO createRating(Long userId, RatingCreateRequestDTO request);

    /**
     * 回复评价
     *
     * 业务作用：商家或照看者回复一条评价。
     * 业务规则：商家可回复自己旗下服务的评价；照看者只能回复 keeper 类型评价；历史商家评价不支持回复。
     * 异常情况：评价不存在抛异常；无权回复抛 BusinessException(403)。
     *
     * @param id     评价 ID
     * @param reply  回复内容
     * @param userId 回复者用户 ID
     * @return 更新后的评价 DTO
     */
    RatingDTO replyRating(Long id, String reply, Long userId);

    /**
     * 查询当前用户的评价（可按订单过滤）
     *
     * 业务作用：返回当前用户对某订单的评价；orderId 为空时返回本人全部 service/keeper 评价。
     * 业务规则：仅返回当前用户自己的评价。
     */
    List<RatingDTO> getMyRatingsByOrder(Long userId, Long orderId);
}
