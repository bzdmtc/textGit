package com.example.smart_learning.search.controller;

import com.example.smart_learning.common.api.ApiResponse;
import com.example.smart_learning.search.dto.DeepPageResult;
import com.example.smart_learning.search.dto.SearchResultDto;
import com.example.smart_learning.search.dto.SuggestItemDto;
import com.example.smart_learning.search.service.DeepPageService;
import com.example.smart_learning.search.service.SearchService;
import com.example.smart_learning.search.service.SuggestService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/public/search")
public class PublicSearchController {

    private final SearchService searchService;
    private final SuggestService suggestService;
    private final DeepPageService deepPageService;

    public PublicSearchController(SearchService searchService,
                                  SuggestService suggestService,
                                  DeepPageService deepPageService) {
        this.searchService = searchService;
        this.suggestService = suggestService;
        this.deepPageService = deepPageService;
    }

    /**
     * @param type all / course / university
     */
    @GetMapping
    public ApiResponse<SearchResultDto> search(@RequestParam(name = "q", required = false) String q,
                                               @RequestParam(defaultValue = "all") String type,
                                               @RequestParam(defaultValue = "1") int page,
                                               @RequestParam(defaultValue = "10") int size,
                                               @RequestParam(defaultValue = "false") boolean semantic) {
        return ApiResponse.success(searchService.search(q, type, page, size, semantic));
    }

    @GetMapping("/suggest")
    public ApiResponse<List<SuggestItemDto>> suggest(@RequestParam(name = "q", required = false) String q,
                                                     @RequestParam(defaultValue = "all") String type,
                                                     @RequestParam(defaultValue = "8") int size) {
        return ApiResponse.success(suggestService.suggest(q, type, size));
    }

    /**
     * 深分页实验接口：mode=range / search_after / from；q 非空时先做标题/正文全文检索。
     */
    @GetMapping("/demo/deep-page")
    public ApiResponse<DeepPageResult> deepPage(@RequestParam(defaultValue = "4100000") long afterId,
                                                @RequestParam(defaultValue = "10") int size,
                                                @RequestParam(defaultValue = "range") String mode,
                                                @RequestParam(name = "q", required = false) String q) {
        return ApiResponse.success(deepPageService.deepPage(afterId, size, mode, q));
    }
}
