package com.quitstake.challenge;

import java.security.SecureRandom;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.Base64;
import java.util.List;

import org.springframework.stereotype.Service;

import com.quitstake.metrics.EventRecorder;
import com.quitstake.metrics.EventType;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ChallengeService {

    private static final SecureRandom RANDOM = new SecureRandom();

    private final ChallengeRepository challenges;
    private final DailyCheckRepository checks;
    private final Clock clock;
    private final EventRecorder events;

    public ChallengeService(ChallengeRepository challenges, DailyCheckRepository checks, Clock clock,
                            EventRecorder events) {
        this.challenges = challenges;
        this.checks = checks;
        this.clock = clock;
        this.events = events;
    }

    public record CreateCommand(String nickname, String buddyName, int durationDays, int stakeAmount,
                                String penaltyTarget, VerificationMethod verificationMethod) {}

    @Transactional
    public Challenge create(CreateCommand cmd) {
        VerificationMethod method = cmd.verificationMethod() == null ? VerificationMethod.BUDDY : cmd.verificationMethod();
        Challenge c = new Challenge(newToken(), newToken(), cmd.nickname().trim(), cmd.buddyName().trim(),
                today(), cmd.durationDays(), cmd.stakeAmount(), cmd.penaltyTarget().trim(), method,
                0, null, Instant.now(clock));
        Challenge saved = challenges.save(c);
        events.record(saved.getId(), EventType.CHALLENGE_CREATED);
        return saved;
    }

    /**
     * 본인 체크. 오늘 또는 어제(밤에 깜빡한 경우)만 허용한다.
     * 같은 날 두 번 요청이 와도 (challenge_id, check_date) 유니크 제약이 하나만 남긴다.
     */
    @Transactional
    public void checkIn(String ownerToken, LocalDate date, boolean smoked) {
        Challenge c = challenges.findByOwnerTokenForWrite(ownerToken).orElseThrow(NotFoundException::new);
        if (!c.isActive()) throw new ChallengeException("이미 끝난 도전입니다.");
        LocalDate today = today();
        if (!(date.equals(today) || date.equals(today.minusDays(1)))) {
            throw new ChallengeException("오늘이나 어제만 기록할 수 있습니다.");
        }
        if (date.isBefore(c.getStartDate()) || date.isAfter(c.endDate())) {
            throw new ChallengeException("도전 기간 밖의 날짜입니다.");
        }
        if (checks.findByChallengeIdAndCheckDate(c.getId(), date).isPresent()) {
            throw new ChallengeException(ChallengeException.Code.DUPLICATE, "이미 기록한 날입니다.");
        }
        checks.saveAndFlush(new DailyCheck(c.getId(), date, smoked, Instant.now(clock)));
        events.record(c.getId(), EventType.CHECKED_IN);
        if (smoked) {
            c.fail(date);
            events.record(c.getId(), EventType.CHALLENGE_FAILED);
        }
    }

    /** 심판 판정. "피웠다"로 판정하면 도전은 실패한다. */
    @Transactional
    public void judge(String buddyToken, LocalDate date, boolean clean) {
        Challenge c = challenges.findByBuddyTokenForWrite(buddyToken).orElseThrow(NotFoundException::new);
        if (!c.isActive()) throw new ChallengeException("이미 끝난 도전입니다.");
        DailyCheck check = checks.findByChallengeIdAndCheckDate(c.getId(), date)
                .orElseThrow(() -> new ChallengeException("그날 본인 기록이 아직 없습니다."));
        if (check.isSmoked()) throw new ChallengeException("본인이 이미 피웠다고 기록한 날입니다.");
        check.judge(clean, Instant.now(clock));
        events.record(c.getId(), EventType.VERDICT_GIVEN);
        if (!clean) {
            c.fail(date);
            events.record(c.getId(), EventType.CHALLENGE_FAILED);
        }
    }

    /** 실패 후 보증금이 약속한 곳으로 갔는지 심판이 확인한다. 돈 자체는 서비스를 거치지 않는다. */
    @Transactional
    public void confirmPenaltyPaid(String buddyToken) {
        Challenge c = byBuddy(buddyToken);
        if (c.getPenaltyConfirmedAt() != null) return; // 두 번 눌러도 한 번만 기록
        try {
            c.confirmPenaltyPaid(Instant.now(clock));
        } catch (IllegalStateException e) {
            throw new ChallengeException(e.getMessage());
        }
        events.record(c.getId(), EventType.PENALTY_CONFIRMED);
    }

    /**
     * 프리미엄 "가짜 문". 결제는 하지 않고 관심만 기록한다(사업자등록 전, 2027-03 이후 실제 결제 검토).
     */
    @Transactional
    public void recordPremiumInterest(String ownerToken) {
        Challenge c = byOwner(ownerToken);
        events.record(c.getId(), EventType.PREMIUM_INTEREST);
    }

    /**
     * 실패(또는 완주) 뒤 다시 시작. 성장 점수를 이어받되 실패였다면 3점 깎는다.
     * 실패한 경우 보증금 정산 확인 전에는 다시 시작할 수 없다(약속을 지켜야 다음 도전).
     */
    @Transactional
    public Challenge restart(String ownerToken) {
        Challenge prev = byOwner(ownerToken);
        if (prev.isActive()) throw new ChallengeException("진행 중인 도전은 다시 시작할 수 없습니다.");
        if (prev.getStatus() == ChallengeStatus.FAILED && prev.getPenaltyConfirmedAt() == null) {
            throw new ChallengeException("심판이 보증금 정산을 확인해야 다시 시작할 수 있습니다.");
        }
        if (challenges.existsByPreviousId(prev.getId())) {
            throw new ChallengeException(ChallengeException.Code.DUPLICATE, "이미 다시 시작한 도전입니다. 새 링크를 확인해 주세요.");
        }
        int points = view(prev).growthPoints();
        int carried = prev.getStatus() == ChallengeStatus.FAILED
                ? Math.max(0, points - Challenge.RELAPSE_PENALTY_POINTS) : points;
        Challenge next = new Challenge(newToken(), newToken(), prev.getNickname(), prev.getBuddyName(),
                today(), prev.getDurationDays(), prev.getStakeAmount(), prev.getPenaltyTarget(),
                prev.getVerificationMethod(), carried, prev.getId(), Instant.now(clock));
        // previous_id UNIQUE 제약이 동시 재시작을 최종적으로 막는다(flush로 이 트랜잭션 안에서 바로 확인).
        Challenge saved = challenges.saveAndFlush(next);
        events.record(saved.getId(), EventType.CHALLENGE_RESTARTED);
        return saved;
    }

    @Transactional
    public ChallengeView viewForOwner(String ownerToken) {
        return refresh(byOwner(ownerToken));
    }

    @Transactional
    public ChallengeView viewForBuddy(String buddyToken) {
        return refresh(byBuddy(buddyToken));
    }

    /** 기간이 끝났고 판정 대기가 없으면 완주 처리. 화면을 열 때 지연 처리한다(스케줄러 없이 가볍게). */
    private ChallengeView refresh(Challenge c) {
        ChallengeView v = view(c);
        if (c.isActive() && today().isAfter(c.endDate()) && v.pendingVerdicts() == 0) {
            c.complete();
            events.record(c.getId(), EventType.CHALLENGE_COMPLETED);
        }
        return v;
    }

    ChallengeView view(Challenge c) {
        List<DailyCheck> list = checks.findByChallengeIdOrderByCheckDateAsc(c.getId());
        VerificationMethod m = c.getVerificationMethod();
        int clean = (int) list.stream().filter(d -> d.isCountedClean(m)).count();
        int points = c.getCarriedPoints() + clean;
        GrowthStage stage = GrowthStage.of(points);
        LocalDate today = today();

        int streak = 0;
        for (int i = list.size() - 1; i >= 0; i--) {
            DailyCheck d = list.get(i);
            if (!d.isCountedClean(m)) break;
            if (i < list.size() - 1 && !list.get(i + 1).getCheckDate().equals(d.getCheckDate().plusDays(1))) break;
            streak++;
        }
        int pending = m == VerificationMethod.BUDDY
                ? (int) list.stream().filter(DailyCheck::isPendingVerdict).count() : 0;
        boolean checkedToday = list.stream().anyMatch(d -> d.getCheckDate().equals(today));
        LocalDate y = today.minusDays(1);
        boolean canYesterday = c.isActive() && !y.isBefore(c.getStartDate()) && !y.isAfter(c.endDate())
                && list.stream().noneMatch(d -> d.getCheckDate().equals(y));
        boolean wilted = c.getStatus() == ChallengeStatus.FAILED || (c.getPreviousId() != null && clean == 0);
        return new ChallengeView(c, list, today, clean, points, stage, stage.pointsToNext(points),
                streak, pending, checkedToday, canYesterday, wilted);
    }

    private Challenge byOwner(String token) {
        return challenges.findByOwnerToken(token).orElseThrow(NotFoundException::new);
    }

    private Challenge byBuddy(String token) {
        return challenges.findByBuddyToken(token).orElseThrow(NotFoundException::new);
    }

    private LocalDate today() {
        return LocalDate.now(clock);
    }

    /** 추측 불가능한 256비트 토큰. 링크가 곧 권한이므로 길이를 줄이지 않는다. */
    static String newToken() {
        byte[] b = new byte[32];
        RANDOM.nextBytes(b);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(b);
    }
}
