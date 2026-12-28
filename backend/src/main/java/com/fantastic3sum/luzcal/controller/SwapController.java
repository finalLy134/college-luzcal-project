package com.fantastic3sum.luzcal.controller;

import com.fantastic3sum.luzcal.enums.*;
import com.fantastic3sum.luzcal.service.*;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class SwapController {
  private final SwapService swapService;

  @PostMapping("/teams/{team}/assignments/{id}/swap")
  public void offer(@PathVariable long team, @PathVariable long id) {
    swapService.offer(team, id);
  }

  @PostMapping("/teams/{team}/swaps/{id}/accept")
  public void accept(@PathVariable long team, @PathVariable long id) {
    swapService.accept(team, id);
  }
}
