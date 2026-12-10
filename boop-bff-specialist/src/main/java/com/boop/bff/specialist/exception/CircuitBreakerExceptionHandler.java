package com.boop.bff.specialist.exception;

import com.boop.exception.HttpErrorInfo;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class CircuitBreakerExceptionHandler {

    @ExceptionHandler(CallNotPermittedException.class)
    ResponseEntity<HttpErrorInfo> handleCallNotPermitted(CallNotPermittedException exception) {
        return new ResponseEntity<>(
                new HttpErrorInfo(HttpStatus.SERVICE_UNAVAILABLE, "Downstream service is unavailable (circuit breaker open)"),
                HttpStatus.SERVICE_UNAVAILABLE);
    }
}
