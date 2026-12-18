package com.kleague.domain;

import java.util.Set;

public enum MatchStatus {
    SCHEDULED, LIVE, FINISHED, POSTPONED, CANCELLED;

    private static final Set<String> SCHEDULED_CODES = Set.of("TBD", "NS");
    private static final Set<String> LIVE_CODES = Set.of("1H", "HT", "2H", "ET", "BT", "P", "SUSP", "INT", "LIVE");
    private static final Set<String> FINISHED_CODES = Set.of("FT", "AET", "PEN");
    private static final Set<String> CANCELLED_CODES = Set.of("CANC", "ABD", "AWD", "WO");

    /** API-Football의 status.short 코드를 우리 서비스의 상태로 변환 */
    public static MatchStatus fromApiCode(String code) {
        if (code == null || SCHEDULED_CODES.contains(code)) {
            return SCHEDULED;
        }
        if (LIVE_CODES.contains(code)) {
            return LIVE;
        }
        if (FINISHED_CODES.contains(code)) {
            return FINISHED;
        }
        if ("PST".equals(code)) {
            return POSTPONED;
        }
        if (CANCELLED_CODES.contains(code)) {
            return CANCELLED;
        }
        return SCHEDULED;
    }
}
