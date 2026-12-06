package com.quitstake.metrics;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

public interface EventLogRepository extends JpaRepository<EventLog, Long> {

    /** 같은 도전에서 여러 번 눌러도 1로 센다(관심률 = 관심 보인 도전 수 ÷ 도전 수). */
    @Query("select count(distinct e.challengeId) from EventLog e where e.type = :type")
    long countDistinctChallenges(EventType type);

    long countByType(EventType type);

    boolean existsByChallengeIdAndType(Long challengeId, EventType type);
}
