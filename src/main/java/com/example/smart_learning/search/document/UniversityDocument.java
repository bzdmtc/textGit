package com.example.smart_learning.search.document;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
@NoArgsConstructor
public class UniversityDocument {

    private Long id;
    private String type = "university";
    private String name;
    private SuggestField nameSuggest;
    private String province;
    private String city;
    private String level;
    private String schoolType;
    private String introduction;
    private String website;
    private Boolean featured;
    private Integer sort;
    private Integer majorCount;
    private String status;
    private Long updatedAt;
    private java.util.List<Float> embedding;

    @Getter
    @Setter
    @NoArgsConstructor
    public static class SuggestField {
        private List<String> input;
        private Integer weight;
    }
}
