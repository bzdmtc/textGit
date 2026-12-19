package com.example.smart_learning.search.controller;

import com.example.smart_learning.common.api.ApiResponse;
import com.example.smart_learning.search.dto.RebuildResult;
import com.example.smart_learning.search.dto.SeedResult;
import com.example.smart_learning.search.service.DemoSeedService;
import com.example.smart_learning.search.service.SearchIndexService;
import com.example.smart_learning.security.RequiresPriv;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
//后台接口：重建课程/院校索引、demo 造数（权限 `course/edit`、`university/edit`）
@RestController
@RequestMapping("/api/v1/admin/search")
public class SearchAdminController {

    private final SearchIndexService searchIndexService;
    private final DemoSeedService demoSeedService;

    public SearchAdminController(SearchIndexService searchIndexService,
                                 DemoSeedService demoSeedService) {
        this.searchIndexService = searchIndexService;
        this.demoSeedService = demoSeedService;
    }

    @PostMapping("/course/rebuild")
    @RequiresPriv(module = "course", method = "edit")
    public ApiResponse<RebuildResult> rebuildCourses() throws Exception {
        return ApiResponse.success(searchIndexService.rebuildCourses());
    }

    @PostMapping("/university/rebuild")
    @RequiresPriv(module = "university", method = "edit")
    public ApiResponse<RebuildResult> rebuildUniversities() throws Exception {
        return ApiResponse.success(searchIndexService.rebuildUniversities());
    }

    /**
     * 深分页实验造数。同步执行，1000 万条约需数分钟，建议用 curl 并设置长超时。
     */
    @PostMapping("/demo/seed")
    @RequiresPriv(module = "course", method = "edit")
    public ApiResponse<SeedResult> seedDemo(@RequestParam(defaultValue = "10000000") int count,
                                            @RequestParam(defaultValue = "4") int threads,
                                            @RequestParam(defaultValue = "5000") int batch) throws Exception {
        return ApiResponse.success(demoSeedService.seed(count, threads, batch));
    }
}
