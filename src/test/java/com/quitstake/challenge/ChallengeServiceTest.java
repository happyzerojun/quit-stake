package com.quitstake.challenge;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.time.LocalDate;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.jdbc.core.JdbcTemplate;

import com.quitstake.metrics.Metrics;
import com.quitstake.metrics.MetricsService;
import com.quitstake.support.DbCleaner;

import com.quitstake.challenge.ChallengeService.CreateCommand;

@SpringBootTest
class ChallengeServiceTest {

    static final LocalDate DAY1 = LocalDate.of(2026, 12, 1);

    @TestConfiguration
    static class ClockConfig {
        @Bean @Primary MutableClock testClock() { return new MutableClock(DAY1); }
    }

    @Autowired ChallengeService service;
    @Autowired ChallengeRepository challenges;
    @Autowired DailyCheckRepository checks;
    @Autowired MutableClock clock;
    @Autowired JdbcTemplate jdbc;
    @Autowired MetricsService metrics;

    @BeforeEach
    void reset() {
        DbCleaner.clean(jdbc);
        clock.set(DAY1);
    }

    Challenge create(VerificationMethod m, int days) {
        return service.create(new CreateCommand("영준", "친구", days, 10_000, "심판에게 송금", m));
    }

    @Test
    void 심판이_확인해야_성장점수로_인정된다() {
        Challenge c = create(VerificationMethod.BUDDY, 14);
        service.checkIn(c.getOwnerToken(), DAY1, false);
        assertThat(service.viewForOwner(c.getOwnerToken()).growthPoints()).isZero();

        service.judge(c.getBuddyToken(), DAY1, true);
        ChallengeView v = service.viewForOwner(c.getOwnerToken());
        assertThat(v.growthPoints()).isEqualTo(1);
        assertThat(v.stage()).isEqualTo(GrowthStage.SPROUT);
    }

    @Test
    void 본인신고_방식은_바로_인정된다() {
        Challenge c = create(VerificationMethod.SELF, 7);
        service.checkIn(c.getOwnerToken(), DAY1, false);
        assertThat(service.viewForOwner(c.getOwnerToken()).growthPoints()).isEqualTo(1);
    }

    @Test
    void 피웠다고_기록하면_실패하고_정산확인_전엔_재시작_불가() {
        Challenge c = create(VerificationMethod.BUDDY, 14);
        service.checkIn(c.getOwnerToken(), DAY1, true);

        assertThat(challenges.findById(c.getId()).orElseThrow().getStatus()).isEqualTo(ChallengeStatus.FAILED);
        assertThatThrownBy(() -> service.restart(c.getOwnerToken()))
                .isInstanceOf(ChallengeException.class).hasMessageContaining("정산");
    }

    @Test
    void 재시작하면_성장점수가_3점_깎인채_이어진다() {
        Challenge c = create(VerificationMethod.SELF, 14);
        for (int i = 0; i < 5; i++) {
            service.checkIn(c.getOwnerToken(), DAY1.plusDays(i), false);
            clock.plusDays(1);
        }
        service.checkIn(c.getOwnerToken(), DAY1.plusDays(5), true);
        service.confirmPenaltyPaid(c.getBuddyToken());

        Challenge next = service.restart(c.getOwnerToken());
        ChallengeView v = service.viewForOwner(next.getOwnerToken());
        assertThat(v.growthPoints()).isEqualTo(2); // 5 - 3
        assertThat(v.wilted()).isTrue();           // 다시 자라기 전까지 시든 상태
        assertThat(next.getOwnerToken()).isNotEqualTo(c.getOwnerToken());
    }

    @Test
    void 심판이_피웠음으로_판정하면_실패한다() {
        Challenge c = create(VerificationMethod.BUDDY, 14);
        service.checkIn(c.getOwnerToken(), DAY1, false);
        service.judge(c.getBuddyToken(), DAY1, false);
        assertThat(challenges.findById(c.getId()).orElseThrow().getStatus()).isEqualTo(ChallengeStatus.FAILED);
    }

    @Test
    void 오늘과_어제만_기록할_수_있다() {
        Challenge c = create(VerificationMethod.SELF, 14);
        clock.plusDays(3);
        assertThatThrownBy(() -> service.checkIn(c.getOwnerToken(), DAY1, false))
                .isInstanceOf(ChallengeException.class);
        service.checkIn(c.getOwnerToken(), DAY1.plusDays(2), false); // 어제
    }

    @Test
    void 같은날_두번_기록은_거절된다() {
        Challenge c = create(VerificationMethod.SELF, 14);
        service.checkIn(c.getOwnerToken(), DAY1, false);
        assertThatThrownBy(() -> service.checkIn(c.getOwnerToken(), DAY1, false))
                .isInstanceOf(ChallengeException.class);
    }

