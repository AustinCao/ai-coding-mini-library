package com.mini.library.service;

import com.mini.library.domain.BookDO;
import com.mini.library.mapper.SearchMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SearchServiceMockTest {

    @Mock SearchMapper searchMapper;

    @InjectMocks SearchService searchService;

    @Test
    @DisplayName("UC-04 正常检索：返回分页结果")
    void search_happy() {
        BookDO book = new BookDO();
        book.setId(1001L);
        book.setTitle("Java 编程思想");

        when(searchMapper.countByKeyword("Java")).thenReturn(1);
        when(searchMapper.searchByKeyword("Java", 0, 10)).thenReturn(List.of(book));

        SearchService.SearchResult result = searchService.search("Java", 1, 10);

        assertThat(result.total()).isEqualTo(1);
        assertThat(result.items()).hasSize(1);
        assertThat(result.items().get(0).getTitle()).contains("Java");
    }

    @Test
    @DisplayName("UC-04 关键词为空：返回空列表，不查库")
    void search_emptyKeyword() {
        SearchService.SearchResult result = searchService.search("", 1, 10);

        assertThat(result.items()).isEmpty();
        assertThat(result.total()).isZero();
        verifyNoInteractions(searchMapper);
    }

    @Test
    @DisplayName("UC-04 size 超限（>50）：自动截断到 50")
    void search_sizeCapped() {
        when(searchMapper.countByKeyword("Java")).thenReturn(200);
        when(searchMapper.searchByKeyword(eq("Java"), anyInt(), eq(50))).thenReturn(List.of());

        SearchService.SearchResult result = searchService.search("Java", 1, 999);

        assertThat(result.size()).isEqualTo(50);
    }

    @Test
    @DisplayName("UC-04 检索无结果：返回 total=0")
    void search_noResult() {
        when(searchMapper.countByKeyword("不存在的书")).thenReturn(0);

        SearchService.SearchResult result = searchService.search("不存在的书", 1, 10);

        assertThat(result.total()).isZero();
        assertThat(result.items()).isEmpty();
        verify(searchMapper, never()).searchByKeyword(any(), anyInt(), anyInt());
    }
}
