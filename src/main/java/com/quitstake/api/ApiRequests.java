package com.quitstake.api;

import java.time.LocalDate;

import com.quitstake.challenge.VerificationMethod;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** API 요청 본문. 화면 폼과 같은 범위를 쓴다(DB CHECK 제약과도 일치). */
public final class ApiRequests {
    private ApiRequests() {}

    public record CreateChallenge(
            @NotBlank @Size(max = 30) String nickname,
            @NotBlank @Size(max = 30) String buddyName,
            @Min(7) @Max(90) int durationDays,
            @Min(1_000) @Max(100_000) int stakeAmount,
            @NotBlank @Size(max = 100) String penaltyTarget,
            VerificationMethod verificationMethod) {}

    public record CheckIn(@NotNull LocalDate date, @NotNull Boolean smoked) {}

    public record Verdict(@NotNull LocalDate date, @NotNull Boolean clean) {}
}
