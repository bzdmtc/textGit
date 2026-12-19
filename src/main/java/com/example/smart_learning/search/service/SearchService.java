package com.example.smart_learning.search.service;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch.core.SearchResponse;
import co.elastic.clients.elasticsearch.core.search.HighlightField;
import co.elastic.clients.elasticsearch.core.search.Hit;
import co.elastic.clients.elasticsearch._types.SortOrder;
import co.elastic.clients.elasticsearch._types.query_dsl.TextQueryType;
import co.elastic.clients.util.NamedValue;
import com.example.smart_learning.common.error.BusinessException;
import com.example.smart_learning.common.error.ErrorCode;
import com.example.smart_learning.search.config.SearchProperties;
import com.example.smart_learning.search.document.CourseDocument;
import com.example.smart_learning.search.document.UniversityDocument;
import com.example.smart_learning.search.dto.CorrectionDto;
import com.example.smart_learning.search.dto.SearchItemDto;
import com.example.smart_learning.search.dto.SearchResultDto;
import org.jsoup.Jsoup;
import org.jsoup.safety.Safelist;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
//搜索主逻辑：BM25、字段权重、跨类型混排、拼音纠错、高亮、kNN 语义搜索、分页窗口限制
/**
 * 课程/院校统一搜索入口。
 * 当前能力：BM25 全文检索 + IK 中文分词 + 高亮 + 状态过滤 + 拼音纠错 + 语义 kNN。
 * 深分页实验入口在 DeepPageService。
 */
@Service
public class SearchService {

    private static final Logger log = LoggerFactory.getLogger(SearchService.class);
    private static final int MAX_DEEP_PAGE = 10_000;
    private static final int MAX_CROSS_TYPE_WINDOW = 1_000;
    /** 跨类型混排时的类型权重：课程是主业务，同等相关度下优先于院校。 */
    private static final double COURSE_TYPE_WEIGHT = 1.0D;
    private static final double UNIVERSITY_TYPE_WEIGHT = 0.9D;
    /** 关键词直接出现在标题/名称中时额外加权，避免仅简介提及的结果挤掉真正的目标。 */
    private static final double COURSE_TITLE_HIT_BOOST = 1.1D;
    private static final double UNIVERSITY_NAME_HIT_BOOST = 1.4D;
    /**
     * 拼音纠错候选与输入的最小字面重合度。
     * 拼音分词会保留首字母 token（k、y 等），仅靠单个字母命中就能召回无关标题；
     * 同音错字通常只差一两个字，重合度不应低于 50%，低于该值的候选直接丢弃。
     */
    private static final double MIN_CORRECTION_COVERAGE = 0.5D;
    private static final String HIGHLIGHT_PRE = "<em class=\"hl\">";
    private static final String HIGHLIGHT_POST = "</em>";

    private final ElasticsearchClient client;
    private final SearchProperties props;
    private final EmbeddingService embeddingService;

    public SearchService(ElasticsearchClient client, SearchProperties props,
                         EmbeddingService embeddingService) {
        this.client = client;
        this.props = props;
        this.embeddingService = embeddingService;
    }

    public SearchResultDto search(String rawQuery, String rawType, int page, int size, boolean semantic) {
        long start = System.currentTimeMillis();
        String keyword = rawQuery == null ? "" : rawQuery.trim();
        String type = rawType == null ? "all" : rawType.trim().toLowerCase();
        int safePage = Math.max(1, page);
        int safeSize = Math.min(Math.max(1, size), 50);

        if (keyword.isEmpty()) {
            return new SearchResultDto(0, 0, safePage, safeSize, false, null, List.of());
        }
        if (!List.of("all", "course", "university").contains(type)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "不支持的搜索类型：" + rawType);
        }

        int from = (safePage - 1) * safeSize;
        if (from + safeSize > MAX_DEEP_PAGE) {
            throw new BusinessException(ErrorCode.BAD_REQUEST,
                    "搜索结果最多查看前 " + MAX_DEEP_PAGE + " 条，请使用更精确的关键词");
        }

