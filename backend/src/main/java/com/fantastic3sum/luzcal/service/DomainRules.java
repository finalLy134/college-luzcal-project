package com.fantastic3sum.luzcal.service;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

final class DomainRules {
  private DomainRules() {}

  static ResponseStatusException invalid(String message) {
    return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
  }

  static ResponseStatusException missing(String message) {
    return new ResponseStatusException(HttpStatus.NOT_FOUND, message);
  }

  static ResponseStatusException conflict(String message) {
    return new ResponseStatusException(HttpStatus.CONFLICT, message);
  }

  static void allowed(boolean ok) {
    if (!ok) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Permission denied");
  }
}
