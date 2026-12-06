package com.quitstake.api;

import java.time.LocalDate;
import java.util.List;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.quitstake.challenge.Challenge;
import com.quitstake.challenge.ChallengeView;
import com.quitstake.challenge.DailyCheck;

/**
 * API 응답. 토큰은 권한 그 자체라 본인 응답에만 넣는다(심판 응답에는 둘 다 null).
 * 엔티티를 그대로 내보내지 않아 내부 id·version이 새지 않는다.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ChallengeResponse(
        String ownerToken, String buddyToken,
        String nickname, String buddyName, String status,
        LocalDate startDate, LocalDate endDate, int durationDays,
        int stakeAmount, String penaltyTarget, String verificationMethod,
        int growthPoints, String stage, String stageLabel, int pointsToNext,
        int currentStreak, int cleanDays, int pendingVerdicts, boolean wilted,
        boolean penaltyConfirmed, List<CheckResponse> checks) {

    public record CheckResponse(LocalDate date, boolean smoked, Boolean verdictClean) {
        static CheckResponse of(DailyCheck d) {
            return new CheckResponse(d.getCheckDate(), d.isSmoked(), d.getBuddyVerdictClean());
        }
    }

    public static ChallengeResponse forOwner(ChallengeView v) { return of(v, true); }

    public static ChallengeResponse forBuddy(ChallengeView v) { return of(v, false); }

    private static ChallengeResponse of(ChallengeView v, boolean owner) {
        Challenge c = v.challenge();
        return new ChallengeResponse(
                owner ? c.getOwnerToken() : null, owner ? c.getBuddyToken() : null,
                c.getNickname(), c.getBuddyName(), c.getStatus().name(),
                c.getStartDate(), c.endDate(), c.getDurationDays(),
                c.getStakeAmount(), c.getPenaltyTarget(), c.getVerificationMethod().name(),
                v.growthPoints(), v.stage().name(), v.stage().getLabel(), v.pointsToNext(),
                v.currentStreak(), v.cleanDays(), v.pendingVerdicts(), v.wilted(),
                c.getPenaltyConfirmedAt() != null,
                v.checks().stream().map(CheckResponse::of).toList());
    }
}
