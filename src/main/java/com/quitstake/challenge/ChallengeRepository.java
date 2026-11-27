package com.quitstake.challenge;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ChallengeRepository extends JpaRepository<Challenge, Long> {
    Optional<Challenge> findByOwnerToken(String ownerToken);
    Optional<Challenge> findByBuddyToken(String buddyToken);
}
