package com.example.smart_learning.analytics.service;

import com.example.smart_learning.analytics.dto.AffinityDto;
import com.example.smart_learning.analytics.dto.RealtimeFeatureDto;
import com.example.smart_learning.analytics.dto.RecommendationDto;
import com.example.smart_learning.analytics.dto.RecommendedCourseDto;
import com.example.smart_learning.analytics.entity.UserProfile;
import com.example.smart_learning.analytics.repository.UserProfileRepository;
import com.example.smart_learning.common.datasource.Master;
import com.example.smart_learning.common.error.BusinessException;
import com.example.smart_learning.common.error.ErrorCode;
import com.example.smart_learning.course.dto.CourseDto;
import com.example.smart_learning.course.dto.TeacherDto;
import com.example.smart_learning.course.entity.Course;
import com.example.smart_learning.course.entity.CourseTeacher;
import com.example.smart_learning.course.entity.Teacher;
import com.example.smart_learning.course.repository.CourseRepository;
import com.example.smart_learning.course.repository.CourseTeacherRepository;
import com.example.smart_learning.course.repository.TeacherRepository;
import com.example.smart_learning.enrollment.entity.UserCourse;
import com.example.smart_learning.enrollment.repository.UserCourseRepository;
import com.example.smart_learning.security.SecurityUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.JacksonException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

import java.time.LocalDateTime;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 基于实时特征的课程推荐。
 *
 * <p>数据来源优先级：Redis 实时特征（近 N 天权重）→ 定时聚合画像快照 → 热门课程兜底。
 * 规则可解释：近期关注的课程优先，其次偏好科目的课程，最后按热度/评分补齐；
 * 已购课程不进入推荐。全部读取固定主库，保证刚产生的埋点/购买立即可见。
 */
@Service
@Master
public class RecommendationService {

    private static final Logger log = LoggerFactory.getLogger(RecommendationService.class);
    private static final TypeReference<List<String>> STRING_LIST = new TypeReference<>() {
    };
    private static final TypeReference<List<AffinityDto>> AFFINITY_LIST = new TypeReference<>() {
    };

    private final RealtimeFeatureService realtimeFeatureService;
    private final UserProfileRepository profileRepository;
    private final CourseRepository courseRepository;
    private final CourseTeacherRepository courseTeacherRepository;
    private final TeacherRepository teacherRepository;
    private final UserCourseRepository userCourseRepository;
    private final ObjectMapper objectMapper;
    private final int realtimeWindowDays;

    public RecommendationService(RealtimeFeatureService realtimeFeatureService,
                                 UserProfileRepository profileRepository,
                                 CourseRepository courseRepository,
                                 CourseTeacherRepository courseTeacherRepository,
                                 TeacherRepository teacherRepository,
                                 UserCourseRepository userCourseRepository,
                                 ObjectMapper objectMapper,
                                 @Value("${app.analytics.realtime-window-days:7}") int realtimeWindowDays) {
        this.realtimeFeatureService = realtimeFeatureService;
        this.profileRepository = profileRepository;
        this.courseRepository = courseRepository;
        this.courseTeacherRepository = courseTeacherRepository;
        this.teacherRepository = teacherRepository;
        this.userCourseRepository = userCourseRepository;
        this.objectMapper = objectMapper;
        this.realtimeWindowDays = Math.max(1, Math.min(realtimeWindowDays, 30));
    }

