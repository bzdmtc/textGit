package com.example.smart_learning.analytics;

import com.example.smart_learning.analytics.domain.ProfileScoreCalculator;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ProfileScoreCalculatorTest {

    @Test
    void emptyCountsAndNoDwellScoreZero() {
        assertEquals(0.0, ProfileScoreCalculator.score(Map.of(), 0));
    }

    @Test
    void interactionWeightsAreApplied() {
        Map<String, Long> counts = Map.of(
                "CLICK", 10L,
                "LIKE", 2L,
                "FAVORITE", 1L,
                "SHARE", 1L,
                "VIEW", 4L);
        // 10*1 + 2*3 + 1*5 + 1*4 + 4*0.5 = 27
        assertEquals(27.0, ProfileScoreCalculator.score(counts, 0));
    }

    @Test
    void dwellPointsAreCapped() {
        // 10 分钟 = 2 分
        assertEquals(2.0, ProfileScoreCalculator.score(Map.of(), 600));
        // 10 小时也只算 30 分
        assertEquals(30.0, ProfileScoreCalculator.score(Map.of(), 36_000));
    }
}
