package com.fantastic3sum.luzcal.controller;

import com.fantastic3sum.luzcal.enums.*;
import com.fantastic3sum.luzcal.service.Workspace;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class WorkspaceController {
  private final Workspace workspace;

  @GetMapping("/workspace")
  public Workspace.View view() {
    return workspace.view();
  }

  @PostMapping("/teams/{team}/leave")
  public void leave(@PathVariable long team, @RequestParam(required=false) Long successor) {
    workspace.depart(team,null,successor);
  }

  @DeleteMapping("/teams/{team}/members/{member}")
  public void removeMember(@PathVariable long team, @PathVariable long member) {
    workspace.depart(team,member,null);
  }

  @PostMapping("/teams")
  public long create(@Valid @RequestBody Workspace.TeamInput input) {
    return workspace.create(input);
  }

  @PostMapping("/join/{code}")
  public long join(@PathVariable String code) {
    return workspace.join(code);
  }

  @PutMapping("/teams/{team}/members/{member}/{role}")
  public void role(
      @PathVariable long team, @PathVariable long member, @PathVariable GroupRole role) {
    workspace.role(team, member, role);
  }

  @PutMapping("/teams/{team}/settings")
  public void settings(@PathVariable long team, @Valid @RequestBody Workspace.Settings input) {
    workspace.configure(team, input);
  }

  @PostMapping("/teams/{team}/items")
  public long createItem(@PathVariable long team, @Valid @RequestBody Workspace.ItemInput input) {
    return workspace.save(team, null, input);
  }

  @PutMapping("/teams/{team}/items/{id}")
  public long updateItem(
      @PathVariable long team,
      @PathVariable long id,
      @Valid @RequestBody Workspace.ItemInput input) {
    return workspace.save(team, id, input);
  }

  @DeleteMapping("/teams/{team}/items/{id}")
  public void delete(@PathVariable long team, @PathVariable long id) {
    workspace.delete(team, id);
  }

  @PostMapping("/teams/{team}/items/{id}/remind")
  public void remind(@PathVariable long team, @PathVariable long id) {
    workspace.remind(team, id);
  }

  @PutMapping("/teams/{team}/assignments/{id}/{status}")
  public void confirm(
      @PathVariable long team, @PathVariable long id, @PathVariable ConfirmationStatus status) {
    workspace.confirm(team, id, status);
  }

  @PostMapping("/teams/{team}/assignments/{id}/swap")
  public void offer(@PathVariable long team, @PathVariable long id) {
    workspace.offer(team, id);
  }

  @PostMapping("/teams/{team}/swaps/{id}/accept")
  public void accept(@PathVariable long team, @PathVariable long id) {
    workspace.accept(team, id);
  }

  @PostMapping("/notifications/read")
  public void read() {
    workspace.read();
  }
}
