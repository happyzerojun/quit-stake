package com.quitstake.challenge;

/** 사용자에게 그대로 보여 줄 수 있는 업무 규칙 위반. */
public class ChallengeException extends RuntimeException {
    public ChallengeException(String message) { super(message); }
}
