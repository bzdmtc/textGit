package com.example.smart_learning.search.service;

import co.elastic.clients.elasticsearch.ElasticsearchClient;
import co.elastic.clients.elasticsearch.core.BulkRequest;
import co.elastic.clients.elasticsearch.core.BulkResponse;
import com.example.smart_learning.common.datasource.Master;
import com.example.smart_learning.course.entity.Course;
import com.example.smart_learning.course.repository.CourseRepository;
import com.example.smart_learning.search.config.SearchProperties;
import com.example.smart_learning.search.document.CourseDocument;
import com.example.smart_learning.search.document.UniversityDocument;
import com.example.smart_learning.search.dto.RebuildResult;
import com.example.smart_learning.university.entity.University;
import com.example.smart_learning.university.repository.UniversityMajorRepository;
import com.example.smart_learning.university.repository.UniversityRepository;
import org.jsoup.Jsoup;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.InputStreamReader;
import java.io.Reader;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 搜索索引维护：索引/别名初始化、全量重建、单条增量写入。
 * 全量重建读主库，避免从库延迟导致索引缺数据。
 */
//索引 / 别名初始化、启动自动导入、全量重建、单条幂等 upsert/delete、DB→Document 转换
@Service
@Master
public class SearchIndexService {

    private static final Logger log = LoggerFactory.getLogger(SearchIndexService.class);
    private static final int BATCH_SIZE = 500;

    private final ElasticsearchClient client;
    private final SearchProperties props;
    private final CourseRepository courseRepository;
    private final UniversityRepository universityRepository;
    private final UniversityMajorRepository majorRepository;
    private final EmbeddingService embeddingService;

    public SearchIndexService(ElasticsearchClient client,
                              SearchProperties props,
                              CourseRepository courseRepository,
                              UniversityRepository universityRepository,
                              UniversityMajorRepository majorRepository,
                              EmbeddingService embeddingService) {
        this.client = client;
        this.props = props;
        this.courseRepository = courseRepository;
        this.universityRepository = universityRepository;
        this.majorRepository = majorRepository;
        this.embeddingService = embeddingService;
    }

    public void ensureIndices() {
        ensureIndex(props.getCourseIndex(), props.getCourseAlias(), "search/course-index.json");
        ensureIndex(props.getUniversityIndex(), props.getUniversityAlias(), "search/university-index.json");
    }

    /**
     * 首次启动（索引为空）时自动全量导入，避免演示环境还要手工登录后台触发重建。
     * ES 不可用时只记录告警。
     */
    public void seedIfEmpty() {
        try {
            if (client.count(c -> c.index(props.getCourseAlias())).count() == 0) {
                log.info("course index is empty, rebuilding from database");
                rebuildCourses();
            }
            if (client.count(c -> c.index(props.getUniversityAlias())).count() == 0) {
                log.info("university index is empty, rebuilding from database");
                rebuildUniversities();
            }
        } catch (Exception ex) {
            log.warn("auto seed search index failed: {}", ex.getMessage());
        }
    }

    @Transactional(readOnly = true)
    public RebuildResult rebuildCourses() throws java.io.IOException {
        long start = System.currentTimeMillis();
        recreateIndex(props.getCourseIndex(), props.getCourseAlias(), "search/course-index.json");

        long dbCount = 0;
        int page = 0;
        while (true) {
            Page<Course> chunk = courseRepository.findAll(
                    PageRequest.of(page, BATCH_SIZE, Sort.by(Sort.Direction.ASC, "id")));
            if (chunk.isEmpty()) {
                break;
            }
            bulkCourses(chunk.getContent());
            dbCount += chunk.getNumberOfElements();
            page++;
        }
        client.indices().refresh(r -> r.index(props.getCourseAlias()));
        long esCount = client.count(c -> c.index(props.getCourseAlias())).count();
        return new RebuildResult(props.getCourseAlias(), dbCount, esCount,
                System.currentTimeMillis() - start);
    }

