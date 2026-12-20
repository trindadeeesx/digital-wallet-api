package com.trindade.wallet.web;

import com.trindade.wallet.shared.BadRequestException;
import com.trindade.wallet.shared.BusinessRuleException;
import com.trindade.wallet.shared.ConflictException;
import com.trindade.wallet.shared.NotFoundException;
import com.trindade.wallet.shared.WalletException;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * Every error is an RFC 9457 Problem Details document with a stable {@code code}.
 * Framework errors (validation, missing header, bad JSON) come from the base class.
 */
@Slf4j
@RestControllerAdvice
class ApiExceptionHandler extends ResponseEntityExceptionHandler {

    @ExceptionHandler(WalletException.class)
    ProblemDetail handle(WalletException e) {
        HttpStatus status = switch (e) {
            case NotFoundException ignored -> HttpStatus.NOT_FOUND;
            case ConflictException ignored -> HttpStatus.CONFLICT;
            case BadRequestException ignored -> HttpStatus.BAD_REQUEST;
            case BusinessRuleException ignored -> HttpStatus.UNPROCESSABLE_CONTENT;
            default -> HttpStatus.INTERNAL_SERVER_ERROR;
        };
        return problem(status, e.code(), e.getMessage());
    }

    /** A unique index caught a duplicate that slipped past the checks (two sign-ups at once). */
    @ExceptionHandler(DataIntegrityViolationException.class)
    ProblemDetail handle(DataIntegrityViolationException e) {
        log.warn("Integrity violation: {}", e.getMostSpecificCause().getMessage());
        return problem(HttpStatus.CONFLICT, "CONFLICT", "The request conflicts with existing data");
    }

    private static ProblemDetail problem(HttpStatus status, String code, String detail) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
        problem.setProperty("code", code);
        return problem;
    }
}
