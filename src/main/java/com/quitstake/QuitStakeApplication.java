package com.quitstake;

import java.time.Clock;
import java.time.ZoneId;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class QuitStakeApplication {

    public static void main(String[] args) {
        SpringApplication.run(QuitStakeApplication.class, args);
    }

    /** "오늘"의 기준은 한국 시간. 테스트에서 고정 시계로 바꿔 끼운다. */
    @Bean
    Clock clock() {
        return Clock.system(ZoneId.of("Asia/Seoul"));
    }
}
