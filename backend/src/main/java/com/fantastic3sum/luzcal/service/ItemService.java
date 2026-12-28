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
public class ItemService {
  private final ScheduleItemRepository scheduleItemRepository;
  private final AssignmentRepository assignmentRepository;
  private final SwapRequestRepository swapRequestRepository;
  private final NotificationRepository notificationRepository;
  private final TeamService teams;
  private final AssignmentService assignments;
  private final NotificationService notifications;

  ScheduleItem item(long team, long id) {
    var i = scheduleItemRepository.findById(id).orElse(null);
    allowed(i != null && i.getGroup().getId() == team);
    return i;
  }

  @Transactional
  public void delete(long team, long id) {
    var by = teams.actor(teams.locked(team));
    allowed(by.getRole() != GroupRole.VIEWER);
    var i = item(team, id);
    for (var a : assignments.seats(i)) {
      if (!a.getGroupMember().getId().equals(by.getId()))
        notifications.notify(
            a.getGroupMember(), i, NotificationType.ASSIGNMENT_CANCELLED, "Item cancelled");
      assignments.clearOffers(a);
      assignmentRepository.delete(a);
    }
    notificationRepository.detachItem(i);
    scheduleItemRepository.delete(i);
  }

  @Transactional
  public void confirm(long team, long id, ConfirmationStatus status) {
    var by = teams.actor(teams.locked(team));
    var a = assignments.seat(team, id);
    allowed(a.getGroupMember().getId().equals(by.getId()) && status != ConfirmationStatus.PENDING);
    a.setConfirmationStatus(status);
    a.setConfirmedAt(Instant.now());
  }

  @Transactional
  public void remind(long team, long id) {
    var by = teams.actor(teams.locked(team));
    allowed(by.getRole() != GroupRole.VIEWER);
    var i = item(team, id);
    for (var a : assignments.seats(i))
      if (a.getConfirmationStatus() == ConfirmationStatus.PENDING)
        notifications.notify(
            a.getGroupMember(), i, NotificationType.REMINDER, "Please confirm your assignment");
  }

  @Transactional
  public long save(long team, Long id, ItemInput in) {
    Group g = teams.locked(team);
    var by = teams.actor(g);
    allowed(by.getRole() != GroupRole.VIEWER);
    if (!in.endAt().isAfter(in.startAt()) || !in.members().contains(in.lead()))
      throw invalid("Check times and lead");
    var roster = teams.members(g).stream().filter(m -> in.members().contains(m.getId())).toList();
    if (roster.size() != in.members().size()) throw invalid("Unknown team member");
    ScheduleItem i = id == null ? new ScheduleItem() : item(team, id);
    if (id != null && !Objects.equals(in.version(), i.getUpdatedAt()))
      throw conflict("Schedule changed. Reopen the item.");
    var old = id == null ? List.<Assignment>of() : assignments.seats(i);
    var changes = new ArrayList<String>();
    if (id != null) {
      changed(changes, "Title", i.getTitle(), in.title());
      changed(changes, "Start", i.getStartAt(), in.startAt());
      changed(changes, "End", i.getEndAt(), in.endAt());
      changed(changes, "Location", i.getLocation(), in.location());
      changed(changes, "Notes", i.getDescription(), in.description());
      changed(changes, "Type", i.getType(), in.type());
      String before =
          old.stream()
              .map(a -> TeamService.name(a.getGroupMember()) + (a.isResponsible() ? " ★" : ""))
              .sorted()
              .collect(java.util.stream.Collectors.joining(", "));
      String after =
          roster.stream()
              .map(m -> TeamService.name(m) + (m.getId().equals(in.lead()) ? " ★" : ""))
              .sorted()
              .collect(java.util.stream.Collectors.joining(", "));
      changed(changes, "Team", before, after);
      if (changes.isEmpty()) return id;
    }
    i.setGroup(g);
    i.setTitle(in.title().trim());
    i.setDescription(in.description());
    i.setLocation(in.location());
    i.setStartAt(in.startAt());
    i.setEndAt(in.endAt());
    i.setType(in.type());
    if (id == null) {
      i.setCreatedBy(by.getUser());
      scheduleItemRepository.save(i);
    } else {
      i.setUpdatedAt(Instant.now());
    }
    for (var a : old)
      if (!in.members().contains(a.getGroupMember().getId())) {
        if (!a.getGroupMember().getId().equals(by.getId()))
          notifications.notify(
              a.getGroupMember(),
              i,
              NotificationType.ASSIGNMENT_CANCELLED,
              "Removed from assignment");
        assignments.clearOffers(a);
        assignmentRepository.delete(a);
      }
    for (var m : roster) {
      var a =
          old.stream()
              .filter(s -> s.getGroupMember().getId().equals(m.getId()))
              .findFirst()
              .orElse(null);
      boolean added = a == null;
      if (added) {
        a = new Assignment();
        a.setGroupMember(m);
        a.setScheduleItem(i);
        assignmentRepository.save(a);
      } else
        for (var s : swapRequestRepository.findByAssignmentAndStatus(a, SwapRequestStatus.PENDING))
          s.setExpiresAt(i.getStartAt().minusSeconds(3600));
      a.setResponsible(m.getId().equals(in.lead()));
      a.setConfirmationStatus(ConfirmationStatus.PENDING);
      a.setConfirmedAt(null);
      a.setReminderSentAt(null);
      a.setAssignedAt(Instant.now());
      if (!m.getId().equals(by.getId()))
        notifications.notify(
            m,
            i,
            added ? NotificationType.ASSIGNMENT_CREATED : NotificationType.ASSIGNMENT_UPDATED,
            added
                ? "Assigned · " + i.getStartAt() + " · " + i.getLocation()
                : String.join(" · ", changes));
    }
    return i.getId();
  }

  static void changed(List<String> changes, String field, Object before, Object after) {
    if (!Objects.equals(before, after))
      changes.add(
          field + " " + Objects.toString(before, "—") + " → " + Objects.toString(after, "—"));
  }
}
