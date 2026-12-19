package com.finmate.FinMate.controller;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

@RestControllerAdvice(assignableTypes = {DashboardApiController.class, FamilyApiController.class})
public class ApiExceptionHandler {

    @ExceptionHandler(Throwable.class)
    public ResponseEntity<Map<String, Object>> handleApiThrowable(Throwable ex, HttpServletRequest request) {
        String uri = request != null ? request.getRequestURI() : "";
        System.err.println("❌ Unhandled error at " + uri + ": " + ex.getClass().getName() + " - " + ex.getMessage());
        ex.printStackTrace();
        String msg = ex.getMessage() != null ? ex.getMessage() : ex.getClass().getSimpleName();
        return ResponseEntity.status(500).body(Map.of(
                "error", ex.getClass().getSimpleName() + ": " + msg,
                "path", uri
        ));
    }
}
