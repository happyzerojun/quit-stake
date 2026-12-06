package com.quitstake.api;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import com.quitstake.challenge.ChallengeException;
import com.quitstake.challenge.NotFoundException;

/** API 전용 오류 변환. 모든 오류를 {code, message}로 통일하고, 내부 예외 메시지는 내보내지 않는다. */
@RestControllerAdvice(assignableTypes = ChallengeApiController.class)
public class ApiErrorHandler {

    private static final Logger log = LoggerFactory.getLogger(ApiErrorHandler.class);

    @ExceptionHandler(ChallengeException.class)
    ResponseEntity<ApiError> rule(ChallengeException e) {
        return status(HttpStatus.CONFLICT, e.getCode().name(), e.getMessage());
    }

    @ExceptionHandler(NotFoundException.class)
    ResponseEntity<ApiError> notFound(NotFoundException e) {
        return status(HttpStatus.NOT_FOUND, "NOT_FOUND", e.getMessage());
    }

    @ExceptionHandler({MethodArgumentNotValidException.class, HttpMessageNotReadableException.class})
    ResponseEntity<ApiError> invalid(Exception e) {
        return status(HttpStatus.BAD_REQUEST, "VALIDATION_FAILED", "입력값을 확인해 주세요.");
    }

    /** 같은 날 동시 기록, 동시 재시작. 트랜잭션은 롤백되고 먼저 들어온 요청만 남는다. */
    @ExceptionHandler(DataIntegrityViolationException.class)
    ResponseEntity<ApiError> duplicate(DataIntegrityViolationException e) {
        log.info("unique/check constraint rejected a write: {}", e.getMostSpecificCause().getClass().getSimpleName());
        return status(HttpStatus.CONFLICT, "DUPLICATE", "이미 처리된 요청입니다.");
    }

    @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
    ResponseEntity<ApiError> concurrent() {
        return status(HttpStatus.CONFLICT, "CONCURRENT_UPDATE", "다른 사람이 방금 바꿨습니다. 새로고침 후 다시 해 주세요.");
    }

    private static ResponseEntity<ApiError> status(HttpStatus s, String code, String message) {
        return ResponseEntity.status(s).body(new ApiError(code, message));
    }
}
