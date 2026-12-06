package com.quitstake.metrics;

import java.time.Clock;
import java.time.Instant;

import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/**
 * 이벤트는 호출한 업무 트랜잭션에 참여한다(MANDATORY).
 * 업무가 롤백되면 이벤트도 같이 사라져서 지표가 실제 데이터와 어긋나지 않는다.
 */
@Component
public class EventRecorder {

    private final EventLogRepository repository;
    private final Clock clock;

    public EventRecorder(EventLogRepository repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    @Transactional(propagation = Propagation.MANDATORY)
    public void record(Long challengeId, EventType type) {
        repository.save(new EventLog(challengeId, type, Instant.now(clock)));
    }
}
