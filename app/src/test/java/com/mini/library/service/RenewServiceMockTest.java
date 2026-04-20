package com.mini.library.service;

import com.mini.library.common.BizException;
import com.mini.library.common.ResultCode;
import com.mini.library.config.RuleConfig;
import com.mini.library.domain.BorrowRecordDO;
import com.mini.library.mapper.BorrowRecordMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class RenewServiceMockTest {

    @Mock BorrowRecordMapper borrowRecordMapper;
    @Mock RuleConfig         ruleConfig;

    @InjectMocks RenewService renewService;

    private BorrowRecordDO activeBorrowRecord;

    @BeforeEach
    void setUp() {
        activeBorrowRecord = new BorrowRecordDO();
        activeBorrowRecord.setId(9001L);
        activeBorrowRecord.setReaderId(2001L);
        activeBorrowRecord.setStatus("BORROWED");
        activeBorrowRecord.setDueTime(LocalDateTime.now().plusDays(10));
        activeBorrowRecord.setReturnTime(null); // 未续借过

        when(ruleConfig.getRenewDays()).thenReturn(15);
    }

    @Test
    @DisplayName("UC-03 正常续借：dueTime 延长 15 天")
    void renew_happy() {
        when(borrowRecordMapper.selectById(9001L)).thenReturn(activeBorrowRecord);
        when(borrowRecordMapper.updateStatus(eq(9001L), eq("BORROWED"), any())).thenReturn(1);

        LocalDateTime originalDue = activeBorrowRecord.getDueTime();
        BorrowRecordDO result = renewService.renew(9001L);

        assertThat(result.getDueTime()).isEqualTo(originalDue.plusDays(15));
    }

    @Test
    @DisplayName("UC-03 记录不存在：抛 LIB_RECORD_NOT_FOUND")
    void renew_recordNotFound() {
        when(borrowRecordMapper.selectById(9999L)).thenReturn(null);

        assertThatThrownBy(() -> renewService.renew(9999L))
                .isInstanceOf(BizException.class)
                .extracting(e -> ((BizException) e).getResultCode())
                .isEqualTo(ResultCode.LIB_RECORD_NOT_FOUND);
    }

    @Test
    @DisplayName("UC-03 已超期：抛 LIB_RENEW_NOT_ALLOWED")
    void renew_alreadyOverdue() {
        activeBorrowRecord.setDueTime(LocalDateTime.now().minusDays(1));
        when(borrowRecordMapper.selectById(9001L)).thenReturn(activeBorrowRecord);

        assertThatThrownBy(() -> renewService.renew(9001L))
                .isInstanceOf(BizException.class)
                .extracting(e -> ((BizException) e).getResultCode())
                .isEqualTo(ResultCode.LIB_RENEW_NOT_ALLOWED);
    }

    @Test
    @DisplayName("UC-03 已续借过一次：抛 LIB_RENEW_NOT_ALLOWED")
    void renew_alreadyRenewed() {
        activeBorrowRecord.setReturnTime(LocalDateTime.now().minusDays(3)); // 已续借标记
        when(borrowRecordMapper.selectById(9001L)).thenReturn(activeBorrowRecord);

        assertThatThrownBy(() -> renewService.renew(9001L))
                .isInstanceOf(BizException.class)
                .extracting(e -> ((BizException) e).getResultCode())
                .isEqualTo(ResultCode.LIB_RENEW_NOT_ALLOWED);
    }
}
