package com.quitstake.web;

import com.quitstake.challenge.VerificationMethod;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public class CreateForm {
    @NotBlank @Size(max = 30) private String nickname;
    @NotBlank @Size(max = 30) private String buddyName;
    @Min(7) @Max(90) private int durationDays = 14;
    @Min(1_000) @Max(100_000) private int stakeAmount = 10_000;
    @NotBlank @Size(max = 100) private String penaltyTarget = "심판에게 송금";
    @NotNull private VerificationMethod verificationMethod = VerificationMethod.BUDDY;

    public String getNickname() { return nickname; }
    public void setNickname(String v) { nickname = v; }
    public String getBuddyName() { return buddyName; }
    public void setBuddyName(String v) { buddyName = v; }
    public int getDurationDays() { return durationDays; }
    public void setDurationDays(int v) { durationDays = v; }
    public int getStakeAmount() { return stakeAmount; }
    public void setStakeAmount(int v) { stakeAmount = v; }
    public String getPenaltyTarget() { return penaltyTarget; }
    public void setPenaltyTarget(String v) { penaltyTarget = v; }
    public VerificationMethod getVerificationMethod() { return verificationMethod; }
    public void setVerificationMethod(VerificationMethod v) { verificationMethod = v; }
}