    @Transactional(readOnly = true)
    public RebuildResult rebuildUniversities() throws java.io.IOException {
        long start = System.currentTimeMillis();
        recreateIndex(props.getUniversityIndex(), props.getUniversityAlias(), "search/university-index.json");

        long dbCount = 0;
        int page = 0;
        while (true) {
            Page<University> chunk = universityRepository.findAll(
                    PageRequest.of(page, BATCH_SIZE, Sort.by(Sort.Direction.ASC, "id")));
            if (chunk.isEmpty()) {
                break;
            }
            bulkUniversities(chunk.getContent());
            dbCount += chunk.getNumberOfElements();
            page++;
        }
        client.indices().refresh(r -> r.index(props.getUniversityAlias()));
        long esCount = client.count(c -> c.index(props.getUniversityAlias())).count();
        return new RebuildResult(props.getUniversityAlias(), dbCount, esCount,
                System.currentTimeMillis() - start);
    }

    /** Canal 订阅到 course 表 binlog 后调用，按业务主键幂等覆盖。 */
    public void indexCourse(Long courseId) throws java.io.IOException {
        Course course = courseRepository.findById(courseId).orElse(null);
        if (course == null) {
            return;
        }
        client.index(i -> i.index(props.getCourseAlias())
                .id(courseDocId(courseId))
                .document(toCourseDocument(course)));
    }

    public void deleteCourse(Long courseId) throws java.io.IOException {
        client.delete(d -> d.index(props.getCourseAlias()).id(courseDocId(courseId)));
    }

    /** Canal 订阅到 university / university_major 表 binlog 后调用。 */
    public void indexUniversity(Long universityId) throws java.io.IOException {
        University university = universityRepository.findById(universityId).orElse(null);
        if (university == null) {
            return;
        }
        long majorCount = majorRepository
                .countActiveByUniversityIds(List.of(universityId)).stream()
                .mapToLong(UniversityMajorRepository.MajorCount::getTotal)
                .sum();
        client.index(i -> i.index(props.getUniversityAlias())
                .id(universityDocId(universityId))
                .document(toUniversityDocument(university, majorCount)));
    }

    public void deleteUniversity(Long universityId) throws java.io.IOException {
        client.delete(d -> d.index(props.getUniversityAlias()).id(universityDocId(universityId)));
    }

    private void ensureIndex(String index, String alias, String mappingResource) {
        try {
            boolean indexExists = client.indices().exists(e -> e.index(index)).value();
            if (!indexExists) {
                try (Reader reader = new InputStreamReader(
                        new ClassPathResource(mappingResource).getInputStream(), StandardCharsets.UTF_8)) {
                    client.indices().create(c -> c.index(index).withJson(reader));
                }
                log.info("created search index {}", index);
            }
            boolean aliasExists = client.indices().existsAlias(e -> e.name(alias)).value();
            if (!aliasExists) {
                client.indices().putAlias(p -> p.index(index).name(alias));
                log.info("created search alias {} -> {}", alias, index);
            }
        } catch (Exception ex) {
            // ES 未就绪时不影响应用启动，后续可通过管理接口重建
            log.warn("ensure search index {} failed: {}", index, ex.getMessage());
        }
    }

    private void recreateIndex(String index, String alias, String mappingResource) {
        try {
            if (client.indices().exists(e -> e.index(index)).value()) {
                client.indices().delete(d -> d.index(index));
            }
        } catch (Exception ex) {
            throw new IllegalStateException("删除索引失败：" + index, ex);
        }
        ensureIndex(index, alias, mappingResource);
    }

    private void bulkCourses(List<Course> courses) throws java.io.IOException {
        BulkRequest.Builder bulk = new BulkRequest.Builder();
        for (Course course : courses) {
            bulk.operations(op -> op.index(i -> i.index(props.getCourseAlias())
                    .id(courseDocId(course.getId()))
                    .document(toCourseDocument(course))));
        }
        BulkResponse response = client.bulk(bulk.build());
        if (response.errors()) {
            response.items().stream()
                    .filter(item -> item.error() != null)
                    .limit(3)
                    .forEach(item -> log.warn("bulk course index failed: {}", item.error().reason()));
        }
    }

    private void bulkUniversities(List<University> universities) throws java.io.IOException {
        Map<Long, Long> counts = majorCounts(universities);
        BulkRequest.Builder bulk = new BulkRequest.Builder();
        for (University university : universities) {
            long majorCount = counts.getOrDefault(university.getId(), 0L);
            bulk.operations(op -> op.index(i -> i.index(props.getUniversityAlias())
                    .id(universityDocId(university.getId()))
                    .document(toUniversityDocument(university, majorCount))));
        }
        BulkResponse response = client.bulk(bulk.build());
        if (response.errors()) {
            response.items().stream()
                    .filter(item -> item.error() != null)
                    .limit(3)
                    .forEach(item -> log.warn("bulk university index failed: {}", item.error().reason()));
        }
    }

