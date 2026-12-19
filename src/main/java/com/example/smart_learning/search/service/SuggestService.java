package com.example.smart_learning.search.service;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch._types.query_dsl.TextQueryType;
import co.elastic.clients.elasticsearch.core.SearchResponse;
import co.elastic.clients.elasticsearch.core.search.Hit;
import com.example.smart_learning.search.config.SearchProperties;
import com.example.smart_learning.search.document.CourseDocument;
import com.example.smart_learning.search.document.UniversityDocument;
import com.example.smart_learning.search.dto.SuggestItemDto;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 搜索联想：基于 title 的 phrase_prefix + 拼音字段。
 * 联想接口 QPS 高，任何异常都静默返回空列表，不能拖垮主搜索流程。
 */
//搜索联想：`phrase_prefix` + 拼音
@Service
public class SuggestService {

    private static final Logger log = LoggerFactory.getLogger(SuggestService.class);

    private final ElasticsearchClient client;
    private final SearchProperties props;

    public SuggestService(ElasticsearchClient client, SearchProperties props) {
        this.client = client;
        this.props = props;
    }

    public List<SuggestItemDto> suggest(String rawQuery, String rawType, int size) {
        String prefix = rawQuery == null ? "" : rawQuery.trim();
        if (prefix.isEmpty()) {
            return List.of();
        }
        String type = rawType == null ? "all" : rawType.trim().toLowerCase();
        int safeSize = Math.min(Math.max(size, 1), 10);

        Map<String, SuggestItemDto> merged = new LinkedHashMap<>();
        try {
            if (type.equals("course") || type.equals("all")) {
                for (SuggestItemDto item : courseSuggest(prefix, safeSize)) {
                    merged.putIfAbsent(item.type() + ":" + item.id(), item);
                }
            }
            if (type.equals("university") || type.equals("all")) {
                for (SuggestItemDto item : universitySuggest(prefix, safeSize)) {
                    merged.putIfAbsent(item.type() + ":" + item.id(), item);
                }
            }
        } catch (Exception ex) {
            log.warn("suggest failed, prefix={}, type={}", prefix, type, ex);
            return List.of();
        }
        return merged.values().stream().limit(safeSize).toList();
    }

    private List<SuggestItemDto> courseSuggest(String prefix, int size) throws Exception {
        SearchResponse<CourseDocument> response = client.search(s -> s
                        .index(props.getCourseAlias())
                        .query(q -> q.bool(b -> b
                                .must(m -> m.multiMatch(mm -> mm
                                        .query(prefix)
                                        .fields("title^3", "title.pinyin^2", "subtitle")
                                        .type(TextQueryType.PhrasePrefix)))
                                .filter(f -> f.term(t -> t.field("status").value("PUBLISHED")))))
                        .size(size)
                        .trackTotalHits(t -> t.enabled(false))
                        .source(src -> src.filter(f -> f.includes("id", "title", "type"))),
                CourseDocument.class);

        List<SuggestItemDto> items = new ArrayList<>();
        for (Hit<CourseDocument> hit : response.hits().hits()) {
            CourseDocument doc = hit.source();
            if (doc != null && doc.getTitle() != null) {
                items.add(new SuggestItemDto("course", doc.getId(), doc.getTitle()));
            }
        }
        return items;
    }

    private List<SuggestItemDto> universitySuggest(String prefix, int size) throws Exception {
        SearchResponse<UniversityDocument> response = client.search(s -> s
                        .index(props.getUniversityAlias())
                        .query(q -> q.bool(b -> b
                                .must(m -> m.multiMatch(mm -> mm
                                        .query(prefix)
                                        .fields("name^3", "name.pinyin^2")
                                        .type(TextQueryType.PhrasePrefix)))
                                .filter(f -> f.term(t -> t.field("status").value("ACTIVE")))))
                        .size(size)
                        .trackTotalHits(t -> t.enabled(false))
                        .source(src -> src.filter(f -> f.includes("id", "name", "type"))),
                UniversityDocument.class);

        List<SuggestItemDto> items = new ArrayList<>();
        for (Hit<UniversityDocument> hit : response.hits().hits()) {
            UniversityDocument doc = hit.source();
            if (doc != null && doc.getName() != null) {
                items.add(new SuggestItemDto("university", doc.getId(), doc.getName()));
            }
        }
        return items;
    }
}
