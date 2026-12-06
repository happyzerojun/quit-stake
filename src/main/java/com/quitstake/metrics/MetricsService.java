package com.quitstake.metrics;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** 이벤트 테이블에서 바로 센다. (type, occurred_at) 인덱스를 타므로 이벤트가 늘어도 풀스캔을 피한다. */
@Service
public class MetricsService {

    private final EventLogRepository events;

    public MetricsService(EventLogRepository events) { this.events = events; }

    @Transactional(readOnly = true)
    public Metrics current() {
        long created = events.countDistinctChallenges(EventType.CHALLENGE_CREATED)
                + events.countDistinctChallenges(EventType.CHALLENGE_RESTARTED);
        return new Metrics(created,
                events.countDistinctChallenges(EventType.CHALLENGE_COMPLETED),
                events.countDistinctChallenges(EventType.CHALLENGE_FAILED),
                events.countDistinctChallenges(EventType.PENALTY_CONFIRMED),
                events.countDistinctChallenges(EventType.PREMIUM_INTEREST),
                events.countByType(EventType.CHECKED_IN));
    }
}
