package com.example.smart_learning.search.document;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.List;
//ES 文档实体：`CourseDocument`、`UniversityDocument`、`DemoPageDocument`
@Getter
@Setter
@NoArgsConstructor
public class CourseDocument {

    private Long id;
    private String type = "course";
    private String title;
    private SuggestField titleSuggest;
    private String subtitle;
    private String description;
    private String subject;
    private String stage;
    private BigDecimal price;
    private BigDecimal originalPrice;
    private BigDecimal rating;
    private Integer studentCount;
    private String status;
    private String coverUrl;
    private Long updatedAt;
    private Integer hot;
    private java.util.List<Float> embedding;

    @Getter
    @Setter
    @NoArgsConstructor
    public static class SuggestField {
        private List<String> input;
        private Integer weight;
    }
}
