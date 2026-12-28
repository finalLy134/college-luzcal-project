package com.fantastic3sum.luzcal.controller;

import com.fantastic3sum.luzcal.enums.*;
import com.fantastic3sum.luzcal.service.*;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class NotificationController {
  private final NotificationService notificationService;

  @PostMapping("/notifications/read")
  public void read() {
    notificationService.read();
  }
}
