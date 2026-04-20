package com.mini.library.service;

import com.mini.library.common.BizException;
import com.mini.library.common.ResultCode;
import com.mini.library.domain.BorrowRecordDO;
import com.mini.library.mapper.BookMapper;
import com.mini.library.mapper.BorrowRecordMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ReturnServiceMockTest {

    @Mock BorrowRecordMapper      borrowRecordMapper;
    @Mock BookMapper              bookMapper;
    @Mock ApplicationEventPublisher eventPublisher;

    @InjectMocks ReturnService returnService;

    private BorrowRecordDO activeBorrowRecord;

    @BeforeEach
    void setUp() {
        activeBorrowRecord = new BorrowRecordDO();
        activeBorrowRecord.setId(9001L);
        activeBorrowRecord.setBookId(1001L);
        activeBorrowRecord.setReaderId(2001L);
        activeBorrowRecord.setStatus("BORROWED");
        activeBorrowRecord.setBorrowTime(LocalDateTime.now().minusDays(10));
        activeBorrowRecord.setDueTime(LocalDateTime.now().plusDays(20));
    }

    @Test
    @DisplayName("UC-02 正常还书：status 置 RETURNED，库存 +1，发布事件")
    void returnBook_happy() {
        when(borrowRecordMapper.selectById(9001L)).thenReturn(activeBorrowRecord);
        when(borrowRecordMapper.updateStatus(eq(9001L), eq("RETURNED"), any())).thenReturn(1);
        when(bookMapper.incrAvailableCopies(1001L)).thenReturn(1);

        BorrowRecordDO result = returnService.returnBook(9001L);

        assertThat(result.getStatus()).isEqualTo("RETURNED");
        verify(bookMapper).incrAvailableCopies(1001L);
        verify(eventPublisher).publishEvent(any(ReturnService.ReturnedEvent.class));
    }

    @Test
    @DisplayName("UC-02 超期还书：status 置 OVERDUE，仍然归还库存")
    void returnBook_overdue() {
        activeBorrowRecord.setDueTime(LocalDateTime.now().minusDays(5));
        when(borrowRecordMapper.selectById(9001L)).thenReturn(activeBorrowRecord);
        when(borrowRecordMapper.updateStatus(eq(9001L), eq("OVERDUE"), any())).thenReturn(1);
        when(bookMapper.incrAvailableCopies(1001L)).thenReturn(1);

        BorrowRecordDO result = returnService.returnBook(9001L);

        assertThat(result.getStatus()).isEqualTo("OVERDUE");
        verify(bookMapper).incrAvailableCopies(1001L);
    }

    @Test
    @DisplayName("UC-02 记录不存在：抛 BizException LIB_RECORD_NOT_FOUND")
    void returnBook_recordNotFound() {
        when(borrowRecordMapper.selectById(9999L)).thenReturn(null);

        assertThatThrownBy(() -> returnService.returnBook(9999L))
                .isInstanceOf(BizException.class)
                .extracting(e -> ((BizException) e).getResultCode())
                .isEqualTo(ResultCode.LIB_RECORD_NOT_FOUND);
    }

    @Test
    @DisplayName("UC-02 重复还书：抛 BizException LIB_RECORD_ALREADY_RETURNED")
    void returnBook_alreadyReturned() {
        activeBorrowRecord.setStatus("RETURNED");
        when(borrowRecordMapper.selectById(9001L)).thenReturn(activeBorrowRecord);

        assertThatThrownBy(() -> returnService.returnBook(9001L))
                .isInstanceOf(BizException.class)
                .extracting(e -> ((BizException) e).getResultCode())
                .isEqualTo(ResultCode.LIB_RECORD_ALREADY_RETURNED);
    }
}
