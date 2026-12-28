package com.fantastic3sum.luzcal.controller;

import com.fantastic3sum.luzcal.enums.*;
import com.fantastic3sum.luzcal.service.*;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class WorkspaceQueryController {
  private final WorkspaceQueryService workspaceQueryService;

  @GetMapping("/workspace")
  public WorkspaceDtos.View view() {
    return workspaceQueryService.view();
  }
}
