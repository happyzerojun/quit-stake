package com.quitstake.challenge;

import java.time.Instant;
import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import jakarta.persistence.Version;

/**
 * 한 번의 금연 도전. 실패 후 다시 시작하면 새 Challenge가 생기고 previousId로 이어진다.
 * 보증금은 이 서비스가 맡지 않는다. 금액과 "실패하면 보낼 곳"을 기록만 하고,
 * 실제 송금은 사용자가 직접 하고 심판이 "받았다"를 확인한다.
 */
@Entity
@Table(name = "challenge", indexes = {
        @Index(name = "uk_challenge_owner_token", columnList = "ownerToken", unique = true),
        @Index(name = "uk_challenge_buddy_token", columnList = "buddyToken", unique = true)
})
public class Challenge {

    /** 다시 시작할 때 깎이는 성장 점수. 캐릭터는 죽지 않고 시든다. */
    public static final int RELAPSE_PENALTY_POINTS = 3;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Version
    private Long version;

    @Column(nullable = false, length = 43)
    private String ownerToken;

    @Column(nullable = false, length = 43)
    private String buddyToken;

    @Column(nullable = false, length = 30)
    private String nickname;

    @Column(nullable = false, length = 30)
    private String buddyName;

    @Column(nullable = false)
    private LocalDate startDate;

    @Column(nullable = false)
    private int durationDays;

    @Column(nullable = false)
    private int stakeAmount;

    @Column(nullable = false, length = 100)
    private String penaltyTarget;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private VerificationMethod verificationMethod;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 10)
    private ChallengeStatus status;

    /** 이 도전을 시작할 때 이어받은 성장 점수. */
    @Column(nullable = false)
    private int carriedPoints;

    private Long previousId;

    private LocalDate failedOn;

    /** 심판이 "보증금 받았다/보낸 것 확인"을 누른 시각. */
    private Instant penaltyConfirmedAt;

    @Column(nullable = false)
    private Instant createdAt;

    protected Challenge() {}

    public Challenge(String ownerToken, String buddyToken, String nickname, String buddyName,
                     LocalDate startDate, int durationDays, int stakeAmount, String penaltyTarget,
                     VerificationMethod verificationMethod, int carriedPoints, Long previousId, Instant now) {
        this.ownerToken = ownerToken;
        this.buddyToken = buddyToken;
        this.nickname = nickname;
        this.buddyName = buddyName;
        this.startDate = startDate;
        this.durationDays = durationDays;
        this.stakeAmount = stakeAmount;
        this.penaltyTarget = penaltyTarget;
        this.verificationMethod = verificationMethod;
        this.status = ChallengeStatus.ACTIVE;
        this.carriedPoints = carriedPoints;
        this.previousId = previousId;
        this.createdAt = now;
    }

    public LocalDate endDate() {
        return startDate.plusDays(durationDays - 1L);
    }

    public boolean isActive() { return status == ChallengeStatus.ACTIVE; }

    void fail(LocalDate on) {
        if (status != ChallengeStatus.ACTIVE) return; // 이미 끝난 도전은 그대로 둔다(중복 요청 무해)
        this.status = ChallengeStatus.FAILED;
        this.failedOn = on;
    }

    void complete() {
        if (status == ChallengeStatus.ACTIVE) this.status = ChallengeStatus.COMPLETED;
    }

    void confirmPenaltyPaid(Instant now) {
        if (status != ChallengeStatus.FAILED) {
            throw new IllegalStateException("실패한 도전만 보증금 정산을 확인할 수 있습니다.");
        }
        if (penaltyConfirmedAt == null) this.penaltyConfirmedAt = now;
    }

    public Long getId() { return id; }
    public String getOwnerToken() { return ownerToken; }
    public String getBuddyToken() { return buddyToken; }
    public String getNickname() { return nickname; }
    public String getBuddyName() { return buddyName; }
    public LocalDate getStartDate() { return startDate; }
    public int getDurationDays() { return durationDays; }
    public int getStakeAmount() { return stakeAmount; }
    public String getPenaltyTarget() { return penaltyTarget; }
    public VerificationMethod getVerificationMethod() { return verificationMethod; }
    public ChallengeStatus getStatus() { return status; }
    public int getCarriedPoints() { return carriedPoints; }
    public Long getPreviousId() { return previousId; }
    public LocalDate getFailedOn() { return failedOn; }
    public Instant getPenaltyConfirmedAt() { return penaltyConfirmedAt; }
}
