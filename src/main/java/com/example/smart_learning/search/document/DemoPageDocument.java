package com.example.smart_learning.search.document;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/**
 * 深分页实验专用文档，与业务索引隔离，1000 万条数据演示完可单独删除。
 */
@Getter
@Setter
@NoArgsConstructor
public class DemoPageDocument {

    private Long id;
    private String title;
    private String content;
    private String category;
}
