package com.fantastic3sum.luzcal.service;

import static com.fantastic3sum.luzcal.service.DomainRules.*;

import com.fantastic3sum.luzcal.dto.response.UserResponse;
import com.fantastic3sum.luzcal.entity.*;
import com.fantastic3sum.luzcal.enums.*;
import com.fantastic3sum.luzcal.repository.*;
import com.fantastic3sum.luzcal.service.WorkspaceDtos.*;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class WorkspaceQueryService {
  private final GroupMemberRepository groupMemberRepository;
  private final AssignmentRepository assignmentRepository;
  private final ScheduleItemRepository scheduleItemRepository;
  private final SwapRequestRepository swapRequestRepository;
  private final NotificationService notifications;
  private final UserService users;
  private final TeamService teamService;

  @Transactional
  public View view() {
    User user = users.getAuthenticatedUser();
    var memberships = groupMemberRepository.memberships(user);
    var teams = new ArrayList<Team>();
    for (var m : memberships) {
      var g = m.getGroup();
      var s = teamService.settings(g);
      teams.add(
          new Team(
              g.getId(),
              g.getName(),
              g.getDescription(),
              m.getRole(),
              m.getRole() == GroupRole.OWNER ? teamService.code(g) : null,
              new Settings(s.getDefaultReminderMinutesBefore(), s.getAutoConfirmAfterMinutes())));
    }
    var ids = teams.stream().map(Team::id).toList();
    List<Member> people = new ArrayList<>();
    List<Item> items = new ArrayList<>();
    List<Offer> swaps = new ArrayList<>();
    if (!ids.isEmpty()) {
      for (var m : groupMemberRepository.activeMembersIn(ids))
        people.add(
            new Member(
                m.getId(),
                m.getGroup().getId(),
                m.getUser().getId(),
                TeamService.name(m),
                m.getRole()));
      Map<Long, List<Seat>> seats = new HashMap<>();
      for (var a : assignmentRepository.inGroups(ids))
        seats
            .computeIfAbsent(a.getScheduleItem().getId(), k -> new ArrayList<>())
            .add(
                new Seat(
                    a.getId(),
                    a.getGroupMember().getId(),
                    TeamService.name(a.getGroupMember()),
                    a.isResponsible(),
                    a.getConfirmationStatus()));
      for (var i : scheduleItemRepository.inGroups(ids))
        items.add(
            new Item(
                i.getId(),
                i.getGroup().getId(),
                i.getTitle(),
                i.getDescription(),
                i.getLocation(),
                i.getStartAt(),
                i.getEndAt(),
                i.getType(),
                i.getUpdatedAt(),
                seats.getOrDefault(i.getId(), List.of())));
      for (var s : swapRequestRepository.openIn(ids))
        swaps.add(
            new Offer(
                s.getId(),
                s.getAssignment().getId(),
                s.getRequestedBy().getId(),
                s.getExpiresAt()));
    }
    var notices =
        notifications.latest(user).stream()
            .map(
                n ->
                    new Notice(
                        n.getId(),
                        n.getTitle(),
                        n.getMessage(),
                        n.getType(),
                        n.isRead(),
                        n.getCreatedAt()))
            .toList();
    return new View(UserResponse.toResponse(user), teams, people, items, swaps, notices);
  }
}
