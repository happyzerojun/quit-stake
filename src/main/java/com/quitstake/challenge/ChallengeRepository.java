package com.quitstake.challenge;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;

import jakarta.persistence.LockModeType;

public interface ChallengeRepository extends JpaRepository<Challenge, Long> {
    Optional<Challenge> findByOwnerToken(String ownerToken);
    Optional<Challenge> findByBuddyToken(String buddyToken);
    boolean existsByPreviousId(Long previousId);

    /**
     * 기록·판정용 조회. 커밋 시 도전의 version을 무조건 올린다(OPTIMISTIC_FORCE_INCREMENT).
     * 본인 기록과 심판 판정이 동시에 들어오면 늦게 커밋하는 쪽이 낙관적 락 예외로 409가 된다.
     * DB 락을 잡지 않으므로 저사양에서도 대기가 생기지 않는다.
     */
    @Lock(LockModeType.OPTIMISTIC_FORCE_INCREMENT)
    @Query("select c from Challenge c where c.ownerToken = :token")
    Optional<Challenge> findByOwnerTokenForWrite(String token);

    @Lock(LockModeType.OPTIMISTIC_FORCE_INCREMENT)
    @Query("select c from Challenge c where c.buddyToken = :token")
    Optional<Challenge> findByBuddyTokenForWrite(String token);
}