        try {
            List<SearchItemDto> items = new ArrayList<>();
            List<SearchItemDto> courseItems = List.of();
            List<SearchItemDto> universityItems = List.of();
            long total = 0;
            List<Float> queryVector = semantic && (from + safeSize <= 1000)
                    ? embeddingService.embed(keyword)
                    : null;

            if (type.equals("course") || type.equals("all")) {
                int fetch = type.equals("all") ? Math.min(from + safeSize, MAX_CROSS_TYPE_WINDOW) : safeSize;
                int offset = type.equals("all") ? 0 : from;
                SearchResponse<CourseDocument> response = queryVector != null
                        ? searchCoursesKnn(queryVector, offset, fetch)
                        : searchCourses(keyword, offset, fetch);
                courseItems = toCourseItems(response);
                items.addAll(courseItems);
                total += response.hits().total() == null ? 0 : response.hits().total().value();
            }
            if (type.equals("university") || type.equals("all")) {
                int fetch = type.equals("all") ? Math.min(from + safeSize, MAX_CROSS_TYPE_WINDOW) : safeSize;
                int offset = type.equals("all") ? 0 : from;
                SearchResponse<UniversityDocument> response = queryVector != null
                        ? searchUniversitiesKnn(queryVector, offset, fetch)
                        : searchUniversities(keyword, offset, fetch);
                universityItems = toUniversityItems(response);
                items.addAll(universityItems);
                total += response.hits().total() == null ? 0 : response.hits().total().value();
            }

            if (type.equals("all")) {
                if (from + safeSize > MAX_CROSS_TYPE_WINDOW) {
                    throw new BusinessException(ErrorCode.BAD_REQUEST,
                            "跨类型搜索最多查看前 " + MAX_CROSS_TYPE_WINDOW + " 条，请切换到课程或院校分类");
                }
                if (queryVector != null) {
                    // 语义检索的余弦分数在同一向量空间内可直接比较，无需归一化和类型权重
                    items.sort(Comparator.comparingDouble(SearchItemDto::score).reversed());
                } else {
                    double courseMax = courseItems.stream().mapToDouble(SearchItemDto::score).max().orElse(0D);
                    double universityMax = universityItems.stream().mapToDouble(SearchItemDto::score).max().orElse(0D);
                    items.sort(Comparator
                            .comparingDouble((SearchItemDto item) ->
                                    crossTypeScore(item, keyword, courseMax, universityMax))
                            .reversed());
                }
                int end = Math.min(items.size(), from + safeSize);
                items = from >= items.size() ? List.of() : new ArrayList<>(items.subList(from, end));
            }

            // 标题/名称已字面命中时说明输入正确，不再给拼音纠错提示
            CorrectionDto correction = hasLiteralTitleHit(courseItems, universityItems, keyword)
                    ? null
                    : pinyinCorrection(keyword, type);
            return new SearchResultDto(total, (int) (System.currentTimeMillis() - start),
                    safePage, safeSize, false, correction, items);
        } catch (BusinessException ex) {
            throw ex;
        } catch (Exception ex) {
            log.warn("search failed, query={}, type={}", keyword, type, ex);
            return new SearchResultDto(0, (int) (System.currentTimeMillis() - start),
                    safePage, safeSize, true, null, List.of());
        }
    }

    /**
     * 课程与院校属于两个独立索引，BM25 分数各自计算 IDF，不能直接比较。
     * 例如“考研”在课程索引中是高频词（IDF 低），在院校索引中只出现在简介里（IDF 高），
     * 直接比较会让院校排到课程前面。这里先按各类型内的最高分归一化，
     * 再乘以类型权重，使跨类型排序只反映相对相关度。
     * <p>
     * 另外，关键词直接命中课程标题或院校名称时额外加权：搜“北京大学”时，
     * 简介里提到该校的课程不应排在“北京大学”本身前面。
     */
    private double crossTypeScore(SearchItemDto item, String keyword, double courseMax, double universityMax) {
        boolean titleHit = item.title() != null
                && item.title().toLowerCase(java.util.Locale.ROOT)
                        .contains(keyword.toLowerCase(java.util.Locale.ROOT));
        if ("course".equals(item.type())) {
            double base = courseMax <= 0 ? 0D : item.score() / courseMax;
            return base * COURSE_TYPE_WEIGHT * (titleHit ? COURSE_TITLE_HIT_BOOST : 1.0D);
        }
        double base = universityMax <= 0 ? 0D : item.score() / universityMax;
        return base * UNIVERSITY_TYPE_WEIGHT * (titleHit ? UNIVERSITY_NAME_HIT_BOOST : 1.0D);
    }

    /**
     * 关键词是否已直接出现在某条课程标题或院校名称中。
     * 拼音分词会产生大量单字母 token，容易把“北京大学”这类正确输入误判为同音错字，
     * 因此只要存在字面命中，就跳过拼音纠错。
     */
    private boolean hasLiteralTitleHit(List<SearchItemDto> courseItems,
                                       List<SearchItemDto> universityItems, String keyword) {
        String lower = keyword.toLowerCase(java.util.Locale.ROOT);
        return java.util.stream.Stream.concat(courseItems.stream(), universityItems.stream())
                .map(SearchItemDto::title)
                .filter(java.util.Objects::nonNull)
                .anyMatch(title -> title.toLowerCase(java.util.Locale.ROOT).contains(lower));
    }

    /**
     * 拼音/同音错字的纠正提示：只查拼音字段，命中率至少 70% 才认为发生了同音改写。
     * 不能仅因“结果标题不含原查询”就提示，否则“双写验证”这类无匹配查询会误报。
     */
    private CorrectionDto pinyinCorrection(String keyword, String type) {
        if (!containsCjk(keyword)) {
            return null;
        }
        CorrectionDto course = type.equals("course") || type.equals("all")
                ? plausibleCorrection(keyword, pinyinCorrectionOfCourse(keyword))
                : null;
        CorrectionDto university = type.equals("university") || type.equals("all")
                ? plausibleCorrection(keyword, pinyinCorrectionOfUniversity(keyword))
                : null;
        if (course == null) {
            return university;
        }
        if (university == null) {
            return course;
        }
        // 两类都命中时选与输入字符重合度更高的候选：
        // “北就大学”应纠正为“北京大学”，而不是拼音 token 噪声命中的课程名。
        return charCoverage(keyword, university.corrected()) >= charCoverage(keyword, course.corrected())
                ? university
                : course;
    }

    /**
     * 丢弃字面重合度过低的纠错候选。
     * 例如搜“考研”时拼音 token “y” 可能命中“哈尔滨工业大学”，
     * 但两者没有一个汉字相同，不应作为纠错建议。
     */
    private CorrectionDto plausibleCorrection(String keyword, CorrectionDto correction) {
        if (correction == null) {
            return null;
        }
        return charCoverage(keyword, correction.corrected()) >= MIN_CORRECTION_COVERAGE
                ? correction
                : null;
    }

    /**
     * 关键词中有多少比例的字符出现在候选标题/名称里。
     * 用于拒绝字面无关的拼音候选，并在多个纠错候选中挑选字面更接近的一个。
     */
    private double charCoverage(String keyword, String candidate) {
        if (candidate == null || candidate.isEmpty()) {
            return 0D;
        }
        java.util.Set<Integer> chars = keyword.codePoints()
                .filter(cp -> !Character.isWhitespace(cp))
                .boxed()
                .collect(java.util.stream.Collectors.toSet());
        if (chars.isEmpty()) {
            return 0D;
        }
        long hit = chars.stream().filter(cp -> candidate.indexOf(cp) >= 0).count();
        return (double) hit / chars.size();
    }

    private CorrectionDto pinyinCorrectionOfCourse(String keyword) {
        try {
            SearchResponse<CourseDocument> response = client.search(s -> s
                            .index(props.getCourseAlias())
                            .query(q -> q.bool(b -> b
                                    .must(m -> m.match(mm -> mm
                                            .field("title.pinyin")
                                            .query(keyword)
                                            .minimumShouldMatch("70%")))
                                    .filter(f -> f.term(t -> t.field("status").value("PUBLISHED")))))
                            .size(1)
                            .trackTotalHits(t -> t.enabled(false))
                            .source(src -> src.filter(f -> f.includes("id", "title", "type"))),
                    CourseDocument.class);
            String title = response.hits().hits().stream()
                    .map(Hit::source)
                    .filter(java.util.Objects::nonNull)
                    .map(CourseDocument::getTitle)
                    .filter(java.util.Objects::nonNull)
                    .findFirst()
                    .orElse(null);
            if (title != null && !title.contains(keyword)) {
                return new CorrectionDto(keyword, title, "PINYIN");
            }
        } catch (Exception ex) {
            log.debug("course pinyin correction failed: {}", ex.getMessage());
        }
        return null;
    }

    private CorrectionDto pinyinCorrectionOfUniversity(String keyword) {
        try {
            SearchResponse<UniversityDocument> response = client.search(s -> s
                            .index(props.getUniversityAlias())
                            .query(q -> q.bool(b -> b
                                    .must(m -> m.match(mm -> mm
                                            .field("name.pinyin")
                                            .query(keyword)
                                            .minimumShouldMatch("70%")))
                                    .filter(f -> f.term(t -> t.field("status").value("ACTIVE")))))
                            .size(1)
                            .trackTotalHits(t -> t.enabled(false))
                            .source(src -> src.filter(f -> f.includes("id", "name", "type"))),
                    UniversityDocument.class);
            String name = response.hits().hits().stream()
                    .map(Hit::source)
                    .filter(java.util.Objects::nonNull)
                    .map(UniversityDocument::getName)
                    .filter(java.util.Objects::nonNull)
                    .findFirst()
                    .orElse(null);
            if (name != null && !name.contains(keyword)) {
                return new CorrectionDto(keyword, name, "PINYIN");
            }
        } catch (Exception ex) {
            log.debug("university pinyin correction failed: {}", ex.getMessage());
        }
        return null;
    }

    private boolean containsCjk(String text) {
        return text.codePoints().anyMatch(cp -> Character.UnicodeScript.of(cp) == Character.UnicodeScript.HAN);
    }

    private SearchResponse<CourseDocument> searchCourses(String keyword, int from, int size) throws Exception {
        return client.search(s -> s
                        .index(props.getCourseAlias())
                        .query(q -> q.bool(b -> b
                                .must(m -> m.multiMatch(mm -> mm
                                        .query(keyword)
                                        .fields("title^3", "title.pinyin^4", "subtitle^2", "description")
                                        .type(TextQueryType.BestFields)))
                                .filter(f -> f.term(t -> t.field("status").value("PUBLISHED")))))
                        .highlight(h -> h
                                .preTags(HIGHLIGHT_PRE)
                                .postTags(HIGHLIGHT_POST)
                                .fields(NamedValue.of("title", new HighlightField.Builder().build()))
                                .fields(NamedValue.of("description", new HighlightField.Builder()
                                        .fragmentSize(120)
                                        .numberOfFragments(2)
                                        .build())))
                        .from(from)
                        .size(size)
                        .trackTotalHits(t -> t.enabled(true))
                        .sort(so -> so.score(sc -> sc.order(SortOrder.Desc)))
                        .source(src -> src.filter(f -> f.excludes("embedding"))),
                CourseDocument.class);
    }

    private SearchResponse<CourseDocument> searchCoursesKnn(List<Float> vector, int from, int size) throws Exception {
        int k = Math.min(Math.max(from + size, 50), 1000);
        return client.search(s -> s
                        .index(props.getCourseAlias())
                        .knn(kn -> kn.field("embedding")
                                .queryVector(vector)
                                .k(k)
                                .numCandidates(Math.min(k * 4, 2000))
                                .filter(f -> f.term(t -> t.field("status").value("PUBLISHED"))))
                        .from(from)
                        .size(size)
                        .trackTotalHits(t -> t.enabled(true))
                        .source(src -> src.filter(f -> f.excludes("embedding"))),
                CourseDocument.class);
    }

    private SearchResponse<UniversityDocument> searchUniversitiesKnn(List<Float> vector, int from, int size) throws Exception {
        int k = Math.min(Math.max(from + size, 50), 1000);
        return client.search(s -> s
                        .index(props.getUniversityAlias())
                        .knn(kn -> kn.field("embedding")
                                .queryVector(vector)
                                .k(k)
                                .numCandidates(Math.min(k * 4, 2000))
                                .filter(f -> f.term(t -> t.field("status").value("ACTIVE"))))
                        .from(from)
                        .size(size)
                        .trackTotalHits(t -> t.enabled(true))
                        .source(src -> src.filter(f -> f.excludes("embedding"))),
                UniversityDocument.class);
    }

    private SearchResponse<UniversityDocument> searchUniversities(String keyword, int from, int size) throws Exception {
        return client.search(s -> s
                        .index(props.getUniversityAlias())
                        .query(q -> q.bool(b -> b
                                .must(m -> m.multiMatch(mm -> mm
                                        .query(keyword)
                                        .fields("name^3", "name.pinyin^4", "province^2", "city", "level", "introduction")
                                        .type(TextQueryType.BestFields)))
                                .filter(f -> f.term(t -> t.field("status").value("ACTIVE")))))
                        .highlight(h -> h
                                .preTags(HIGHLIGHT_PRE)
                                .postTags(HIGHLIGHT_POST)
                                .fields(NamedValue.of("name", new HighlightField.Builder().build()))
                                .fields(NamedValue.of("introduction", new HighlightField.Builder()
                                        .fragmentSize(120)
                                        .numberOfFragments(2)
                                        .build())))
                        .from(from)
                        .size(size)
                        .trackTotalHits(t -> t.enabled(true))
                        .sort(so -> so.score(sc -> sc.order(SortOrder.Desc)))
                        .source(src -> src.filter(f -> f.excludes("embedding"))),
                UniversityDocument.class);
    }

    private List<SearchItemDto> toCourseItems(SearchResponse<CourseDocument> response) {
        List<SearchItemDto> items = new ArrayList<>();
        for (Hit<CourseDocument> hit : response.hits().hits()) {
            CourseDocument doc = hit.source();
            if (doc == null) {
                continue;
            }
            Map<String, Object> extra = new LinkedHashMap<>();
            extra.put("subject", doc.getSubject());
            extra.put("stage", doc.getStage());
            extra.put("rating", doc.getRating());
            extra.put("studentCount", doc.getStudentCount());
            items.add(new SearchItemDto(
                    "course",
                    doc.getId(),
                    doc.getTitle(),
                    highlightOrPlain(hit, "title", doc.getTitle()),
                    truncate(doc.getDescription(), 160),
                    highlightOrPlain(hit, "description", truncate(doc.getDescription(), 160)),
                    doc.getPrice(),
                    doc.getCoverUrl(),
                    extra,
                    hit.score() == null ? 0D : hit.score()));
        }
        return items;
    }

    private List<SearchItemDto> toUniversityItems(SearchResponse<UniversityDocument> response) {
        List<SearchItemDto> items = new ArrayList<>();
        for (Hit<UniversityDocument> hit : response.hits().hits()) {
            UniversityDocument doc = hit.source();
            if (doc == null) {
                continue;
            }
            Map<String, Object> extra = new LinkedHashMap<>();
            extra.put("province", doc.getProvince());
            extra.put("city", doc.getCity());
            extra.put("level", doc.getLevel());
            extra.put("schoolType", doc.getSchoolType());
            extra.put("majorCount", doc.getMajorCount());
            extra.put("featured", doc.getFeatured());
            items.add(new SearchItemDto(
                    "university",
                    doc.getId(),
                    doc.getName(),
                    highlightOrPlain(hit, "name", doc.getName()),
                    truncate(doc.getIntroduction(), 160),
                    highlightOrPlain(hit, "introduction", truncate(doc.getIntroduction(), 160)),
                    (BigDecimal) null,
                    null,
                    extra,
                    hit.score() == null ? 0D : hit.score()));
        }
        return items;
    }

    /**
     * 高亮结果由 ES 生成，只允许 em 标签，避免正文中的 HTML/脚本被前端 v-html 原样渲染。
     */
    private String highlightOrPlain(Hit<?> hit, String field, String fallback) {
        java.util.Map<String, List<String>> highlights = hit.highlight();
        List<String> fragments = highlights == null ? null : highlights.get(field);
        if (fragments != null && !fragments.isEmpty()) {
            return Jsoup.clean(fragments.get(0),
                    Safelist.none().addTags("em").addAttributes("em", "class"));
        }
        return Jsoup.clean(fallback == null ? "" : fallback, Safelist.none());
    }

    private String truncate(String text, int maxLength) {
        if (text == null) {
            return "";
        }
        String plain = Jsoup.parse(text).text();
        return plain.length() <= maxLength ? plain : plain.substring(0, maxLength) + "…";
    }
}
