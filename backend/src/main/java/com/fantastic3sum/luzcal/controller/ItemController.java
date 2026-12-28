package com.fantastic3sum.luzcal.controller;

import com.fantastic3sum.luzcal.enums.*;
import com.fantastic3sum.luzcal.service.*;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class ItemController {
  private final ItemService itemService;

  @PostMapping("/teams/{team}/items")
  public long createItem(
      @PathVariable long team, @Valid @RequestBody WorkspaceDtos.ItemInput input) {
    return itemService.save(team, null, input);
  }

  @PutMapping("/teams/{team}/items/{id}")
  public long updateItem(
      @PathVariable long team,
      @PathVariable long id,
      @Valid @RequestBody WorkspaceDtos.ItemInput input) {
    return itemService.save(team, id, input);
  }

  @DeleteMapping("/teams/{team}/items/{id}")
  public void delete(@PathVariable long team, @PathVariable long id) {
    itemService.delete(team, id);
  }

  @PostMapping("/teams/{team}/items/{id}/remind")
  public void remind(@PathVariable long team, @PathVariable long id) {
    itemService.remind(team, id);
  }
}
