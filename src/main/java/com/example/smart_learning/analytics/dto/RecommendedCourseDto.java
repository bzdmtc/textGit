package com.example.smart_learning.analytics.dto;

import com.example.smart_learning.course.dto.CourseDto;

/** 推荐课程：课程信息 + 推荐理由 + 命中科目，前端用于展示推荐依据。 */
public record RecommendedCourseDto(
        CourseDto course,
        String reason,
        double score,
        String matchedSubject
) {
}
