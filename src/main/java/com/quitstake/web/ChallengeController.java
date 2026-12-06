package com.quitstake.web;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.quitstake.challenge.Challenge;
import com.quitstake.challenge.ChallengeService;
import com.quitstake.challenge.ChallengeService.CreateCommand;
import com.quitstake.challenge.VerificationMethod;
import com.quitstake.metrics.AdminKey;
import com.quitstake.metrics.MetricsService;

import jakarta.validation.Valid;

/**
 * 로그인 없이 링크로 권한을 나눈다. /c/{ownerToken}은 본인, /b/{buddyToken}은 심판.
 * 5명 수동 검증용 MVP라 이 정도로 충분하다. 링크가 새면 권한도 샌다는 약점은 README에 적었다.
 */
@Controller
public class ChallengeController {

    private final ChallengeService service;
    private final MetricsService metrics;
    private final AdminKey adminKey;

    public ChallengeController(ChallengeService service, MetricsService metrics, AdminKey adminKey) {
        this.service = service;
        this.metrics = metrics;
        this.adminKey = adminKey;
    }

    @GetMapping("/")
    public String home(Model model) {
        model.addAttribute("form", new CreateForm());
        model.addAttribute("methods", VerificationMethod.values());
        return "home";
    }

    @PostMapping("/challenges")
    public String create(@Valid @ModelAttribute("form") CreateForm form, BindingResult binding, Model model) {
        if (binding.hasErrors()) {
            model.addAttribute("methods", VerificationMethod.values());
            return "home";
        }
        Challenge c = service.create(new CreateCommand(form.getNickname(), form.getBuddyName(),
                form.getDurationDays(), form.getStakeAmount(), form.getPenaltyTarget(), form.getVerificationMethod()));
        return "redirect:/c/" + c.getOwnerToken();
    }

    @GetMapping("/c/{token}")
    public String owner(@PathVariable String token, Model model) {
        model.addAttribute("v", service.viewForOwner(token));
        return "owner";
    }

    @PostMapping("/c/{token}/checkins")
    public String checkIn(@PathVariable String token,
                          @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                          @RequestParam boolean smoked, RedirectAttributes ra) {
        service.checkIn(token, date, smoked);
        ra.addFlashAttribute("msg", smoked ? "기록했습니다. 보증금 약속을 지켜 주세요." : "기록했습니다. 심판 확인을 기다립니다.");
        return "redirect:/c/" + token;
    }

    @GetMapping("/c/{token}/confirm-smoked")
    public String confirmSmoked(@PathVariable String token, Model model) {
        model.addAttribute("v", service.viewForOwner(token));
        return "confirm-smoked";
    }

    /** 프리미엄 가짜 문: 결제 없이 관심만 기록하고 안내 화면을 보여 준다. */
    @PostMapping("/c/{token}/premium")
    public String premium(@PathVariable String token, Model model) {
        service.recordPremiumInterest(token);
        model.addAttribute("token", token);
        return "premium";
    }

    @GetMapping("/admin/metrics")
    public String adminForm() {
        return "admin-login";
    }

    /** 키는 URL에 남지 않도록 POST 본문으로 받는다. */
    @PostMapping("/admin/metrics")
    public String adminMetrics(@RequestParam(defaultValue = "") String key, Model model,
                               jakarta.servlet.http.HttpServletResponse response) {
        if (!adminKey.matches(key)) {
            response.setStatus(401);
            model.addAttribute("error", true);
            return "admin-login";
        }
        model.addAttribute("m", metrics.current());
        return "admin-metrics";
    }

    @PostMapping("/c/{token}/restart")
    public String restart(@PathVariable String token) {
        Challenge next = service.restart(token);
        return "redirect:/c/" + next.getOwnerToken();
    }

    @GetMapping("/b/{token}")
    public String buddy(@PathVariable String token, Model model) {
        model.addAttribute("v", service.viewForBuddy(token));
        return "buddy";
    }

    @PostMapping("/b/{token}/verdicts")
    public String judge(@PathVariable String token,
                        @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
                        @RequestParam boolean clean, RedirectAttributes ra) {
        service.judge(token, date, clean);
        ra.addFlashAttribute("msg", "판정을 저장했습니다.");
        return "redirect:/b/" + token;
    }

    @PostMapping("/b/{token}/penalty-paid")
    public String penaltyPaid(@PathVariable String token, RedirectAttributes ra) {
        service.confirmPenaltyPaid(token);
        ra.addFlashAttribute("msg", "보증금 정산을 확인했습니다.");
        return "redirect:/b/" + token;
    }
}
