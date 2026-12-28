package com.fantastic3sum.luzcal.controller;

import com.fantastic3sum.luzcal.enums.*;
import com.fantastic3sum.luzcal.service.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class TeamController {
  private final TeamService teamService;

  @PostMapping("/teams/{team}/leave")
  public void leave(@PathVariable long team, @RequestParam(required = false) Long successor) {
    teamService.depart(team, null, successor);
  }

  @DeleteMapping("/teams/{team}/members/{member}")
  public void removeMember(@PathVariable long team, @PathVariable long member) {
    teamService.depart(team, member, null);
  }

  @PostMapping("/teams")
  public long create(@Valid @RequestBody WorkspaceDtos.TeamInput input) {
    return teamService.create(input);
  }

  @PostMapping("/join/{code}")
  public long join(@PathVariable String code) {
    return teamService.join(code);
  }

  @PutMapping("/teams/{team}/members/{member}/{role}")
  public void role(
      @PathVariable long team, @PathVariable long member, @PathVariable GroupRole role) {
    teamService.role(team, member, role);
  }

  @PutMapping("/teams/{team}/settings")
  public void settings(@PathVariable long team, @Valid @RequestBody WorkspaceDtos.Settings input) {
    teamService.configure(team, input);
  }
}
