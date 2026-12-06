package com.quitstake.metrics;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** 운영 지표 화면 키 확인. 키가 설정되지 않았으면 아무도 못 연다. 비교는 시간 차이로 키를 추측할 수 없게 상수 시간으로. */
@Component
public class AdminKey {

    private final byte[] key;

    public AdminKey(@Value("${quitstake.admin-key:}") String key) {
        this.key = key == null ? new byte[0] : key.getBytes(StandardCharsets.UTF_8);
    }

    public boolean matches(String candidate) {
        if (key.length == 0 || candidate == null) return false;
        return MessageDigest.isEqual(key, candidate.getBytes(StandardCharsets.UTF_8));
    }
}
