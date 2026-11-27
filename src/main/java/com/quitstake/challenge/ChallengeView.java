package com.quitstake.challenge;

import java.time.LocalDate;
import java.util.List;

/** 화면에 보여 줄 계산 결과. 성장 점수는 저장하지 않고 기록에서 매번 계산한다(정합성 우선, 기록이 최대 수십 건이라 비용 무시). */
public record ChallengeView(
        Challenge challenge,
        List<DailyCheck> checks,
        LocalDate today,
        int cleanDays,
        int growthPoints,
        GrowthStage stage,
        int pointsToNext,
        int currentStreak,
        int pendingVerdicts,
        boolean checkedToday,
        boolean canCheckYesterday,
        boolean wilted) {

    public int daysLeft() {
        long left = challenge.endDate().toEpochDay() - today.toEpochDay() + 1;
        return (int) Math.max(0, Math.min(left, challenge.getDurationDays()));
    }

    /** 지금까지 아낀 담뱃값(하루 4,500원 가정, 확인 필요). */
    public int savedMoney() {
        return cleanDays * 4_500;
    }
}
