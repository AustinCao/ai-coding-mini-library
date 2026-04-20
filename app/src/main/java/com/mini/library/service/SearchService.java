package com.mini.library.service;

import com.mini.library.domain.BookDO;
import com.mini.library.mapper.SearchMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

/**
 * 图书检索服务（对应 CASESPEC §4 UC-04）。
 *
 * 业务规则：
 *   - 按书名或 ISBN 模糊检索，支持分页
 *   - keyword 为空时返回空列表（防止全表扫描）
 *   - offset 上限保护：最大 10000（CASESPEC §5 约束 5）
 */
@Service
public class SearchService {

    private static final Logger log          = LoggerFactory.getLogger(SearchService.class);
    private static final int    MAX_OFFSET   = 10_000;
    private static final int    DEFAULT_SIZE = 10;
    private static final int    MAX_SIZE     = 50;

    private final SearchMapper searchMapper;

    public SearchService(SearchMapper searchMapper) {
        this.searchMapper = searchMapper;
    }

    /**
     * 按关键词分页检索（CASESPEC §4 UC-04）。
     *
     * @param keyword 搜索词（书名或 ISBN 模糊匹配）
     * @param page    页码（从 1 开始）
     * @param size    每页数量（1~50）
     * @return 检索结果
     */
    @Transactional(readOnly = true)
    public SearchResult search(String keyword, int page, int size) {
        if (!StringUtils.hasText(keyword)) {
            return SearchResult.empty();
        }

        // 入参保护
        int safeSize   = Math.max(1, Math.min(size, MAX_SIZE));
        int safePage   = Math.max(1, page);
        int offset     = Math.min((safePage - 1) * safeSize, MAX_OFFSET);

        int total = searchMapper.countByKeyword(keyword);
        if (total == 0) {
            return SearchResult.empty();
        }

        List<BookDO> books = searchMapper.searchByKeyword(keyword, offset, safeSize);
        log.info("检索: keyword={}, page={}, total={}", keyword, page, total);
        return new SearchResult(books, total, safePage, safeSize);
    }

    public record SearchResult(List<BookDO> items, int total, int page, int size) {
        static SearchResult empty() {
            return new SearchResult(List.of(), 0, 1, DEFAULT_SIZE);
        }
    }
}
