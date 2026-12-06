package com.quitstake.challenge;

/** 사용자에게 그대로 보여 줄 수 있는 업무 규칙 위반. code는 API 오류 코드가 된다. */
public class ChallengeException extends RuntimeException {

    public enum Code { RULE_VIOLATION, DUPLICATE }

    private final Code code;

    public ChallengeException(String message) { this(Code.RULE_VIOLATION, message); }

    public ChallengeException(Code code, String message) {
        super(message);
        this.code = code;
    }

    public Code getCode() { return code; }
}
