package com.example.smart_learning.analytics.service;

import com.example.smart_learning.analytics.dto.AffinityDto;
import com.example.smart_learning.analytics.dto.RealtimeFeatureDto;
import com.example.smart_learning.analytics.dto.UserProfileDetailDto;
import com.example.smart_learning.analytics.dto.UserProfileDto;
import com.example.smart_learning.analytics.entity.UserProfile;
import com.example.smart_learning.analytics.repository.UserProfileRepository;
import com.example.smart_learning.common.api.PageResult;
import com.example.smart_learning.common.datasource.Master;
import com.example.smart_learning.common.error.BusinessException;
import com.example.smart_learning.common.error.ErrorCode;
import com.example.smart_learning.security.SecurityUtils;
import com.example.smart_learning.user.entity.SysUser;
import com.example.smart_learning.user.repository.SysUserRepository;
import tools.jackson.core.JacksonException;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 画像查询：列表与详情固定走主库，保证刚聚合的数据立即可见。
 */
@Service
@Master // 固定主库，保证刚聚合的画像立即可见
public class UserProfileQueryService {

    private static final Logger log = LoggerFactory.getLogger(UserProfileQueryService.class);
    private static final TypeReference<List<String>> STRING_LIST = new TypeReference<>() {
    };
    private static final TypeReference<List<AffinityDto>> AFFINITY_LIST = new TypeReference<>() {
    };

    private final UserProfileRepository profileRepository;
    private final SysUserRepository userRepository;
    private final RealtimeFeatureService realtimeFeatureService;
    private final ObjectMapper objectMapper;
    private final int realtimeWindowDays;

    public UserProfileQueryService(UserProfileRepository profileRepository,
                                   SysUserRepository userRepository,
                                   RealtimeFeatureService realtimeFeatureService,
                                   ObjectMapper objectMapper,
                                   @Value("${app.analytics.realtime-window-days:7}") int realtimeWindowDays) {
        this.profileRepository = profileRepository;
        this.userRepository = userRepository;
        this.realtimeFeatureService = realtimeFeatureService;
        this.objectMapper = objectMapper;
        this.realtimeWindowDays = Math.max(1, Math.min(realtimeWindowDays, 30));
    }

    @Transactional(readOnly = true)
    public PageResult<UserProfileDto> page(String keyword, int page, int size) {
        int currentPage = Math.max(1, page);
        int pageSize = Math.max(1, Math.min(size, 100));
        Page<UserProfile> result = profileRepository.search(trimToNull(keyword),
                PageRequest.of(currentPage - 1, pageSize));

        // 先查画像，再批量查用户信息，避免 N+1 查询
        List<Long> userIds = result.getContent().stream()
                .map(UserProfile::getUserId)
                .toList();
        Map<Long, SysUser> users = userRepository.findAllById(userIds).stream()
                .collect(Collectors.toMap(SysUser::getId, Function.identity()));

        List<UserProfileDto> items = result.getContent().stream()
                .map(profile -> toDto(profile, users.get(profile.getUserId())))
                .toList();
        return PageResult.of(items, result.getTotalElements(), currentPage, pageSize);
    }

    @Transactional(readOnly = true)
    public UserProfileDetailDto detail(Long userId) {
        UserProfile profile = profileRepository.findByUserId(userId)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "用户画像尚未生成"));
        SysUser user = userRepository.findById(userId).orElse(null);
        // 详情同时返回数据库画像和 Redis 实时特征
        RealtimeFeatureDto realtime = realtimeFeatureService.snapshot(userId, realtimeWindowDays);
        return new UserProfileDetailDto(toDto(profile, user), realtime);
    }

    @Transactional(readOnly = true)
    public RealtimeFeatureDto myFeatures() {
        // 从当前登录用户取 userId
        Long userId = SecurityUtils.currentUserId();
        if (userId == null) {
            throw new BusinessException(ErrorCode.UNAUTHORIZED, "未登录或登录已过期");
        }
        return realtimeFeatureService.snapshot(userId, realtimeWindowDays);
    }

    private UserProfileDto toDto(UserProfile profile, SysUser user) {
        return new UserProfileDto(
                profile.getUserId(),
                user == null ? null : user.getAccount(),
                user == null ? null : user.getRealname(),
                user == null ? null : user.getNickname(),
                profile.getEventCount(),
                profile.getClickCount(),
                profile.getLikeCount(),
                profile.getFavoriteCount(),
                profile.getShareCount(),
                profile.getViewCount(),
                profile.getDwellSeconds(),
                profile.getActiveDays(),
                readList(profile.getPreferredSubjects(), STRING_LIST),
                readList(profile.getInterestTags(), STRING_LIST),
                readList(profile.getTargetAffinity(), AFFINITY_LIST),
                profile.getActiveScore(),
                profile.getLastActiveAt(),
                profile.getComputedAt());
    }

    private <T> List<T> readList(String json, TypeReference<List<T>> type) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            return objectMapper.readValue(json, type);
        } catch (JacksonException ex) {
            // JSON 解析失败时降级为空列表，不影响画像其他字段展示
            log.warn("Failed to parse profile JSON: {}", ex.getMessage());
            return List.of();
        }
    }

    private String trimToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
