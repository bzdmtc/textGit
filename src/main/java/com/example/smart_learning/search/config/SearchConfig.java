package com.example.smart_learning.search.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;
//`启用 `SearchProperties`
@Configuration
@EnableConfigurationProperties(SearchProperties.class)
public class SearchConfig {
}
