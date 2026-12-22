package com.pet.finance.service;

import com.pet.common.BusinessException;
import com.pet.system.service.UserService;
import com.pet.finance.entity.Withdrawal;
import com.pet.finance.mapper.WithdrawalMapper;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class WithdrawalServiceTest {
    private final WithdrawalMapper mapper = mock(WithdrawalMapper.class);
    private final AccountingService accounting = mock(AccountingService.class);
    private final UserService users = mock(UserService.class);
    private final WithdrawalService service = new WithdrawalService(mapper, accounting, users);

    @Test
    void wrongPasswordStopsWithdrawal() {
        doThrow(new BusinessException("支付密码错误")).when(users).verifyPaymentPassword(7L, "000000");
        assertThrows(BusinessException.class, () -> service.apply(7L, BigDecimal.TEN, "000000"));
        verifyNoInteractions(mapper, accounting);
    }

    @Test
    void completesAndDebitsOnceWithWithdrawalId() {
        when(mapper.insert(any(Withdrawal.class))).thenAnswer(call -> {
            call.getArgument(0, Withdrawal.class).setId_wsh(19L);
            return 1;
        });
        BigDecimal amount = new BigDecimal("12.30");
        Withdrawal wd = service.apply(7L, amount, "012345");
        assertEquals("completed", wd.getStatus_wsh());
        assertEquals(amount, wd.getActual_amount_wsh());
        verify(accounting).debit(7L, amount, "withdraw", null, "withdrawal", "19", "withdraw:19", "演示提现", null);
        verifyNoMoreInteractions(accounting);
    }

    @Test
    void rejectsInvalidAmountsBeforeWriting() {
        for (BigDecimal amount : new BigDecimal[]{null, BigDecimal.ZERO, BigDecimal.TEN.negate(), new BigDecimal("0.001")}) {
            assertThrows(BusinessException.class, () -> service.apply(7L, amount, "012345"));
        }
        verifyNoInteractions(mapper, accounting);
    }

    @Test
    void insufficientBalancePropagatesToTransaction() {
        var failure = new BusinessException("可用余额不足");
        when(accounting.debit(any(), any(), any(), any(), any(), any(), any(), any(), any())).thenThrow(failure);
        assertSame(failure, assertThrows(BusinessException.class, () -> service.apply(7L, BigDecimal.TEN, "012345")));
    }
}
