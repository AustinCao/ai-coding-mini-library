/**
 * Shot: UC-01 借书 Service — 合规示例
 *
 * 用途：在 6 段 Context 模板的 ④ Shots 段引用，展示标准实现风格。
 * 关键示范点：
 *   - @Transactional 在 Service 方法上
 *   - 先校验业务规则，再执行写操作
 *   - CAS 方式原子扣减库存（SELECT 后再 UPDATE WHERE available_copies > 0）
 *   - 不在 Controller 或 Mapper 层写业务判断
 *   - 日志：warn 拒绝，info 成功
 *   - 不直接用 ResultCode.SUCCESS，而是 throw BizException(ResultCode.XXX)
 */

// ── Service 层（标准写法）──────────────────────────────────────────────────────

@Service
public class BorrowService {

    private static final Logger log = LoggerFactory.getLogger(BorrowService.class);
    private static final int DUE_DAYS = 30;

    private final ReaderMapper       readerMapper;
    private final BookMapper         bookMapper;
    private final BorrowRecordMapper borrowRecordMapper;

    // 构造注入（不用 @Autowired 字段注入）
    public BorrowService(ReaderMapper readerMapper,
                         BookMapper bookMapper,
                         BorrowRecordMapper borrowRecordMapper) { ... }

    @Transactional(rollbackFor = Exception.class)
    public BorrowRecordDO borrow(Long readerId, Long bookId) {
        // 1. 读者校验
        ReaderDO reader = readerMapper.selectById(readerId);
        if (reader == null)              throw new BizException(ResultCode.LIB_READER_NOT_FOUND);
        if (!"ACTIVE".equals(reader.getStatus())) {
            log.warn("借书拒绝：读者已冻结, readerId={}", readerId);
            throw new BizException(ResultCode.LIB_READER_NOT_ACTIVE);
        }

        // 2. 图书校验
        BookDO book = bookMapper.selectById(bookId);
        if (book == null)                throw new BizException(ResultCode.LIB_BOOK_NOT_FOUND);
        if (book.getAvailableCopies() <= 0) {
            log.warn("借书拒绝：库存不足, bookId={}", bookId);
            throw new BizException(ResultCode.LIB_BOOK_OUT_OF_STOCK);
        }

        // 3. 原子扣减库存（CAS）
        int affected = bookMapper.decrAvailableCopies(bookId);
        if (affected == 0) throw new BizException(ResultCode.LIB_BOOK_OUT_OF_STOCK);

        // 4. 写借阅记录
        LocalDateTime now = LocalDateTime.now();
        BorrowRecordDO record = new BorrowRecordDO();
        record.setBookId(bookId);
        record.setReaderId(readerId);
        record.setBorrowTime(now);
        record.setDueTime(now.plusDays(DUE_DAYS));
        record.setStatus("BORROWED");
        borrowRecordMapper.insert(record);

        log.info("借书成功: readerId={}, bookId={}, recordId={}", readerId, bookId, record.getId());
        return record;
    }
}

// ── Controller 层（标准写法）─────────────────────────────────────────────────

@RestController
@RequestMapping("/api")
@Validated
public class BorrowController {

    private final BorrowService borrowService;
    public BorrowController(BorrowService borrowService) { this.borrowService = borrowService; }

    @PostMapping("/borrow")
    public Result<BorrowRecordDO> borrow(@RequestParam @NotNull @Positive Long readerId,
                                         @RequestParam @NotNull @Positive Long bookId) {
        // Controller 只做参数校验 + 委托 Service；不写任何业务判断
        return Result.ok(borrowService.borrow(readerId, bookId));
    }
}
