package com.quitstake.support;

import org.springframework.jdbc.core.JdbcTemplate;

/** 테스트끼리 같은 인메모리 DB를 쓰므로, 외래 키 순서대로 지운다. */
public final class DbCleaner {
    private DbCleaner() {}

    public static void clean(JdbcTemplate jdbc) {
        jdbc.update("delete from event_log");
        jdbc.update("delete from daily_check");
        jdbc.update("update challenge set previous_id = null");
        jdbc.update("delete from challenge");
    }
}
