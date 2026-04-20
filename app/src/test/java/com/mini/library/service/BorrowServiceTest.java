package com.mini.library.service;

import com.mini.library.common.BizException;
import com.mini.library.common.ResultCode;
import com.mini.library.domain.BorrowRecordDO;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.jdbc.Sql;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * BorrowService 集成测试（CASESPEC §4 UC-01 / GOOD-04）。
 *
 * 测试命名规约：<方法>_should_<期望结果>_when_<条件>
 */
@Tag("integration")   // 需要 Docker；默认 mvn test 跳过，用 mvn test -Pintegration 运行
@SpringBootTest
@Testcontainers
@ActiveProfiles("test")
@Sql(scripts = {"/schema.sql", "/seed.sql"},
     executionPhase = Sql.ExecutionPhase.BEFORE_TEST_METHOD)
class BorrowServiceTest {

    @Container
    static MySQLContainer<?> mysql = new MySQLContainer<>("mysql:8.0")
            .withDatabaseName("mini_library")
            .withUsername("root")
            .withPassword("root");

    static {
        // 让 Spring 数据源指向 Testcontainers 起的 MySQL
        System.setProperty("spring.datasource.url",      mysql.getJdbcUrl());
        System.setProperty("spring.datasource.username", mysql.getUsername());
        System.setProperty("spring.datasource.password", mysql.getPassword());
    }

    @Autowired
    private BorrowService borrowService;

    // ─── Happy path ──────────────────────────────────────────────────────────

    @Test
    @DisplayName("正常借书：ACTIVE 读者借有余量的书，生成 BORROWED 记录")
    void borrow_should_return_borrowed_record_when_reader_active_and_book_available() {
        // seed: readerId=2001(ACTIVE), bookId=1001(available=3)
        BorrowRecordDO record = borrowService.borrow(2001L, 1001L);

        assertThat(record.getId()).isNotNull();
        assertThat(record.getReaderId()).isEqualTo(2001L);
        assertThat(record.getBookId()).isEqualTo(1001L);
        assertThat(record.getStatus()).isEqualTo("BORROWED");
        assertThat(record.getDueTime()).isAfter(record.getBorrowTime());
    }

    // ─── 异常路径 ─────────────────────────────────────────────────────────────

    @Test
    @DisplayName("读者已冻结：抛 LIB_READER_NOT_ACTIVE")
    void borrow_should_throw_not_active_when_reader_frozen() {
        // seed: readerId=2002(FROZEN)
        assertThatThrownBy(() -> borrowService.borrow(2002L, 1001L))
                .isInstanceOf(BizException.class)
                .satisfies(ex -> assertThat(((BizException) ex).getResultCode())
                        .isEqualTo(ResultCode.LIB_READER_NOT_ACTIVE));
    }

    @Test
    @DisplayName("图书无余量：抛 LIB_BOOK_OUT_OF_STOCK")
    void borrow_should_throw_out_of_stock_when_no_copies_available() {
        // seed: bookId=1003(available=0)
        assertThatThrownBy(() -> borrowService.borrow(2001L, 1003L))
                .isInstanceOf(BizException.class)
                .satisfies(ex -> assertThat(((BizException) ex).getResultCode())
                        .isEqualTo(ResultCode.LIB_BOOK_OUT_OF_STOCK));
    }

    @Test
    @DisplayName("读者不存在：抛 LIB_READER_NOT_FOUND")
    void borrow_should_throw_not_found_when_reader_not_exist() {
        assertThatThrownBy(() -> borrowService.borrow(9999L, 1001L))
                .isInstanceOf(BizException.class)
                .satisfies(ex -> assertThat(((BizException) ex).getResultCode())
                        .isEqualTo(ResultCode.LIB_READER_NOT_FOUND));
    }
}
