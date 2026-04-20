package com.mini.library.gen1.borrow;

import com.mini.library.domain.BookDO;
import com.mini.library.domain.BorrowRecordDO;
import com.mini.library.mapper.BookMapper;
import com.mini.library.mapper.BorrowRecordMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * ⚠️ gen1：Prompt Only 产出。违规示例，请勿复用。
 *
 * 违规点：
 *   - ❌ BAD-01：Controller 直接调 Mapper，跳过 Service（§5 约束 1）
 *   - ❌ BAD-02：返回裸 Map，无 Result<T> 统一包装（§5 约束 3）
 *   - ❌ BAD-03：try-catch 吞 Exception，printStackTrace（§5 约束 4）
 *   - ❌ 无 @Transactional：两条写 SQL 并发下会超卖（§5 约束 5）
 *   - ❌ 字段注入 @Autowired（阿里规范禁用字段注入）
 *   - ❌ 常量 30 天硬编码（第十四章陷阱 2）
 *   - ❌ 日志 + 拼串，且关键异常只打 info（§5 约束 4）
 */
@RestController
@RequestMapping("/api")
public class BorrowController {

    private static final Logger log = LoggerFactory.getLogger(BorrowController.class);

    // ❌ 字段注入（阿里规范禁）
    @Autowired
    private BookMapper bookMapper;

    @Autowired
    private BorrowRecordMapper borrowRecordMapper;

    @PostMapping("/borrow")
    public Map<String, Object> borrow(@RequestParam Long readerId,
                                      @RequestParam Long bookId) {  // ❌ 入参无校验
        Map<String, Object> result = new HashMap<>();               // ❌ BAD-02 裸 Map
        try {                                                       // ❌ BAD-03 吞异常
            // ❌ BAD-01：Controller 直接查 Mapper
            BookDO book = bookMapper.selectById(bookId);
            if (book == null || book.getAvailableCopies() <= 0) {
                result.put("success", false);
                result.put("message", "book not available");        // ❌ 无错误码枚举
                return result;
            }

            // ❌ 无 @Transactional：下面两条写 SQL 不在一个事务里
            bookMapper.decrAvailableCopies(bookId);                 // 先扣库存

            BorrowRecordDO record = new BorrowRecordDO();
            record.setBookId(bookId);
            record.setReaderId(readerId);
            record.setBorrowTime(LocalDateTime.now());
            record.setDueTime(LocalDateTime.now().plusDays(30));    // ❌ 硬编码 30
            record.setStatus("BORROWED");
            borrowRecordMapper.insert(record);                      // 再写记录（如果这里抛异常，库存已扣却没记录）

            // ❌ 日志用 + 拼串；且连读者状态都没查（丢了 UC-01 的 ACTIVE 校验）
            log.info("借书成功: readerId=" + readerId + ", bookId=" + bookId);

            result.put("success", true);
            result.put("data", record);
            return result;
        } catch (Exception e) {
            e.printStackTrace();                                    // ❌ BAD-03
            result.put("success", false);
            result.put("message", e.getMessage());
            return result;                                          // 返回 200 但 success=false，HTTP 语义混乱
        }
    }
}
