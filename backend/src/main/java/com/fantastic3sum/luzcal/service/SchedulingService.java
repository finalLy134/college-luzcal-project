package com.fantastic3sum.luzcal.service;

import static com.fantastic3sum.luzcal.service.DomainRules.*;

import com.fantastic3sum.luzcal.entity.*;
import com.fantastic3sum.luzcal.enums.*;
import com.fantastic3sum.luzcal.repository.*;
import com.fantastic3sum.luzcal.service.WorkspaceDtos.*;
import java.time.Instant;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class SchedulingService {
  private final SwapRequestRepository swapRequestRepository;
  private final AssignmentRepository assignmentRepository;
  private final TeamService teams;
  private final NotificationService notifications;

  @Transactional
  public void tick(long team) {
    var g = teams.locked(team);
    var now = Instant.now();
    for (var s : swapRequestRepository.expiredIn(g)) {
      s.setStatus(SwapRequestStatus.EXPIRED);
      s.setResolvedAt(now);
      notifications.notify(
          s.getRequestedBy(),
          s.getAssignment().getScheduleItem(),
          NotificationType.SWAP_EXPIRED,
          "No replacement before the deadline");
    }
    var config = teams.settings(g);
    for (var a : assignmentRepository.dueIn(g)) {
      if (config.getAutoConfirmAfterMinutes() != null
          && a.getConfirmationStatus() == ConfirmationStatus.PENDING
          && !a.getAssignedAt()
              .plusSeconds(config.getAutoConfirmAfterMinutes() * 60L)
              .isAfter(now)) {
        a.setConfirmationStatus(ConfirmationStatus.CONFIRMED);
        a.setConfirmedAt(now);
      }
      if (a.getReminderSentAt() == null
          && !a.getScheduleItem()
              .getStartAt()
              .isAfter(now.plusSeconds(config.getDefaultReminderMinutesBefore() * 60L))) {
        notifications.notify(
            a.getGroupMember(),
            a.getScheduleItem(),
            NotificationType.REMINDER,
            (a.getScheduleItem().getStartAt().isAfter(now) ? "Starting soon" : "In progress")
                + " · "
                + a.getScheduleItem().getLocation());
        a.setReminderSentAt(now);
      }
    }
  }
}
