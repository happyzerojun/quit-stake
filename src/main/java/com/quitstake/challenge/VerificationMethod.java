package com.quitstake.challenge;

/**
 * 흡연 여부 확인 방법. 기본값은 BUDDY(친구 심판).
 * 나중에 사진·검사키트 인증을 붙일 때 값만 추가한다.
 */
public enum VerificationMethod {
    /** 본인이 체크하고, 심판(친구)이 확인해야 그날이 인정된다. */
    BUDDY("친구 심판 확인"),
    /** 본인 체크만으로 인정. 검증력은 가장 약하다. */
    SELF("본인 신고만");

    private final String label;

    VerificationMethod(String label) { this.label = label; }

    public String getLabel() { return label; }
}
