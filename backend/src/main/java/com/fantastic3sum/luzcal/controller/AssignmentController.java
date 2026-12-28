package com.fantastic3sum.luzcal.controller;

import com.fantastic3sum.luzcal.enums.*;
import com.fantastic3sum.luzcal.service.*;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class AssignmentController {
  private final ItemService itemService;

  @PutMapping("/teams/{team}/assignments/{id}/{status}")
  public void confirm(
      @PathVariable long team, @PathVariable long id, @PathVariable ConfirmationStatus status) {
    itemService.confirm(team, id, status);
  }
}
