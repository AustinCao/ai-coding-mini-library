package com.mini.library.service;

import com.mini.library.common.BizException;
import com.mini.library.common.ResultCode;
import com.mini.library.domain.BookDO;
import com.mini.library.domain.BorrowRecordDO;
import com.mini.library.domain.ReaderDO;
import com.mini.library.mapper.BookMapper;
import com.mini.library.mapper.BorrowRecordMapper;
import com.mini.library.mapper.ReaderMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;

/**
 * BorrowService 纯 Mockito 单测（无需 Docker / MySQL）。
 * 测试命名规约：<方法>_should_<期望结果>_when_<条件>
 *
 * 对应 CASESPEC §4 UC-01 / GOOD-04
 */
@ExtendWith(MockitoExtension.class)
class BorrowServiceMockTest {

    @Mock private ReaderMapper       readerMapper;
    @Mock private BookMapper         bookMapper;
    @Mock private BorrowRecordMapper borrowRecordMapper;

    @InjectMocks
    private BorrowService borrowService;

    private ReaderDO activeReader;
    private ReaderDO frozenReader;
    private BookDO   availableBook;
    private BookDO   emptyBook;

    @BeforeEach
    void setUp() {
        // seed 数据与 CASESPEC §8 一致
        activeReader = new ReaderDO();
        activeReader.setId(2001L);
        activeReader.setStatus("ACTIVE");

        frozenReader = new ReaderDO();
        frozenReader.setId(2002L);
        frozenReader.setStatus("FROZEN");

        availableBook = new BookDO();
        availableBook.setId(1001L);
        availableBook.setAvailableCopies(3);
        availableBook.setStatus("ON_SHELF");

        emptyBook = new BookDO();
        emptyBook.setId(1003L);
        emptyBook.setAvailableCopies(0);
        emptyBook.setStatus("ON_SHELF");
    }

    // ─── Happy path ──────────────────────────────────────────────────────────

    @Test
    @DisplayName("正常借书：ACTIVE 读者借有余量的书，生成 BORROWED 记录")
    void borrow_should_return_borrowed_record_when_reader_active_and_book_available() {
        when(readerMapper.selectById(2001L)).thenReturn(activeReader);
        when(bookMapper.selectById(1001L)).thenReturn(availableBook);
        when(bookMapper.decrAvailableCopies(1001L)).thenReturn(1);
        when(borrowRecordMapper.insert(any())).thenAnswer(inv -> {
            BorrowRecordDO r = inv.getArgument(0);
            r.setId(100L);
            return 1;
        });

        BorrowRecordDO result = borrowService.borrow(2001L, 1001L);

        assertThat(result.getId()).isEqualTo(100L);
        assertThat(result.getReaderId()).isEqualTo(2001L);
        assertThat(result.getBookId()).isEqualTo(1001L);
        assertThat(result.getStatus()).isEqualTo("BORROWED");
        assertThat(result.getDueTime()).isAfter(result.getBorrowTime());
    }

    // ─── 异常路径 ─────────────────────────────────────────────────────────────

    @Test
    @DisplayName("读者已冻结：抛 LIB_READER_NOT_ACTIVE")
    void borrow_should_throw_not_active_when_reader_frozen() {
        when(readerMapper.selectById(2002L)).thenReturn(frozenReader);

        assertThatThrownBy(() -> borrowService.borrow(2002L, 1001L))
                .isInstanceOf(BizException.class)
                .satisfies(ex -> assertThat(((BizException) ex).getResultCode())
                        .isEqualTo(ResultCode.LIB_READER_NOT_ACTIVE));
    }

    @Test
    @DisplayName("图书无余量：抛 LIB_BOOK_OUT_OF_STOCK")
    void borrow_should_throw_out_of_stock_when_no_copies_available() {
        when(readerMapper.selectById(2001L)).thenReturn(activeReader);
        when(bookMapper.selectById(1003L)).thenReturn(emptyBook);

        assertThatThrownBy(() -> borrowService.borrow(2001L, 1003L))
                .isInstanceOf(BizException.class)
                .satisfies(ex -> assertThat(((BizException) ex).getResultCode())
                        .isEqualTo(ResultCode.LIB_BOOK_OUT_OF_STOCK));
    }

    @Test
    @DisplayName("读者不存在：抛 LIB_READER_NOT_FOUND")
    void borrow_should_throw_not_found_when_reader_not_exist() {
        when(readerMapper.selectById(9999L)).thenReturn(null);

        assertThatThrownBy(() -> borrowService.borrow(9999L, 1001L))
                .isInstanceOf(BizException.class)
                .satisfies(ex -> assertThat(((BizException) ex).getResultCode())
                        .isEqualTo(ResultCode.LIB_READER_NOT_FOUND));
    }

    @Test
    @DisplayName("并发库存耗尽（CAS 失败）：抛 LIB_BOOK_OUT_OF_STOCK")
    void borrow_should_throw_out_of_stock_when_cas_fails() {
        when(readerMapper.selectById(2001L)).thenReturn(activeReader);
        when(bookMapper.selectById(1001L)).thenReturn(availableBook);
        when(bookMapper.decrAvailableCopies(1001L)).thenReturn(0);  // CAS 失败

        assertThatThrownBy(() -> borrowService.borrow(2001L, 1001L))
                .isInstanceOf(BizException.class)
                .satisfies(ex -> assertThat(((BizException) ex).getResultCode())
                        .isEqualTo(ResultCode.LIB_BOOK_OUT_OF_STOCK));
    }
}
