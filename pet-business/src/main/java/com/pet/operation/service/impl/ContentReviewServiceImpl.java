package com.pet.operation.service.impl;

import lombok.extern.slf4j.Slf4j;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.pet.common.AfterCommit;
import com.pet.common.BusinessException;
import com.pet.common.PageRequestDTO;
import com.pet.common.ReviewStatus;
import com.pet.operation.entity.ContentReview;
import com.pet.operation.entity.Notification;
import com.pet.operation.mapper.ContentReviewMapper;
import com.pet.operation.service.ContentReviewService;
import com.pet.operation.service.NotificationService;
import com.pet.operation.service.RoleRecipientResolver;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Slf4j
public class ContentReviewServiceImpl implements ContentReviewService {

    private final ContentReviewMapper contentReviewMapper;
    private final RoleRecipientResolver roleRecipientResolver;
    private final NotificationService notificationService;

        public ContentReviewServiceImpl(ContentReviewMapper contentReviewMapper,
                                        RoleRecipientResolver roleRecipientResolver,
                                        NotificationService notificationService) {
        this.contentReviewMapper = contentReviewMapper;
        this.roleRecipientResolver = roleRecipientResolver;
        this.notificationService = notificationService;
    }

    /**
     * 分页查询待审核的举报记录
     */
    @Override
    public IPage<ContentReview> listPendingPage(PageRequestDTO pageParam) {
        log.info("listPendingPage() 被调用");
        Page<ContentReview> page = new Page<>(pageParam.getPage(), pageParam.getSize());
        return contentReviewMapper.selectPage(page,
                new LambdaQueryWrapper<ContentReview>()
                        .eq(ContentReview::getStatus_wsh, ReviewStatus.PENDING)
                        .orderByDesc(ContentReview::getCreated_at_wsh));
    }

    /**
     * 分页查询全部内容审核记录
     */
    @Override
    public IPage<ContentReview> listPage(PageRequestDTO pageParam) {
        log.info("listPage() 被调用");
        Page<ContentReview> page = new Page<>(pageParam.getPage(), pageParam.getSize());
        return contentReviewMapper.selectPage(page,
                new LambdaQueryWrapper<ContentReview>().orderByDesc(ContentReview::getCreated_at_wsh));
    }

    /**
     * 用户举报内容，创建一条 PENDING 状态的审核记录
     */
    @Override
    @Transactional
    public ContentReview report(String targetType, Long targetId, Long reporterId, String reason) {
        if (List.of("order", "service", "merchant", "keeper").contains(targetType.strip().toLowerCase(java.util.Locale.ROOT))) {
            throw new BusinessException(400, "服务问题请从我的投诉选择订单提交");
        }
        ContentReview cr = new ContentReview();
        cr.setTarget_type_wsh(targetType);
        cr.setTarget_id_wsh(targetId);
        cr.setReporter_id_wsh(reporterId);
        cr.setReason_wsh(reason);
        cr.setStatus_wsh(ReviewStatus.PENDING); // 举报初始状态固定为待审核
        contentReviewMapper.insert(cr);
        notifyAdmins(cr);
        return cr;
    }

    /**
     * 审核通过，将状态置为 APPROVED
     */
    @Override
    @Transactional
    public ContentReview approve(Long id, Long reviewerId, String remark) {
        log.info("approve() 被调用");
        ContentReview cr = getById(id);
        cr.setStatus_wsh(ReviewStatus.APPROVED);
        cr.setReviewer_id_wsh(reviewerId);
        cr.setReview_remark_wsh(remark);
        contentReviewMapper.updateById(cr);
        notifyReporter(cr, true, remark);
        return cr;
    }

    /**
     * 驳回审核，将状态置为 REJECTED
     */
    @Override
    @Transactional
    public ContentReview reject(Long id, Long reviewerId, String remark) {
        log.info("reject() 被调用");
        ContentReview cr = getById(id);
        cr.setStatus_wsh(ReviewStatus.REJECTED);
        cr.setReviewer_id_wsh(reviewerId);
        cr.setReview_remark_wsh(remark);
        contentReviewMapper.updateById(cr);
        notifyReporter(cr, false, remark);
        return cr;
    }

    /** 新举报提交后通知全部管理员审核；失败不影响举报落库。 */
    private void notifyAdmins(ContentReview cr) {
        AfterCommit.run(() -> {
            try {
                List<Long> adminUserIds = roleRecipientResolver.findActiveUserIdsByRole("ADMIN");
                if (adminUserIds.isEmpty()) {
                    log.warn("未找到可通知的管理员，内容举报通知跳过: contentReviewId={}", cr.getId_wsh());
                    return;
                }
                String reasonText = cr.getReason_wsh() != null && !cr.getReason_wsh().isBlank()
                        ? cr.getReason_wsh().trim() : "未填写原因";
                for (Long adminUserId : adminUserIds) {
                    Notification notification = new Notification();
                    notification.setUser_id_wsh(adminUserId);
                    notification.setSender_id_wsh(cr.getReporter_id_wsh());
                    notification.setTitle_wsh("新的内容举报待审核");
                    notification.setContent_wsh("用户举报了" + targetText(cr.getTarget_type_wsh())
                            + "（ID：" + cr.getTarget_id_wsh() + "），原因：" + reasonText + "。请前往内容审核处理。");
                    notification.setType_wsh("report_admin");
                    notification.setRelated_id_wsh(cr.getId_wsh());
                    notification.setIs_read_wsh(0);
                    notificationService.create(notification);
                }
            } catch (Exception e) {
                log.warn("内容举报管理员通知发送失败: contentReviewId={}", cr.getId_wsh(), e);
            }
        });
    }

    /** 举报审核结束后通知举报人；失败不影响审核结果。 */
    private void notifyReporter(ContentReview cr, boolean approved, String remark) {
        if (cr.getReporter_id_wsh() == null) {
            return;
        }
        AfterCommit.run(() -> {
            try {
                Notification notification = new Notification();
                notification.setUser_id_wsh(cr.getReporter_id_wsh());
                notification.setSender_id_wsh(cr.getReviewer_id_wsh());
                notification.setTitle_wsh("举报处理结果");
                String remarkText = remark != null && !remark.isBlank() ? "，备注：" + remark.trim() : "";
                notification.setContent_wsh(approved
                        ? "您提交的内容举报已核实处理" + remarkText + "。"
                        : "您提交的内容举报未通过审核" + remarkText + "。");
                notification.setType_wsh("report");
                notification.setRelated_id_wsh(cr.getId_wsh());
                notification.setIs_read_wsh(0);
                notificationService.create(notification);
            } catch (Exception e) {
                log.warn("举报结果通知发送失败: contentReviewId={}, reporterId={}",
                        cr.getId_wsh(), cr.getReporter_id_wsh(), e);
            }
        });
    }

    private String targetText(String targetType) {
        if (targetType == null) {
            return "内容";
        }
        return switch (targetType) {
            case "rating" -> "一条评价";
            case "complaint" -> "一条投诉";
            case "chat" -> "一条聊天消息";
            default -> "内容";
        };
    }

    /**
     * 业务作用：按主键加载内容审核记录，不存在则抛异常。
     * 业务规则：记录必须存在。
     * 异常情况：记录为空抛 BusinessException("审核记录不存在")。
     * 注意事项：未校验记录当前状态，审核与驳回可对任意状态记录执行。
     */
    private ContentReview getById(Long id) {
        ContentReview cr = contentReviewMapper.selectById(id);
        // 记录不存在直接中断审核
        if (cr == null) throw new BusinessException("审核记录不存在");
        return cr;
    }
}
