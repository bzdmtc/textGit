package com.example.smart_learning.analytics;

import com.example.smart_learning.analytics.dto.AffinityDto;
import com.example.smart_learning.analytics.dto.RealtimeFeatureDto;
import com.example.smart_learning.analytics.dto.RecommendationDto;
import com.example.smart_learning.analytics.repository.UserProfileRepository;
import com.example.smart_learning.analytics.service.RealtimeFeatureService;
import com.example.smart_learning.analytics.service.RecommendationService;
import com.example.smart_learning.course.entity.Course;
import com.example.smart_learning.course.repository.CourseRepository;
import com.example.smart_learning.course.repository.CourseTeacherRepository;
import com.example.smart_learning.course.repository.TeacherRepository;
import com.example.smart_learning.enrollment.entity.UserCourse;
import com.example.smart_learning.enrollment.repository.UserCourseRepository;
import com.example.smart_learning.permission.dto.PermissionSnapshot;
import com.example.smart_learning.security.LoginUser;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import tools.jackson.databind.ObjectMapper;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class RecommendationServiceTest {

    private final RealtimeFeatureService realtimeFeatureService = mock(RealtimeFeatureService.class);
    private final UserProfileRepository profileRepository = mock(UserProfileRepository.class);
    private final CourseRepository courseRepository = mock(CourseRepository.class);
    private final CourseTeacherRepository courseTeacherRepository = mock(CourseTeacherRepository.class);
    private final TeacherRepository teacherRepository = mock(TeacherRepository.class);
    private final UserCourseRepository userCourseRepository = mock(UserCourseRepository.class);
    private final ObjectMapper objectMapper = mock(ObjectMapper.class);

    private final RecommendationService service = new RecommendationService(
            realtimeFeatureService, profileRepository, courseRepository, courseTeacherRepository,
            teacherRepository, userCourseRepository, objectMapper, 7);

    @AfterEach
    void clearSecurityContext() {
        SecurityContextHolder.clearContext();
    }

    @Test
    void realtimeFeatureDrivesSubjectAndRecentCourseRecommendationAndExcludesOwned() {
        loginAs(5L);
        RealtimeFeatureDto features = new RealtimeFeatureDto(
                5L, 7, Map.of("VIEW", 3L), 0, 1, 1.5,
                List.of("政治"),
                List.of(new AffinityDto("COURSE", 3L, 2.0)),
                LocalDateTime.now());
        when(realtimeFeatureService.snapshot(5L, 7)).thenReturn(features);
        when(profileRepository.findByUserId(5L)).thenReturn(Optional.empty());
        when(courseRepository.findByStatusOrderByIdDesc("PUBLISHED")).thenReturn(List.of(
                course(1L, "政治强化班", "政治", 100),
                course(2L, "数学强化班", "数学一", 200),
                course(3L, "政治冲刺班", "政治", 50),
                course(4L, "英语基础班", "英语一", 300)));
        UserCourse owned = new UserCourse();
        owned.setUserId(5L);
        owned.setCourseId(2L);
        owned.setStatus("ACTIVE");
        when(userCourseRepository.findByUserIdOrderByIdDesc(5L)).thenReturn(List.of(owned));
        when(courseTeacherRepository.findByCourseIdIn(anyList())).thenReturn(List.of());

        RecommendationDto result = service.recommend(4);

        assertThat(result.strategy()).isEqualTo("REALTIME");
        assertThat(result.preferredSubjects()).containsExactly("政治");
        assertThat(result.items()).extracting(item -> item.course().id())
                .containsExactly(3L, 1L, 4L);
        assertThat(result.items().get(0).reason()).isEqualTo("最近关注过 · 政治");
        assertThat(result.items().get(1).reason()).isEqualTo("根据你对「政治」的兴趣推荐");
        assertThat(result.items().get(2).reason()).isEqualTo("热门精选");
    }

    @Test
    void noBehaviorFallsBackToPopularCourses() {
        loginAs(8L);
        RealtimeFeatureDto empty = new RealtimeFeatureDto(
                8L, 7, Map.of(), 0, 0, 0.0, List.of(), List.of(), null);
        when(realtimeFeatureService.snapshot(8L, 7)).thenReturn(empty);
        when(profileRepository.findByUserId(8L)).thenReturn(Optional.empty());
        when(courseRepository.findByStatusOrderByIdDesc("PUBLISHED")).thenReturn(List.of(
                course(10L, "低热度课", "政治", 20),
                course(11L, "高热度课", "英语一", 600)));
        when(userCourseRepository.findByUserIdOrderByIdDesc(8L)).thenReturn(List.of());
        when(courseTeacherRepository.findByCourseIdIn(anyList())).thenReturn(List.of());

        RecommendationDto result = service.recommend(4);

        assertThat(result.strategy()).isEqualTo("POPULAR");
        assertThat(result.items()).extracting(item -> item.course().id())
                .containsExactly(11L, 10L);
        assertThat(result.items()).allMatch(item -> "热门精选".equals(item.reason()));
    }

    private void loginAs(Long userId) {
        LoginUser user = new LoginUser(userId, "student", null, "ACTIVE",
                new PermissionSnapshot(0L, Map.of(), List.of(), List.of("STUDENT"), "SELF", false));
        SecurityContextHolder.getContext().setAuthentication(
                new UsernamePasswordAuthenticationToken(user, null, user.getAuthorities()));
    }

    private Course course(Long id, String title, String subject, int studentCount) {
        Course course = new Course();
        course.setId(id);
        course.setTitle(title);
        course.setSubject(subject);
        course.setStage("强化");
        course.setPrice(new BigDecimal("599.00"));
        course.setRating(new BigDecimal("4.80"));
        course.setStudentCount(studentCount);
        course.setStatus("PUBLISHED");
        return course;
    }
}
