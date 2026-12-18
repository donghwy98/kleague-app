package com.kleague.domain;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class MatchStatusTest {

    @ParameterizedTest(name = "{0} -> {1}")
    @CsvSource({
            "NS, SCHEDULED",
            "TBD, SCHEDULED",
            "1H, LIVE",
            "HT, LIVE",
            "FT, FINISHED",
            "PEN, FINISHED",
            "PST, POSTPONED",
            "CANC, CANCELLED",
            "UNKNOWN, SCHEDULED"
    })
    void API_상태_코드를_변환한다(String code, MatchStatus expected) {
        assertThat(MatchStatus.fromApiCode(code)).isEqualTo(expected);
    }
}
