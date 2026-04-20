package com.mini.library.controller;

import com.mini.library.common.Result;
import com.mini.library.service.SearchService;
import jakarta.validation.constraints.NotBlank;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** 图书检索接口（CASESPEC §4 UC-04）。 */
@RestController
@RequestMapping("/api")
@Validated
public class SearchController {

    private final SearchService searchService;

    public SearchController(SearchService searchService) {
        this.searchService = searchService;
    }

    /** GET /api/search?keyword=xxx&page=1&size=10 */
    @GetMapping("/search")
    public Result<SearchService.SearchResult> search(
            @RequestParam @NotBlank String keyword,
            @RequestParam(defaultValue = "1")  int page,
            @RequestParam(defaultValue = "10") int size) {
        return Result.ok(searchService.search(keyword, page, size));
    }
}
