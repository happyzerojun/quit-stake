package com.quitstake.challenge;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface DailyCheckRepository extends JpaRepository<DailyCheck, Long> {
    /** 유니크 인덱스(challenge_id, check_date)의 앞 컬럼을 타므로 별도 인덱스가 필요 없다. */
    List<DailyCheck> findByChallengeIdOrderByCheckDateAsc(Long challengeId);
    Optional<DailyCheck> findByChallengeIdAndCheckDate(Long challengeId, LocalDate checkDate);
}
