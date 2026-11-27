package com.quitstake.challenge;

public class NotFoundException extends RuntimeException {
    public NotFoundException() { super("링크가 올바르지 않습니다."); }
}
