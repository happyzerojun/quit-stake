package com.quitstake.metrics;

import java.time.Instant;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/** 검증 지표용 이벤트 한 건. 개인정보는 넣지 않는다(도전 id와 종류, 시각만). */
@Entity
@Table(name = "event_log")
public class EventLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "challenge_id")
    private Long challengeId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private EventType type;

    @Column(name = "occurred_at", nullable = false)
    private Instant occurredAt;

    protected EventLog() {}

    public EventLog(Long challengeId, EventType type, Instant occurredAt) {
        this.challengeId = challengeId;
        this.type = type;
        this.occurredAt = occurredAt;
    }

    public Long getChallengeId() { return challengeId; }
    public EventType getType() { return type; }
    public Instant getOccurredAt() { return occurredAt; }
}
