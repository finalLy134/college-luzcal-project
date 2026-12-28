package com.fantastic3sum.luzcal.service;

import com.fantastic3sum.luzcal.repository.GroupMemberRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.*;
import org.springframework.stereotype.Component;

@Component
@EnableScheduling
@RequiredArgsConstructor
public class ScheduleClock {
  private final SchedulingService scheduling;
  private final GroupMemberRepository members;

  @Scheduled(fixedDelay = 10000)
  public void update() {
    for (long team : members.ownedGroupIds()) scheduling.tick(team);
  }
}
