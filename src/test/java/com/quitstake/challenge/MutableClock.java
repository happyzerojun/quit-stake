package com.quitstake.challenge;

import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;

/** 테스트에서 "하루 지나기"를 흉내 내는 시계. */
class MutableClock extends Clock {
    private static final ZoneId SEOUL = ZoneId.of("Asia/Seoul");
    private Instant now;

    MutableClock(LocalDate date) { set(date); }

    void set(LocalDate date) { now = date.atTime(12, 0).atZone(SEOUL).toInstant(); }
    void plusDays(long d) { now = now.plusSeconds(86_400 * d); }

    @Override public ZoneId getZone() { return SEOUL; }
    @Override public Clock withZone(ZoneId zone) { return this; }
    @Override public Instant instant() { return now; }
}
