package com.example.smart_learning.search.service;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch._types.FieldValue;
import co.elastic.clients.elasticsearch._types.SortOrder;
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

    public DeepPageResult deepPage(long afterId, int size, String mode) {
        long safeAfterId = Math.max(0, afterId);
        int safeSize = Math.min(Math.max(size, 1), 100);
        String safeMode = mode == null ? "range" : mode.trim().toLowerCase();
        long start = System.currentTimeMillis();

        try {
            SearchResponse<DemoPageDocument> response = switch (safeMode) {
                case "range" -> rangeQuery(safeAfterId, safeSize);
                case "search_after" -> searchAfterQuery(safeAfterId, safeSize);
                case "from" -> fromQuery(safeAfterId, safeSize);
                default -> throw new IllegalArgumentException("mode 只支持 range / search_after / from");
            };

            List<DemoPageDocument> items = response.hits().hits().stream()
                    .map(Hit::source)
                    .filter(java.util.Objects::nonNull)
                    .toList();
            long took = System.currentTimeMillis() - start;
            return new DeepPageResult(safeMode, safeAfterId, safeSize, took, noteOf(safeMode), items);
        } catch (Exception ex) {
            long took = System.currentTimeMillis() - start;
            return new DeepPageResult(safeMode, safeAfterId, safeSize, took,
                    "查询失败：" + ex.getMessage(), List.of());
        }
    }

    private SearchResponse<DemoPageDocument> rangeQuery(long afterId, int size) throws Exception {
        return client.search(s -> s.index(props.getDemoIndex())
                        .query(q -> q.range(r -> r.number(n -> n.field("id").gt((double) afterId))))
                        .sort(so -> so.field(f -> f.field("id").order(SortOrder.Asc)))
                        .size(size)
                        .trackTotalHits(TrackHits.of(t -> t.enabled(false))),
                DemoPageDocument.class);
    }

    private SearchResponse<DemoPageDocument> searchAfterQuery(long afterId, int size) throws Exception {
        return client.search(s -> s.index(props.getDemoIndex())
                        .query(q -> q.matchAll(m -> m))
                        .sort(so -> so.field(f -> f.field("id").order(SortOrder.Asc)))
                        .searchAfter(FieldValue.of(afterId))
                        .size(size)
                        .trackTotalHits(TrackHits.of(t -> t.enabled(false))),
                DemoPageDocument.class);
    }

    private SearchResponse<DemoPageDocument> fromQuery(long afterId, int size) throws Exception {
        if (afterId > Integer.MAX_VALUE) {
            throw new IllegalArgumentException("from 超出 int 范围");
        }
        return client.search(s -> s.index(props.getDemoIndex())
                        .query(q -> q.matchAll(m -> m))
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