    private Map<Long, Long> majorCounts(List<University> universities) {
        List<Long> ids = universities.stream().map(University::getId).toList();
        if (ids.isEmpty()) {
            return Map.of();
        }
        return majorRepository.countActiveByUniversityIds(ids).stream()
                .collect(Collectors.toMap(UniversityMajorRepository.MajorCount::getUniversityId,
                        UniversityMajorRepository.MajorCount::getTotal));
    }

    private CourseDocument toCourseDocument(Course course) {
        CourseDocument doc = new CourseDocument();
        doc.setId(course.getId());
        doc.setTitle(course.getTitle());
        doc.setSubtitle(plainText(course.getSubtitle()));
        doc.setDescription(plainText(course.getDescription()));
        doc.setSubject(course.getSubject());
        doc.setStage(course.getStage());
        doc.setPrice(course.getPrice());
        doc.setOriginalPrice(course.getOriginalPrice());
        doc.setRating(course.getRating());
        doc.setStudentCount(course.getStudentCount());
        doc.setStatus(course.getStatus());
        doc.setCoverUrl(course.getCoverUrl());
        doc.setUpdatedAt(epochMillis(course.getUpdatedAt()));
        doc.setHot(course.getStudentCount());

        CourseDocument.SuggestField suggest = new CourseDocument.SuggestField();
        suggest.setInput(List.of(course.getTitle()));
        suggest.setWeight(Math.max(1, course.getStudentCount() == null ? 1 : course.getStudentCount()));
        doc.setTitleSuggest(suggest);

        String embeddingText = joinNonBlank(course.getTitle(), doc.getSubtitle(), doc.getDescription());
        List<Float> vector = embeddingService.embed(embeddingText);
        log.debug("course {} embedding dims={}", course.getId(), vector == null ? 0 : vector.size());
        if (vector != null && !vector.isEmpty()) {
            doc.setEmbedding(vector);
        }
        return doc;
    }

    private UniversityDocument toUniversityDocument(University university, long majorCount) {
        UniversityDocument doc = new UniversityDocument();
        doc.setId(university.getId());
        doc.setName(university.getName());
        doc.setProvince(university.getProvince());
        doc.setCity(university.getCity());
        doc.setLevel(university.getLevel());
        doc.setSchoolType(university.getType());
        doc.setIntroduction(plainText(university.getIntroduction()));
        doc.setWebsite(university.getWebsite());
        doc.setFeatured(university.getFeatured());
        doc.setSort(university.getSort());
        doc.setMajorCount((int) majorCount);
        doc.setStatus(university.getStatus());
        doc.setUpdatedAt(epochMillis(university.getUpdatedAt()));

        UniversityDocument.SuggestField suggest = new UniversityDocument.SuggestField();
        suggest.setInput(List.of(university.getName()));
        suggest.setWeight(Boolean.TRUE.equals(university.getFeatured()) ? 1000 : 1);
        doc.setNameSuggest(suggest);

        String embeddingText = joinNonBlank(university.getName(), university.getProvince(),
                university.getCity(), university.getLevel(), university.getType(), doc.getIntroduction());
        List<Float> vector = embeddingService.embed(embeddingText);
        if (vector != null && !vector.isEmpty()) {
            doc.setEmbedding(vector);
        }
        return doc;
    }

    private String joinNonBlank(String... values) {
        StringBuilder builder = new StringBuilder();
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                if (builder.length() > 0) {
                    builder.append(' ');
                }
                builder.append(value);
            }
        }
        return builder.toString();
    }

    private String plainText(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return Jsoup.parse(value).text();
    }

    private Long epochMillis(LocalDateTime time) {
        return time == null ? null : time.toInstant(ZoneOffset.UTC).toEpochMilli();
    }

    private String courseDocId(Long id) {
        return "course:" + id;
    }

    private String universityDocId(Long id) {
        return "university:" + id;
    }
}
