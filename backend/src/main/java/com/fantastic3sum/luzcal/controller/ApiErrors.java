package com.fantastic3sum.luzcal.controller;

import com.fantastic3sum.luzcal.exception.UserAlreadyExistsException;
import java.util.Map;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.*;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestControllerAdvice
public class ApiErrors {
  @ExceptionHandler(ResponseStatusException.class)
  public ResponseEntity<?> status(ResponseStatusException ex) {
    return ResponseEntity.status(ex.getStatusCode()).body(Map.of("message", ex.getReason()));
  }

  @ExceptionHandler({UserAlreadyExistsException.class, DataIntegrityViolationException.class})
  public ResponseEntity<?> duplicate(Exception ex) {
    return ResponseEntity.status(409)
        .body(Map.of("message", "This username or email is already in use"));
  }

  @ExceptionHandler(BadCredentialsException.class)
  public ResponseEntity<?> login() {
    return ResponseEntity.status(401).body(Map.of("message", "Incorrect sign-in details"));
  }
}
