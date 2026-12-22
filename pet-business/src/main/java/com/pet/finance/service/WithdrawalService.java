package com.pet.finance.service;

import lombok.RequiredArgsConstructor;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.pet.common.BusinessException;
import com.pet.system.service.UserService;
import com.pet.finance.dto.WithdrawalDTO;
import com.pet.finance.entity.Withdrawal;
import com.pet.finance.mapper.WithdrawalMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
public class WithdrawalService {

    private final WithdrawalMapper withdrawalMapper;
    private final AccountingService accountingService;
    private final UserService userService;

    public List<Withdrawal> listByUser(Long userId) {
        return withdrawalMapper.selectList(
                new LambdaQueryWrapper<Withdrawal>()
                        .eq(Withdrawal::getUser_id_wsh, userId)
                        .orderByDesc(Withdrawal::getCreated_at_wsh));
    }

    @Transactional
    public Withdrawal apply(Long userId, BigDecimal amount, String password) {
        if (amount == null || amount.signum() <= 0 || amount.stripTrailingZeros().scale() > 2) {
            throw new BusinessException(400, "提现金额必须大于零且最多两位小数");
        }
        userService.verifyPaymentPassword(userId, password);
        Withdrawal wd = new Withdrawal();
        wd.setUser_id_wsh(userId);
        wd.setAmount_wsh(amount);
        wd.setFee_wsh(BigDecimal.ZERO);
        wd.setActual_amount_wsh(amount);
        wd.setStatus_wsh("completed");
        wd.setRemark_wsh("演示提现，仅在站内记账");
        withdrawalMapper.insert(wd);
        // 提现单、余额和流水同一事务提交。这里不接入银行打款。
        accountingService.debit(userId, amount, "withdraw", null, "withdrawal",
                String.valueOf(wd.getId_wsh()), "withdraw:" + wd.getId_wsh(), "演示提现", null);
        return wd;
    }

    public WithdrawalDTO toDTO(Withdrawal entity) {
        if (entity == null) return null;
        WithdrawalDTO dto = new WithdrawalDTO();
        dto.setId_wsh(entity.getId_wsh());
        dto.setUser_id_wsh(entity.getUser_id_wsh());
        dto.setAmount_wsh(entity.getAmount_wsh());
        dto.setFee_wsh(entity.getFee_wsh());
        dto.setActual_amount_wsh(entity.getActual_amount_wsh());
        dto.setStatus_wsh(entity.getStatus_wsh());
        dto.setRemark_wsh(entity.getRemark_wsh());
        dto.setCreated_at_wsh(entity.getCreated_at_wsh());
        return dto;
    }
}
