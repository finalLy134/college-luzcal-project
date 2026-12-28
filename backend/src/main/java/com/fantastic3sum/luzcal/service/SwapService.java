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
public class SwapService {
  private final SwapRequestRepository swapRequestRepository;
  private final AssignmentService assignments;
  private final TeamService teams;
  private final NotificationService notifications;

  @Transactional
  public void offer(long team, long id) {
    var g = teams.locked(team);
    var by = teams.actor(g);
    var a = assignments.seat(team, id);
    var i = a.getScheduleItem();
    allowed(a.getGroupMember().getId().equals(by.getId()));
    var expiry = i.getStartAt().minusSeconds(3600);
    if (!expiry.isAfter(Instant.now())) throw conflict("Swaps close one hour before start");
    if (!swapRequestRepository.findByAssignmentAndStatus(a, SwapRequestStatus.PENDING).isEmpty())
      throw conflict("Swap already open");
    var s = new SwapRequest();
    s.setAssignment(a);
    s.setRequestedBy(by);
    s.setExpiresAt(expiry);
    swapRequestRepository.save(s);
    for (var m : teams.members(g))
      if (!m.getId().equals(by.getId()))
        notifications.notify(
            m, i, NotificationType.SWAP_REQUESTED, TeamService.name(by) + " · " + i.getStartAt());
  }

  @Transactional
  public void accept(long team, long id) {
    var g = teams.locked(team);
    var by = teams.actor(g);
    var s = swapRequestRepository.findById(id).orElse(null);
    allowed(s != null && s.getAssignment().getScheduleItem().getGroup().getId() == team);
    var a = s.getAssignment();
    var i = a.getScheduleItem();
    if (s.getStatus() != SwapRequestStatus.PENDING || !s.getExpiresAt().isAfter(Instant.now()))
      throw conflict("Swap already handled or expired");
    if (assignments.seats(i).stream().anyMatch(x -> x.getGroupMember().getId().equals(by.getId())))
      throw conflict("Already assigned");
    s.setStatus(SwapRequestStatus.APPROVED);
    s.setAcceptedBy(by);
    s.setResolvedAt(Instant.now());
    a.setGroupMember(by);
    a.setConfirmationStatus(ConfirmationStatus.CONFIRMED);
    a.setConfirmedAt(Instant.now());
    a.setReminderSentAt(null);
    i.setUpdatedAt(Instant.now());
    for (var m : teams.members(g))
      if (!m.getId().equals(by.getId()))
        notifications.notify(
            m,
            i,
            NotificationType.SWAP_APPROVED,
            TeamService.name(by) + " ← " + TeamService.name(s.getRequestedBy()));
  }
}