    /** 따닥 클릭: 앱 레벨 중복 확인을 둘 다 통과해도 유니크 제약이 1건만 남긴다. */
    @Test
    void 동시에_두번_눌러도_기록은_하나만_남는다() throws Exception {
        Challenge c = create(VerificationMethod.SELF, 14);
        ExecutorService pool = Executors.newFixedThreadPool(8);
        CountDownLatch start = new CountDownLatch(1);
        Callable<Boolean> task = () -> {
            start.await();
            try { service.checkIn(c.getOwnerToken(), DAY1, false); return true; }
            catch (RuntimeException e) { return false; }
        };
        Future<?>[] fs = new Future<?>[8];
        for (int i = 0; i < 8; i++) fs[i] = pool.submit(task);
        start.countDown();
        int ok = 0;
        for (Future<?> f : fs) if ((Boolean) f.get()) ok++;
        pool.shutdown();

        assertThat(ok).isEqualTo(1);
        assertThat(checks.findByChallengeIdOrderByCheckDateAsc(c.getId())).hasSize(1);
    }

    @Test
    void 기간이_지나고_대기가_없으면_완주처리된다() {
        Challenge c = create(VerificationMethod.SELF, 7);
        for (int i = 0; i < 7; i++) {
            service.checkIn(c.getOwnerToken(), DAY1.plusDays(i), false);
            clock.plusDays(1);
        }
        service.viewForOwner(c.getOwnerToken());
        assertThat(challenges.findById(c.getId()).orElseThrow().getStatus()).isEqualTo(ChallengeStatus.COMPLETED);
    }

    @Test
    void 없는_링크는_NotFound() {
        assertThatThrownBy(() -> service.viewForOwner("nope")).isInstanceOf(NotFoundException.class);
    }

    @Test
    void 재시작을_두번_해도_새_도전은_하나() {
        Challenge c = create(VerificationMethod.SELF, 14);
        service.checkIn(c.getOwnerToken(), DAY1, true);
        service.confirmPenaltyPaid(c.getBuddyToken());
        service.restart(c.getOwnerToken());
        assertThatThrownBy(() -> service.restart(c.getOwnerToken()))
                .isInstanceOf(ChallengeException.class)
                .extracting("code").isEqualTo(ChallengeException.Code.DUPLICATE);
        assertThat(challenges.count()).isEqualTo(2);
    }

    @Test
    void 정산확인을_두번_눌러도_이벤트는_한번() {
        Challenge c = create(VerificationMethod.SELF, 14);
        service.checkIn(c.getOwnerToken(), DAY1, true);
        service.confirmPenaltyPaid(c.getBuddyToken());
        service.confirmPenaltyPaid(c.getBuddyToken());
        assertThat(jdbc.queryForObject("select count(*) from event_log where type='PENALTY_CONFIRMED'", Long.class)).isEqualTo(1);
    }

    @Test
    void 지표는_이벤트에서_계산된다() {
        Challenge a = create(VerificationMethod.SELF, 7);
        Challenge b = create(VerificationMethod.SELF, 7);
        service.checkIn(b.getOwnerToken(), DAY1, true);
        service.confirmPenaltyPaid(b.getBuddyToken());
        service.recordPremiumInterest(a.getOwnerToken());
        service.recordPremiumInterest(a.getOwnerToken()); // 같은 도전 두 번 클릭은 1로 센다
        for (int i = 0; i < 7; i++) {
            service.checkIn(a.getOwnerToken(), DAY1.plusDays(i), false);
            clock.plusDays(1);
        }
        service.viewForOwner(a.getOwnerToken()); // 기간 종료 → 완주 처리

        Metrics m = metrics.current();
        assertThat(m.challengesCreated()).isEqualTo(2);
        assertThat(m.completed()).isEqualTo(1);
        assertThat(m.failed()).isEqualTo(1);
        assertThat(m.completionRate()).isEqualTo(0.5);
        assertThat(m.penaltyRate()).isEqualTo(1.0);
        assertThat(m.premiumRate()).isEqualTo(0.5);
    }

    /** 업무가 롤백되면 이벤트도 같이 사라진다(규칙 위반으로 실패한 기록은 지표에 안 남음). */
    @Test
    void 실패한_요청은_이벤트를_남기지_않는다() {
        Challenge c = create(VerificationMethod.SELF, 14);
        service.checkIn(c.getOwnerToken(), DAY1, false);
        assertThatThrownBy(() -> service.checkIn(c.getOwnerToken(), DAY1, false)).isInstanceOf(ChallengeException.class);
        assertThat(jdbc.queryForObject("select count(*) from event_log where type='CHECKED_IN'", Long.class)).isEqualTo(1);
    }

    @Test
    void DB_CHECK_제약이_범위밖_보증금을_막는다() {
        assertThatThrownBy(() -> service.create(new CreateCommand("a", "b", 14, 500, "x", VerificationMethod.SELF)))
                .isInstanceOf(org.springframework.dao.DataIntegrityViolationException.class);
    }

    @Test
    void 성장단계_경계값() {
        assertThat(GrowthStage.of(0)).isEqualTo(GrowthStage.SEED);
        assertThat(GrowthStage.of(6)).isEqualTo(GrowthStage.SEEDLING);
        assertThat(GrowthStage.of(7)).isEqualTo(GrowthStage.SAPLING);
        assertThat(GrowthStage.of(30)).isEqualTo(GrowthStage.FOREST);
        assertThat(GrowthStage.FOREST.pointsToNext(40)).isZero();
    }

}
