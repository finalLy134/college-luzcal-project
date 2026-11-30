package com.fantastic3sum.luzcal.service;

import jakarta.persistence.EntityManager;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.*;
import org.springframework.stereotype.Component;

@Component
@EnableScheduling
@RequiredArgsConstructor
public class ScheduleClock {
  private final Workspace workspace;
  private final EntityManager db;

  @Scheduled(fixedDelay = 10000)
  public void update() {
    for (long team : db.createQuery("select m.group.id from GroupMember m where m.role=OWNER and m.leftAt is null", Long.class).getResultList())
      workspace.tick(team);
  }
}
