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
 * 深分页实验：同一位置分别用 range / search_after / from+size 取数，对比耗时与限制。
 * 业务分页禁止 from+size 深翻，演示接口仅用于说明原因。
 */
@Service
public class DeepPageService {

    private final ElasticsearchClient client;
    private final SearchProperties props;

    public DeepPageService(ElasticsearchClient client, SearchProperties props) {
        this.client = client;
        this.props = props;
    }

    public DeepPageResult deepPage(long afterId, int size, String mode, String keyword) {
        long safeAfterId = Math.max(0, afterId);
        int safeSize = Math.min(Math.max(size, 1), 100);
        String safeMode = mode == null ? "range" : mode.trim().toLowerCase();
        String safeKeyword = keyword == null ? "" : keyword.trim();
        if (safeKeyword.length() > 200) {
            safeKeyword = safeKeyword.substring(0, 200);
        }
        long start = System.currentTimeMillis();

        try {
            String queryKeyword = safeKeyword;
            SearchResponse<DemoPageDocument> response = switch (safeMode) {
                case "range" -> rangeQuery(safeAfterId, safeSize, queryKeyword);
                case "search_after" -> searchAfterQuery(safeAfterId, safeSize, queryKeyword);
                case "from" -> fromQuery(safeAfterId, safeSize, queryKeyword);
                default -> throw new IllegalArgumentException("mode 只支持 range / search_after / from");
            };

            List<DemoPageDocument> items = response.hits().hits().stream()
                    .map(Hit::source)
                    .filter(java.util.Objects::nonNull)
                    .toList();
            long took = System.currentTimeMillis() - start;
            return new DeepPageResult(safeMode, safeKeyword, safeAfterId, safeSize, took,
                    noteOf(safeMode), items);
        } catch (Exception ex) {
            long took = System.currentTimeMillis() - start;
            return new DeepPageResult(safeMode, safeKeyword, safeAfterId, safeSize, took,
                    "查询失败：" + ex.getMessage(), List.of());
        }
    }

    /**
     * 有 q 时在标题/正文上做 multi_match 全文检索，再按 id 深翻页；
     * 没有 q 时保持原来的 match_all/range 对照实验行为。
     */
    private Query buildQuery(String keyword, long afterId, boolean idRange) {
        return Query.of(q -> q.bool(b -> {
            if (keyword == null || keyword.isBlank()) {
                b.must(m -> m.matchAll(ma -> ma));
            } else {
                b.must(m -> m.multiMatch(mm -> mm
                        .query(keyword)
                        .fields("title^2", "content")));
            }
            if (idRange) {
                b.filter(f -> f.range(r -> r.number(n -> n.field("id").gt((double) afterId))));
            }
            return b;
        }));
    }

    private SearchResponse<DemoPageDocument> rangeQuery(long afterId, int size, String keyword) throws Exception {
        return client.search(s -> s.index(props.getDemoIndex())
                        .query(buildQuery(keyword, afterId, true))
                        .sort(so -> so.field(f -> f.field("id").order(SortOrder.Asc)))
                        .size(size)
                        .trackTotalHits(TrackHits.of(t -> t.enabled(false))),
                DemoPageDocument.class);
    }

    private SearchResponse<DemoPageDocument> searchAfterQuery(long afterId, int size, String keyword) throws Exception {
        return client.search(s -> s.index(props.getDemoIndex())
                        .query(buildQuery(keyword, afterId, false))
                        .sort(so -> so.field(f -> f.field("id").order(SortOrder.Asc)))
                        .searchAfter(FieldValue.of(afterId))
                        .size(size)
                        .trackTotalHits(TrackHits.of(t -> t.enabled(false))),
                DemoPageDocument.class);
    }

    private SearchResponse<DemoPageDocument> fromQuery(long afterId, int size, String keyword) throws Exception {
        if (afterId > Integer.MAX_VALUE) {
            throw new IllegalArgumentException("from 超出 int 范围");
        }
        return client.search(s -> s.index(props.getDemoIndex())
                        .query(buildQuery(keyword, afterId, false))
                        .sort(so -> so.field(f -> f.field("id").order(SortOrder.Asc)))
                        .from((int) afterId)
                        .size(size)
                        .trackTotalHits(TrackHits.of(t -> t.enabled(false))),
                DemoPageDocument.class);
    }

    private String noteOf(String mode) {
        return switch (mode) {
            case "range" -> "按 id 范围定位，等价于第 N 条之后，耗时恒定；要求排序键可比较";
            case "search_after" -> "游标翻页，上一页最后一条的排序值作为下一页游标；不能随机跳页";
            case "from" -> "from+size 深翻页，默认受 max_result_window=10000 限制，调大后协调节点归并成本急剧上升";
            default -> "";
        };
    }
}
