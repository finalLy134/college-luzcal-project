package com.fantastic3sum.luzcal.service;

import static com.fantastic3sum.luzcal.service.DomainRules.*;

import com.fantastic3sum.luzcal.entity.*;
import com.fantastic3sum.luzcal.enums.*;
import com.fantastic3sum.luzcal.repository.*;
import com.fantastic3sum.luzcal.service.WorkspaceDtos.*;
import java.time.Instant;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class TeamService {
  private final GroupRepository groupRepository;
  private final GroupMemberRepository groupMemberRepository;
  private final GroupSettingsRepository groupSettingsRepository;
  private final AssignmentRepository assignmentRepository;
  private final UserService users;
  private final AssignmentService assignments;
  private final NotificationService notifications;

  Group locked(long id) {
    Group team = groupRepository.findLocked(id).orElse(null);
    if (team == null) throw DomainRules.missing("Unknown team");
    return team;
  }

  GroupMember actor(Group team) {
    long user = users.getAuthenticatedUser().getId();
    return members(team).stream()
        .filter(m -> m.getUser().getId() == user)
        .findFirst()
        .orElseThrow(
            () -> new ResponseStatusException(HttpStatus.FORBIDDEN, "Team membership required"));
  }

  List<GroupMember> members(Group team) {
    return groupMemberRepository.activeMembers(team);
  }

  GroupSettings settings(Group team) {
    return groupSettingsRepository.findByGroup(team).stream()
        .findFirst()
        .orElseGet(
            () -> {
              GroupSettings s = new GroupSettings();
              s.setGroup(team);
              groupSettingsRepository.save(s);
              return s;
            });
  }

  String code(Group team) {
    if (team.getInviteCode() == null) team.setInviteCode(UUID.randomUUID().toString());
    return team.getInviteCode();
  }

  void enroll(Group g, User user, GroupRole role) {
    GroupMember m = new GroupMember();
    m.setGroup(g);
    m.setUser(user);
    m.setRole(role);
    groupMemberRepository.save(m);
  }

  @Transactional
  public long create(TeamInput input) {
    User user = users.getAuthenticatedUser();
    Group g = new Group();
    g.setCreatedBy(user);
    g.setName(input.name().trim());
    g.setDescription(Objects.toString(input.description(), ""));
    code(g);
    groupRepository.save(g);
    enroll(g, user, GroupRole.OWNER);
    settings(g);
    return g.getId();
  }

  @Transactional
  public long join(String code) {
    Group g =
        groupRepository
            .findByInviteCodeLocked(code)
            .orElseThrow(() -> DomainRules.invalid("Invalid invitation"));
    User u = users.getAuthenticatedUser();
    var membership = groupMemberRepository.findByGroupAndUser(g, u);
    if (membership.isEmpty()) enroll(g, u, GroupRole.VIEWER);
    else if (membership.getFirst().getLeftAt() != null) {
      membership.getFirst().setLeftAt(null);
      membership.getFirst().setRole(GroupRole.VIEWER);
    }
    return g.getId();
  }

  @Transactional
  public void role(long team, long member, GroupRole role) {
    Group g = locked(team);
    DomainRules.allowed(actor(g).getRole() == GroupRole.OWNER);
    var m = groupMemberRepository.findById(member).orElse(null);
    DomainRules.allowed(
        m != null
            && m.getLeftAt() == null
            && m.getGroup().getId() == team
            && m.getRole() != GroupRole.OWNER
            && role != GroupRole.OWNER);
    m.setRole(role);
  }

  @Transactional
  public void depart(long team, Long removeId, Long successorId) {
    Group group = locked(team);
    GroupMember caller = actor(group);
    var roster = members(group);
    GroupMember leaving = caller;
    if (removeId != null) {
      DomainRules.allowed(caller.getRole() == GroupRole.OWNER);
      leaving =
          roster.stream()
              .filter(m -> m.getId().equals(removeId))
              .findFirst()
              .orElseThrow(() -> DomainRules.invalid("Unknown team member"));
      DomainRules.allowed(leaving.getRole() != GroupRole.OWNER);
    }
    GroupMember owner = caller;
    if (leaving.getRole() == GroupRole.OWNER && roster.size() > 1) {
      owner =
          roster.stream()
              .filter(m -> !m.getId().equals(caller.getId()) && m.getId().equals(successorId))
              .findFirst()
              .orElseThrow(() -> DomainRules.conflict("Choose a new owner"));
      owner.setRole(GroupRole.OWNER);
    } else if (roster.size() > 1) {
      owner = roster.stream().filter(m -> m.getRole() == GroupRole.OWNER).findFirst().orElseThrow();
    }
    leaving.setLeftAt(Instant.now());
    leaving.setRole(GroupRole.VIEWER);
    if (roster.size() == 1) group.setInviteCode(null);
    else if (removeId != null) group.setInviteCode(UUID.randomUUID().toString());

    // Retain completed assignments as history. Hand unfinished work to the remaining roster.
    for (var a : assignmentRepository.upcomingFor(leaving)) {
      var item = a.getScheduleItem();
      assignments.clearOffers(a);
      var remaining =
          assignments.seats(item).stream().filter(s -> !s.getId().equals(a.getId())).toList();
      if (remaining.isEmpty() && roster.size() > 1) {
        a.setGroupMember(owner);
        a.setAssignedAt(Instant.now());
        a.setConfirmedAt(null);
        a.setConfirmationStatus(ConfirmationStatus.PENDING);
        a.setReminderSentAt(null);
        a.setResponsible(true);
        notifications.notify(
            owner, item, NotificationType.ASSIGNMENT_CREATED, "Assigned · " + item.getStartAt());
      } else {
        if (a.isResponsible() && !remaining.isEmpty()) {
          var lead = remaining.stream().min(Comparator.comparing(Assignment::getId)).orElseThrow();
          lead.setResponsible(true);
          notifications.notify(
              lead.getGroupMember(),
              item,
              NotificationType.ASSIGNMENT_UPDATED,
              "Team " + name(leaving) + " → " + name(lead.getGroupMember()));
        }
        assignmentRepository.delete(a);
      }
      item.setUpdatedAt(Instant.now());
    }
  }

  @Transactional
  public void configure(long team, Settings input) {
    Group g = locked(team);
    DomainRules.allowed(actor(g).getRole() == GroupRole.OWNER);
    var s = settings(g);
    s.setDefaultReminderMinutesBefore(input.reminder());
    s.setAutoConfirmAfterMinutes(input.autoConfirm());
  }

  static String name(GroupMember m) {
    return m.getUser().getFirstName() + " " + m.getUser().getLastName();
  }
}
