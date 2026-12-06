package com.quitstake.web;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;

import com.quitstake.challenge.ChallengeException;
import com.quitstake.challenge.NotFoundException;

/** 화면(Thymeleaf) 컨트롤러 전용. API 오류는 api.ApiErrorHandler가 JSON으로 처리한다. */
@ControllerAdvice(assignableTypes = ChallengeController.class)
public class ErrorAdvice {

    @ExceptionHandler(ChallengeException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public String rule(ChallengeException e, Model model) {
        model.addAttribute("message", e.getMessage());
        return "error-page";
    }

    /** 동시에 두 번 눌러 유니크 제약에 걸린 경우. 트랜잭션은 롤백되고 먼저 들어온 기록만 남는다. */
    @ExceptionHandler(DataIntegrityViolationException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public String duplicate(Model model) {
        model.addAttribute("message", "이미 기록한 날입니다.");
        return "error-page";
    }

    /** 본인과 심판이 동시에 도전 상태를 바꾼 경우(@Version 충돌). */
    @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
    @ResponseStatus(HttpStatus.CONFLICT)
    public String conflict(Model model) {
        model.addAttribute("message", "다른 사람이 방금 바꿨습니다. 새로고침 후 다시 해 주세요.");
        return "error-page";
    }

    @ExceptionHandler(NotFoundException.class)
    @ResponseStatus(HttpStatus.NOT_FOUND)
    public String notFound(NotFoundException e, Model model) {
        model.addAttribute("message", e.getMessage());
        return "error-page";
    }
}
