package com.example.smart_learning.chat.entity;

import com.example.smart_learning.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "llm_setting")
public class LlmSetting extends BaseEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 32)
    private String provider = "deepseek";

    @Column(name = "base_url", nullable = false, length = 500)
    private String baseUrl;

    @Column(nullable = false, length = 128)
    private String model;

    @Column(name = "api_key_enc", length = 1000)
    private String apiKeyEnc;

    @Column(nullable = false, precision = 3, scale = 2)
    private BigDecimal temperature = new BigDecimal("0.30");

    @Column(name = "max_tokens", nullable = false)
    private Integer maxTokens = 800;

    @Column(nullable = false)
    private Boolean enabled = true;

    @Column(name = "updated_by")
    private Long updatedBy;
}
