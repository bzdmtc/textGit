package com.example.smart_learning.search.service;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch._types.FieldValue;
import co.elastic.clients.elasticsearch._types.SortOrder;
import co.elastic.clients.elasticsearch._types.query_dsl.Query;
import co.elastic.clients.elasticsearch.core.SearchResponse;
import co.elastic.clients.elasticsearch.core.search.Hit;
import co.elastic.clients.elasticsearch.core.search.TrackHits;
import com.example.smart_learning.search.config.SearchProperties;
import com.example.smart_learning.search.document.DemoPageDocument;
import com.example.smart_learning.search.dto.DeepPageResult;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 深分页实验：仅使用 search_after 游标翻页，按 id 升序取 afterId 之后的 size 条。
 * 业务分页禁止 from+size 深翻，演示接口仅用于说明深分页的正确做法。
 */

//深分页实验：仅 `search_after` 游标翻页
@Service
public class DeepPageService {

    private final ElasticsearchClient client;
    private final SearchProperties props;

    public DeepPageService(ElasticsearchClient client, SearchProperties props) {
        this.client = client;
        this.props = props;
    }

    public DeepPageResult deepPage(long afterId, int size, String keyword) {
        long safeAfterId = Math.max(0, afterId);
        int safeSize = Math.min(Math.max(size, 1), 100);
        String safeKeyword = keyword == null ? "" : keyword.trim();
        if (safeKeyword.length() > 200) {
            safeKeyword = safeKeyword.substring(0, 200);
        }
        long start = System.currentTimeMillis();

        try {
            SearchResponse<DemoPageDocument> response = searchAfterQuery(safeAfterId, safeSize, safeKeyword);
            List<DemoPageDocument> items = response.hits().hits().stream()
                    .map(Hit::source)
                    .filter(java.util.Objects::nonNull)
                    .toList();
            long took = System.currentTimeMillis() - start;
            return new DeepPageResult("search_after", safeKeyword, safeAfterId, safeSize, took,
                    noteOf(), items);
        } catch (Exception ex) {
            long took = System.currentTimeMillis() - start;
            return new DeepPageResult("search_after", safeKeyword, safeAfterId, safeSize, took,
                    "查询失败：" + ex.getMessage(), List.of());
        }
    }

    /**
     * 有 q 时在标题/正文上做 multi_match 全文检索，再按 id 深翻页；
     * 没有 q 时退化为 match_all 的纯游标翻页。
     */
    private Query buildQuery(String keyword) {
        return Query.of(q -> q.bool(b -> {
            if (keyword == null || keyword.isBlank()) {
                b.must(m -> m.matchAll(ma -> ma));
            } else {
                b.must(m -> m.multiMatch(mm -> mm
                        .query(keyword)
                        .fields("title^2", "content")));
            }
            return b;
        }));
    }

    /**
     * 游标翻页：按 id 升序排序，以上一页最后一条的排序值（这里直接传 afterId）作为 search_after 游标。
     */
    private SearchResponse<DemoPageDocument> searchAfterQuery(long afterId, int size, String keyword) throws Exception {
        return client.search(s -> s.index(props.getDemoIndex())
                        .query(buildQuery(keyword))
                        .sort(so -> so.field(f -> f.field("id").order(SortOrder.Asc)))
                        .searchAfter(FieldValue.of(afterId))
                        .size(size)
                        .trackTotalHits(TrackHits.of(t -> t.enabled(false))),
                DemoPageDocument.class);
    }

    private String noteOf() {
        return "游标翻页，上一页最后一条的排序值作为下一页游标；每页开销恒定，不能随机跳页";
    }
}
