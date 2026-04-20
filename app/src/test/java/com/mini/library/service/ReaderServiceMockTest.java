package com.mini.library.service;

import com.mini.library.config.RuleConfig;
import com.mini.library.domain.FreezeAuditLog;
import com.mini.library.domain.ReaderDO;
import com.mini.library.mapper.BorrowRecordMapper;
import com.mini.library.mapper.FreezeAuditLogMapper;
import com.mini.library.mapper.ReaderMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.mockito.junit.jupiter.MockitoSettings;
import org.mockito.quality.Strictness;

import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@MockitoSettings(strictness = Strictness.LENIENT)
class ReaderServiceMockTest {

    @Mock ReaderMapper         readerMapper;
    @Mock BorrowRecordMapper   borrowRecordMapper;
    @Mock FreezeAuditLogMapper freezeAuditLogMapper;
    @Mock RuleConfig           ruleConfig;

    @InjectMocks ReaderService readerService;

    private ReaderDO activeReader;

    @BeforeEach
    void setUp() {
        activeReader = new ReaderDO();
        activeReader.setId(2001L);
        activeReader.setStatus("ACTIVE");

        when(ruleConfig.getOverdueDays()).thenReturn(30);
        when(ruleConfig.getFreezeThreshold()).thenReturn(3);
    }

    @Test
    @DisplayName("UC-05 超期记录 >= 阈值：冻结读者并写审计日志")
    void freeze_triggered() {
        when(readerMapper.selectById(2001L)).thenReturn(activeReader);
        when(borrowRecordMapper.countOverdue(2001L, 30)).thenReturn(3);

        readerService.freezeIfOverdue(2001L);

        verify(readerMapper).updateStatus(2001L, "FROZEN");
        verify(freezeAuditLogMapper).insert(any(FreezeAuditLog.class));
    }

    @Test
    @DisplayName("UC-05 超期记录 < 阈值：不冻结")
    void freeze_notTriggered() {
        when(readerMapper.selectById(2001L)).thenReturn(activeReader);
        when(borrowRecordMapper.countOverdue(2001L, 30)).thenReturn(2);

        readerService.freezeIfOverdue(2001L);

        verify(readerMapper, never()).updateStatus(anyLong(), anyString());
        verify(freezeAuditLogMapper, never()).insert(any());
    }

    @Test
    @DisplayName("UC-05 读者已冻结：跳过，不重复写日志")
    void freeze_alreadyFrozen() {
        activeReader.setStatus("FROZEN");
        when(readerMapper.selectById(2001L)).thenReturn(activeReader);

        readerService.freezeIfOverdue(2001L);

        verify(borrowRecordMapper, never()).countOverdue(anyLong(), anyInt());
        verify(freezeAuditLogMapper, never()).insert(any());
    }

    @Test
    @DisplayName("UC-05 读者不存在：静默返回，不抛异常")
    void freeze_readerNotFound() {
        when(readerMapper.selectById(9999L)).thenReturn(null);

        readerService.freezeIfOverdue(9999L);

        verify(borrowRecordMapper, never()).countOverdue(anyLong(), anyInt());
    }
}
