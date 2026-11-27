package com.quitstake.challenge;

import java.time.Instant;
import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

/**
 * 하루 기록. (challenge_id, check_date) 유니크 제약으로 같은 날 중복 기록(따닥 클릭, 동시 요청)을 DB가 막는다.
 */
@Entity
@Table(name = "daily_check",
        uniqueConstraints = @UniqueConstraint(name = "uk_daily_check_challenge_date",
                columnNames = {"challenge_id", "check_date"}))
public class DailyCheck {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "challenge_id", nullable = false)
    private Long challengeId;

    @Column(name = "check_date", nullable = false)
    private LocalDate checkDate;

    /** 본인 신고: 피웠는가. */
    @Column(nullable = false)
    private boolean smoked;

    /** 심판 판정. null = 아직 확인 전, true = 금연 인정, false = 피운 것으로 판정. */
    private Boolean buddyVerdictClean;

    @Column(nullable = false)
    private Instant reportedAt;

    private Instant verdictAt;

    protected DailyCheck() {}

    public DailyCheck(Long challengeId, LocalDate checkDate, boolean smoked, Instant now) {
        this.challengeId = challengeId;
        this.checkDate = checkDate;
        this.smoked = smoked;
        this.reportedAt = now;
    }

    /** 이 날이 "금연한 날"로 인정되는가. */
    public boolean isCountedClean(VerificationMethod method) {
        if (smoked) return false;
        return method == VerificationMethod.SELF || Boolean.TRUE.equals(buddyVerdictClean);
    }

    public boolean isPendingVerdict() {
        return !smoked && buddyVerdictClean == null;
    }

    void judge(boolean clean, Instant now) {
        this.buddyVerdictClean = clean;
        this.verdictAt = now;
    }

    public Long getId() { return id; }
    public Long getChallengeId() { return challengeId; }
    public LocalDate getCheckDate() { return checkDate; }
    public boolean isSmoked() { return smoked; }
    public Boolean getBuddyVerdictClean() { return buddyVerdictClean; }
}
