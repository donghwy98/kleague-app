package com.kleague.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class PredictionTest {

    @ParameterizedTest(name = "예측 {0}:{1}, 실제 {2}:{3} → {4}점")
    @CsvSource({
            "2, 1, 2, 1, 3",   // 정확히 맞힘
            "1, 0, 3, 1, 1",   // 홈 승만 맞힘
            "1, 1, 2, 2, 1",   // 무승부만 맞힘
            "0, 2, 1, 3, 1",   // 원정 승만 맞힘
            "2, 1, 1, 1, 0",   // 틀림
            "0, 1, 2, 0, 0"    // 틀림
    })
    void 예측_점수를_계산한다(int predictedHome, int predictedAway, int actualHome, int actualAway, int expected) {
        assertThat(Prediction.calculatePoints(predictedHome, predictedAway, actualHome, actualAway))
                .isEqualTo(expected);
    }
}