package com.example.smart_learning.chat.repository;

import com.example.smart_learning.chat.entity.LlmSetting;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LlmSettingRepository extends JpaRepository<LlmSetting, Long> {
}