    @Transactional(readOnly = true)
    public RecommendationDto recommend(int limit) {
        Long userId = SecurityUtils.currentUserId();
        if (userId == null) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "未登录或登录已过期");
        }
        int size = Math.max(1, Math.min(limit, 12));

        RealtimeFeatureDto features = realtimeFeatureService.snapshot(userId, realtimeWindowDays);
        UserProfile profile = profileRepository.findByUserId(userId).orElse(null);

        Map<String, Double> subjectWeights = new LinkedHashMap<>();
        Map<Long, Double> courseAffinities = new LinkedHashMap<>();
        String strategy = "POPULAR";

        if (!features.topSubjects().isEmpty() || !features.topTargets().isEmpty()) {
            strategy = "REALTIME";
            List<String> subjects = features.topSubjects();
            for (int i = 0; i < subjects.size(); i++) {
                // 排名越靠前权重越高：Top1 = N，Top2 = N-1 ...
                subjectWeights.put(subjects.get(i), (double) (subjects.size() - i));
            }
            addCourseAffinities(courseAffinities, features.topTargets());
        } else if (profile != null) {
            List<String> subjects = readList(profile.getPreferredSubjects(), STRING_LIST);
            List<AffinityDto> affinity = readList(profile.getTargetAffinity(), AFFINITY_LIST);
            if (!subjects.isEmpty() || !affinity.isEmpty()) {
                strategy = "PROFILE";
                for (int i = 0; i < subjects.size(); i++) {
                    subjectWeights.put(subjects.get(i), (double) (subjects.size() - i));
                }
                addCourseAffinities(courseAffinities, affinity);
            }
        }

        List<String> preferredSubjects = new ArrayList<>(subjectWeights.keySet());

        Set<Long> ownedCourseIds = userCourseRepository.findByUserIdOrderByIdDesc(userId).stream()
                .filter(course -> "ACTIVE".equals(course.getStatus()))
                .map(UserCourse::getCourseId)
                .collect(Collectors.toCollection(HashSet::new));

        List<Course> published = courseRepository.findByStatusOrderByIdDesc("PUBLISHED").stream()
                .filter(course -> !ownedCourseIds.contains(course.getId()))
                .toList();

        List<Candidate> candidates = new ArrayList<>(published.size());
        for (Course course : published) {
            double score = 0.0;
            String reason = "热门精选";
            String matchedSubject = null;

            Double affinity = courseAffinities.get(course.getId());
            Double subjectWeight = subjectWeights.get(course.getSubject());
            if (affinity != null && affinity > 0) {
                score += 100.0 + affinity;
                reason = "最近关注过 · " + course.getSubject();
                matchedSubject = course.getSubject();
            } else if (subjectWeight != null) {
                score += subjectWeight * 10.0;
                reason = "根据你对「" + course.getSubject() + "」的兴趣推荐";
                matchedSubject = course.getSubject();
            }
            // 同分时参考热度和评分，保证推荐结果稳定且不过于随机
            int students = course.getStudentCount() == null ? 0 : course.getStudentCount();
            double rating = course.getRating() == null ? 0.0 : course.getRating().doubleValue();
            score += Math.min(5.0, students / 1000.0) + rating / 10.0;
            candidates.add(new Candidate(course, score, reason, matchedSubject));
        }

        candidates.sort(Comparator
                .comparingDouble(Candidate::score).reversed()
                .thenComparing(candidate -> candidate.course().getStudentCount() == null
                        ? 0 : candidate.course().getStudentCount(), Comparator.reverseOrder())
                .thenComparing(candidate -> candidate.course().getId(), Comparator.reverseOrder()));

        List<Candidate> selected = candidates.stream().limit(size).toList();
        Map<Long, List<TeacherDto>> teachersByCourse = loadTeachers(selected);
        List<RecommendedCourseDto> items = selected.stream()
                .map(candidate -> new RecommendedCourseDto(
                        CourseDto.of(candidate.course(),
                                teachersByCourse.getOrDefault(candidate.course().getId(), List.of())),
                        candidate.reason(),
                        Math.round(candidate.score() * 100.0) / 100.0,
                        candidate.matchedSubject()))
                .toList();

        return new RecommendationDto(
                items,
                strategy,
                preferredSubjects,
                new ArrayList<>(courseAffinities.keySet()),
                LocalDateTime.now(ZoneOffset.UTC));
    }

    private void addCourseAffinities(Map<Long, Double> target, List<AffinityDto> affinities) {
        if (affinities == null) {
            return;
        }
        for (AffinityDto affinity : affinities) {
            if (affinity == null || affinity.targetId() == null) {
                continue;
            }
            if ("COURSE".equalsIgnoreCase(affinity.targetType())) {
                target.merge(affinity.targetId(), affinity.score(), Double::sum);
            }
        }
    }

    private Map<Long, List<TeacherDto>> loadTeachers(List<Candidate> selected) {
        if (selected.isEmpty()) {
            return Map.of();
        }
        List<Long> courseIds = selected.stream().map(candidate -> candidate.course().getId()).toList();
        List<CourseTeacher> links = courseTeacherRepository.findByCourseIdIn(courseIds);
        if (links.isEmpty()) {
            return Map.of();
        }
        Map<Long, List<Long>> teacherIdsByCourse = links.stream()
                .collect(Collectors.groupingBy(CourseTeacher::getCourseId,
                        Collectors.mapping(CourseTeacher::getTeacherId, Collectors.toList())));
        Set<Long> teacherIds = links.stream().map(CourseTeacher::getTeacherId)
                .collect(Collectors.toCollection(HashSet::new));
        Map<Long, Teacher> teacherMap = teacherRepository.findByIdIn(new ArrayList<>(teacherIds)).stream()
                .collect(Collectors.toMap(Teacher::getId, Function.identity()));
        Map<Long, List<TeacherDto>> result = new LinkedHashMap<>();
        teacherIdsByCourse.forEach((courseId, ids) -> {
            List<TeacherDto> teachers = ids.stream()
                    .map(teacherMap::get)
                    .filter(Objects::nonNull)
                    .map(TeacherDto::of)
                    .toList();
            if (!teachers.isEmpty()) {
                result.put(courseId, teachers);
            }
        });
        return result;
    }

    private <T> List<T> readList(String json, TypeReference<List<T>> type) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            return objectMapper.readValue(json, type);
        } catch (JacksonException ex) {
            log.warn("Failed to parse profile JSON for recommendation: {}", ex.getMessage());
            return List.of();
        }
    }

    private record Candidate(Course course, double score, String reason, String matchedSubject) {
    }
}
