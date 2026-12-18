package com.example.smart_learning.course.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.util.List;

public record CourseRequest(
        @NotBlank(message = "课程标题不能为空")
        @Size(max = 200, message = "课程标题过长")
        String title,
        @Size(max = 255, message = "副标题过长")
        String subtitle,
        @NotBlank(message = "科目不能为空")
        @Size(max = 32, message = "科目过长")
        String subject,
        @NotBlank(message = "阶段不能为空")
        @Size(max = 32, message = "阶段过长")
        String stage,
        @Size(max = 500, message = "封面地址过长")
        String coverUrl,
        String description,
        @NotNull(message = "价格不能为空")
        @DecimalMin(value = "0.00", message = "价格不能为负")
        @Digits(integer = 8, fraction = 2, message = "价格最多 8 位整数、2 位小数")
        BigDecimal price,
        @DecimalMin(value = "0.00", message = "原价不能为负")
        @Digits(integer = 8, fraction = 2, message = "原价最多 8 位整数、2 位小数")
        BigDecimal originalPrice,
        @Pattern(regexp = "DRAFT|PUBLISHED", message = "课程状态不合法")
        String status,
        List<@NotNull @Positive Long> teacherIds
) {
}
