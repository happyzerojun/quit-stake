package com.quitstake.metrics;

/** 검증 지표 스냅샷. 비율은 분모가 0이면 "-"로 보여 준다. */
public record Metrics(long challengesCreated, long completed, long failed, long penaltyConfirmed,
                      long premiumInterested, long checkIns) {

    /** 완주 ÷ (완주 + 실패). 진행 중인 도전은 분모에서 뺀다. */
    public Double completionRate() { return ratio(completed, completed + failed); }
    public Double penaltyRate() { return ratio(penaltyConfirmed, failed); }
    public Double premiumRate() { return ratio(premiumInterested, challengesCreated); }

    public String completionRateText() { return pct(completionRate()); }
    public String penaltyRateText() { return pct(penaltyRate()); }
    public String premiumRateText() { return pct(premiumRate()); }

    private static Double ratio(long a, long b) { return b == 0 ? null : (double) a / b; }
    private static String pct(Double r) { return r == null ? "-" : Math.round(r * 1000) / 10.0 + "%"; }
}
