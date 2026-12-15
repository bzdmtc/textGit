package com.example.smart_learning.analytics.domain;

import com.example.smart_learning.common.error.BusinessException;
import com.example.smart_learning.common.error.ErrorCode;

/**
 * 埋点事件类型。前端只能上报这里声明的类型，避免画像被脏数据污染。
 */
public enum BehaviorEventType {

    CLICK(1.0),
    LIKE(3.0),
    FAVORITE(5.0),
    SHARE(4.0),
    VIEW(0.5),
    DWELL(0.0);

    private final double weight;

    BehaviorEventType(double weight) {
        this.weight = weight;
    }

    /** 活跃分权重：收藏 > 分享 > 点赞 > 点击 > 浏览；停留时长单独折算。 */
    public double weight() {
        return weight;
    }

    public static BehaviorEventType parse(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "事件类型不能为空");
        }
        try {
            return BehaviorEventType.valueOf(raw.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "不支持的事件类型: " + raw);
        }
    }
}
