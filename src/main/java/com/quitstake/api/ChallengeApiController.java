package com.quitstake.api;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.quitstake.challenge.Challenge;
import com.quitstake.challenge.ChallengeService;
import com.quitstake.challenge.ChallengeService.CreateCommand;
import com.quitstake.metrics.AdminKey;
import com.quitstake.metrics.Metrics;
import com.quitstake.metrics.MetricsService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/api/v1")
@Validated
public class ChallengeApiController {

    private final ChallengeService service;
    private final MetricsService metrics;
    private final AdminKey adminKey;

    public ChallengeApiController(ChallengeService service, MetricsService metrics, AdminKey adminKey) {
        this.service = service;
        this.metrics = metrics;
        this.adminKey = adminKey;
    }

    @PostMapping("/challenges")
    @ResponseStatus(HttpStatus.CREATED)
    public ChallengeResponse create(@Valid @RequestBody ApiRequests.CreateChallenge req) {
        Challenge c = service.create(new CreateCommand(req.nickname(), req.buddyName(), req.durationDays(),
                req.stakeAmount(), req.penaltyTarget(), req.verificationMethod()));
        return ChallengeResponse.forOwner(service.viewForOwner(c.getOwnerToken()));
    }

    @GetMapping("/challenges/{ownerToken}")
    public ChallengeResponse get(@PathVariable String ownerToken) {
        return ChallengeResponse.forOwner(service.viewForOwner(ownerToken));
    }

    @PostMapping("/challenges/{ownerToken}/checkins")
    @ResponseStatus(HttpStatus.CREATED)
    public ChallengeResponse checkIn(@PathVariable String ownerToken, @Valid @RequestBody ApiRequests.CheckIn req) {
        service.checkIn(ownerToken, req.date(), req.smoked());
        return ChallengeResponse.forOwner(service.viewForOwner(ownerToken));
    }

    @PostMapping("/challenges/{ownerToken}/restart")
    @ResponseStatus(HttpStatus.CREATED)
    public ChallengeResponse restart(@PathVariable String ownerToken) {
        Challenge next = service.restart(ownerToken);
        return ChallengeResponse.forOwner(service.viewForOwner(next.getOwnerToken()));
    }

    /** 목업: 결제하지 않고 관심만 기록한다. */
    @PostMapping("/challenges/{ownerToken}/premium-interest")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public void premiumInterest(@PathVariable String ownerToken) {
        service.recordPremiumInterest(ownerToken);
    }

    @GetMapping("/buddy/{buddyToken}")
    public ChallengeResponse buddy(@PathVariable String buddyToken) {
        return ChallengeResponse.forBuddy(service.viewForBuddy(buddyToken));
    }

    @PostMapping("/buddy/{buddyToken}/verdicts")
    public ChallengeResponse verdict(@PathVariable String buddyToken, @Valid @RequestBody ApiRequests.Verdict req) {
        service.judge(buddyToken, req.date(), req.clean());
        return ChallengeResponse.forBuddy(service.viewForBuddy(buddyToken));
    }

    @PostMapping("/buddy/{buddyToken}/penalty-confirmation")
    public ChallengeResponse penalty(@PathVariable String buddyToken) {
        service.confirmPenaltyPaid(buddyToken);
        return ChallengeResponse.forBuddy(service.viewForBuddy(buddyToken));
    }

    @GetMapping("/admin/metrics")
    public ResponseEntity<?> adminMetrics(@RequestHeader(value = "X-Admin-Key", required = false) String key) {
        if (!adminKey.matches(key)) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(new ApiError("UNAUTHORIZED", "관리자 키가 없거나 맞지 않습니다."));
        }
        Metrics m = metrics.current();
        return ResponseEntity.ok(m);
    }
}
