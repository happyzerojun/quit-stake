package com.quitstake.api;

/** 모든 API 오류의 공통 형식. */
public record ApiError(String code, String message) {}
