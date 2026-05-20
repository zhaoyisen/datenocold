package com.datenocold.server.error;

import com.datenocold.server.api.Dtos;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class GlobalExceptionHandler {
    @ExceptionHandler(ApiException.class)
    public ResponseEntity<Dtos.ErrorResponse> handleApi(ApiException error) {
        return ResponseEntity
                .status(error.getStatus())
                .body(new Dtos.ErrorResponse(error.getCode(), error.getMessage()));
    }

    @ExceptionHandler({MethodArgumentNotValidException.class, BindException.class})
    public ResponseEntity<Dtos.ErrorResponse> handleValidation(Exception error) {
        return ResponseEntity
                .badRequest()
                .body(new Dtos.ErrorResponse("VALIDATION_FAILED", "Request parameters are incomplete or invalid."));
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Dtos.ErrorResponse> handleUnknown(Exception error) {
        return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(new Dtos.ErrorResponse("INTERNAL_ERROR", "Server failed to process the request."));
    }
}
