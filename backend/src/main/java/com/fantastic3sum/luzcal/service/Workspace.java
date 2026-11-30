package com.fantastic3sum.luzcal.service;

import com.fantastic3sum.luzcal.dto.response.UserResponse;
import com.fantastic3sum.luzcal.entity.*;
import com.fantastic3sum.luzcal.enums.*;
import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@Transactional
@RequiredArgsConstructor
public class Workspace {
  private final EntityManager db;
  private final UserService users;

  public record TeamInput(
      @NotBlank @Size(max = 50) String name, @Size(max = 255) String description) {}

  public record ItemInput(
      @NotBlank @Size(max = 50) String title,
      @Size(max = 255) String description,
      @NotBlank @Size(max = 100) String location,
      @NotNull Instant startAt,
      @NotNull Instant endAt,
      @NotNull ScheduleItemType type,
      @NotEmpty Set<@NotNull Long> members,
      @NotNull Long lead,
      Instant version) {}

  public record Settings(
      @Min(0) @Max(10080) int reminder, @Min(1) @Max(10080) Integer autoConfirm) {}

  record Team(
      long id,
      String name,
      String description,
      GroupRole role,
      String inviteCode,
      Settings settings) {}

  record Member(long id, long team, long user, String name, GroupRole role) {}

  record Seat(long id, long member, String name, boolean lead, ConfirmationStatus status) {}

  record Item(
      long id,
      long team,
      String title,
      String description,
      String location,
      Instant startAt,
      Instant endAt,
      ScheduleItemType type,
      Instant version,
      List<Seat> seats) {}

  record Offer(long id, long assignment, long member, Instant expiresAt) {}

  record Notice(
      long id, String title, String message, NotificationType type, boolean read, Instant at) {}

  public record View(
      UserResponse user,
      List<Team> teams,
      List<Member> members,
      List<Item> items,
      List<Offer> swaps,
      List<Notice> notices) {}

  <T> List<T> rows(String hql, Class<T> type, Object value) {
    return db.createQuery(hql, type).setParameter("v", value).getResultList();
  }

  static ResponseStatusException invalid(String message) {
    return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
  }

  static ResponseStatusException conflict(String message) {
    return new ResponseStatusException(HttpStatus.CONFLICT, message);
  }

  static void allowed(boolean ok) {
    if (!ok) throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Permission denied");
  }

  private Group locked(long id) {
    Group team = db.find(Group.class, id, LockModeType.PESSIMISTIC_WRITE);
    if (team == null) throw invalid("Unknown team");
    return team;
  }

  private GroupMember actor(Group team) {
    long user = users.getAuthenticatedUser().getId();
    return members(team).stream()
        .filter(m -> m.getUser().getId() == user)
        .findFirst()
        .orElseThrow(
            () -> new ResponseStatusException(HttpStatus.FORBIDDEN, "Team membership required"));
  }

  private List<GroupMember> members(Group team) {
    return rows(
        "from GroupMember m join fetch m.user where m.group=:v and m.leftAt is null order by m.id",
        GroupMember.class,
        team);
  }

  private GroupSettings settings(Group team) {
    return rows("from GroupSettings where group=:v", GroupSettings.class, team).stream()
        .findFirst()
        .orElseGet(
            () -> {
              GroupSettings s = new GroupSettings();
              s.setGroup(team);
              db.persist(s);
              return s;
            });
  }

  private String code(Group team) {
    if (team.getInviteCode() == null) team.setInviteCode(UUID.randomUUID().toString());
    return team.getInviteCode();
  }

  public View view() {
    User user = users.getAuthenticatedUser();
    var memberships =
        rows(
            "from GroupMember m join fetch m.group where m.user=:v and m.leftAt is null order by m.id",
            GroupMember.class,
            user);
    var teams = new ArrayList<Team>();
    for (var m : memberships) {
      var g = m.getGroup();
      var s = settings(g);
      teams.add(
          new Team(
              g.getId(),
              g.getName(),
              g.getDescription(),
              m.getRole(),
              m.getRole() == GroupRole.OWNER ? code(g) : null,
              new Settings(s.getDefaultReminderMinutesBefore(), s.getAutoConfirmAfterMinutes())));
    }
    var ids = teams.stream().map(Team::id).toList();
    List<Member> people = new ArrayList<>();
    List<Item> items = new ArrayList<>();
    List<Offer> swaps = new ArrayList<>();
    if (!ids.isEmpty()) {
      for (var m :
          rows(
              "from GroupMember m join fetch m.user where m.group.id in :v and m.leftAt is null order by m.id",
              GroupMember.class,
              ids))
        people.add(
            new Member(m.getId(), m.getGroup().getId(), m.getUser().getId(), name(m), m.getRole()));
      Map<Long, List<Seat>> seats = new HashMap<>();
      for (var a :
          rows(
              "from Assignment a join fetch a.groupMember m join fetch m.user where a.scheduleItem.group.id in :v order by a.id",
              Assignment.class,
              ids))
        seats
            .computeIfAbsent(a.getScheduleItem().getId(), k -> new ArrayList<>())
            .add(
                new Seat(
                    a.getId(),
                    a.getGroupMember().getId(),
                    name(a.getGroupMember()),
                    a.isResponsible(),
                    a.getConfirmationStatus()));
      for (var i :
          rows(
              "from ScheduleItem i where i.group.id in :v order by i.startAt,i.id",
              ScheduleItem.class,
              ids))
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
      for (var s :
          rows(
              "from SwapRequest s where s.assignment.scheduleItem.group.id in :v and"
                  + " s.status=PENDING and s.expiresAt>CURRENT_TIMESTAMP",
              SwapRequest.class,
              ids))
        swaps.add(
            new Offer(
                s.getId(),
                s.getAssignment().getId(),
                s.getRequestedBy().getId(),
                s.getExpiresAt()));
    }
    var notices =
        db
            .createQuery(
                "from Notification n where n.user=:v order by n.id desc", Notification.class)
            .setParameter("v", user)
            .setMaxResults(100)
            .getResultList()
            .stream()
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

  private static String name(GroupMember m) {
    return m.getUser().getFirstName() + " " + m.getUser().getLastName();
  }

  private void enroll(Group g, User user, GroupRole role) {
    GroupMember m = new GroupMember();
    m.setGroup(g);
    m.setUser(user);
    m.setRole(role);
    db.persist(m);
  }

  public long create(TeamInput input) {
    User user = users.getAuthenticatedUser();
    Group g = new Group();
    g.setCreatedBy(user);
    g.setName(input.name().trim());
    g.setDescription(Objects.toString(input.description(), ""));
    code(g);
    db.persist(g);
    enroll(g, user, GroupRole.OWNER);
    settings(g);
    return g.getId();
  }

  public long join(String code) {
    Group g =
        db.createQuery("from Group where inviteCode=:v", Group.class)
            .setParameter("v", code)
            .setLockMode(LockModeType.PESSIMISTIC_WRITE)
            .getResultStream()
            .findFirst()
            .orElseThrow(() -> invalid("Invalid invitation"));
    User u = users.getAuthenticatedUser();
    var membership = db.createQuery("from GroupMember where group=:g and user=:u", GroupMember.class)
        .setParameter("g", g).setParameter("u", u).getResultList();
    if (membership.isEmpty()) enroll(g, u, GroupRole.VIEWER);
    else if (membership.getFirst().getLeftAt() != null) {
      membership.getFirst().setLeftAt(null);
      membership.getFirst().setRole(GroupRole.VIEWER);
    }
    return g.getId();
  }

  public void role(long team, long member, GroupRole role) {
    Group g = locked(team);
    allowed(actor(g).getRole() == GroupRole.OWNER);
    var m = db.find(GroupMember.class, member);
    allowed(
        m != null
            && m.getLeftAt() == null
            && m.getGroup().getId() == team
            && m.getRole() != GroupRole.OWNER
            && role != GroupRole.OWNER);
    m.setRole(role);
  }

  public void depart(long team, Long removeId, Long successorId) {
    Group group = locked(team);
    GroupMember caller = actor(group);
    var roster = members(group);
    GroupMember leaving = caller;
    if (removeId != null) {
      allowed(caller.getRole() == GroupRole.OWNER);
      leaving = roster.stream().filter(m -> m.getId().equals(removeId)).findFirst()
          .orElseThrow(() -> invalid("Unknown team member"));
      allowed(leaving.getRole() != GroupRole.OWNER);
    }
    GroupMember owner = caller;
    if (leaving.getRole() == GroupRole.OWNER && roster.size() > 1) {
      owner = roster.stream().filter(m -> !m.getId().equals(caller.getId()) && m.getId().equals(successorId))
          .findFirst().orElseThrow(() -> conflict("Choose a new owner"));
      owner.setRole(GroupRole.OWNER);
    } else if (roster.size() > 1) {
      owner = roster.stream().filter(m -> m.getRole()==GroupRole.OWNER).findFirst().orElseThrow();
    }
    leaving.setLeftAt(Instant.now());
    leaving.setRole(GroupRole.VIEWER);
    if (roster.size()==1) group.setInviteCode(null);
    else if (removeId != null) group.setInviteCode(UUID.randomUUID().toString());

    // Retain completed assignments as history. Hand unfinished work to the remaining roster.
    for (var a : rows("from Assignment a join fetch a.scheduleItem i where a.groupMember=:v and coalesce(i.endAt,i.startAt)>CURRENT_TIMESTAMP", Assignment.class, leaving)) {
      var item = a.getScheduleItem();
      clearOffers(a);
      var remaining = seats(item).stream().filter(s -> !s.getId().equals(a.getId())).toList();
      if (remaining.isEmpty() && roster.size()>1) {
        a.setGroupMember(owner);
        a.setAssignedAt(Instant.now());
        a.setConfirmedAt(null);
        a.setConfirmationStatus(ConfirmationStatus.PENDING);
        a.setReminderSentAt(null);
        a.setResponsible(true);
        notify(owner,item,NotificationType.ASSIGNMENT_CREATED,"Assigned · "+item.getStartAt());
      } else {
        if (a.isResponsible() && !remaining.isEmpty()) {
          var lead = remaining.stream().min(Comparator.comparing(Assignment::getId)).orElseThrow();
          lead.setResponsible(true);
          notify(lead.getGroupMember(),item,NotificationType.ASSIGNMENT_UPDATED,"Team "+name(leaving)+" → "+name(lead.getGroupMember()));
        }
        db.remove(a);
      }
      item.setUpdatedAt(Instant.now());
    }
  }

  public void configure(long team, Settings input) {
    Group g = locked(team);
    allowed(actor(g).getRole() == GroupRole.OWNER);
    var s = settings(g);
    s.setDefaultReminderMinutesBefore(input.reminder());
    s.setAutoConfirmAfterMinutes(input.autoConfirm());
  }

  private ScheduleItem item(long team, long id) {
    var i = db.find(ScheduleItem.class, id);
    allowed(i != null && i.getGroup().getId() == team);
    return i;
  }

  private List<Assignment> seats(ScheduleItem i) {
    return rows("from Assignment where scheduleItem=:v", Assignment.class, i);
  }

  private void notify(GroupMember m, ScheduleItem i, NotificationType type, String message) {
    Notification n = new Notification();
    n.setUser(m.getUser());
    n.setTitle(i.getTitle());
    n.setMessage(message.substring(0, Math.min(500, message.length())));
    n.setType(type);
    db.persist(n);
  }

  private void clearOffers(Assignment a) {
    db.createQuery("delete from SwapRequest where assignment=:a")
        .setParameter("a", a)
        .executeUpdate();
  }

  public long save(long team, Long id, ItemInput in) {
    Group g = locked(team);
    var by = actor(g);
    allowed(by.getRole() != GroupRole.VIEWER);
    if (!in.endAt().isAfter(in.startAt()) || !in.members().contains(in.lead()))
      throw invalid("Check times and lead");
    var roster = members(g).stream().filter(m -> in.members().contains(m.getId())).toList();
    if (roster.size() != in.members().size()) throw invalid("Unknown team member");
    ScheduleItem i = id == null ? new ScheduleItem() : item(team, id);
    if (id != null && !Objects.equals(in.version(), i.getUpdatedAt()))
      throw conflict("Schedule changed. Reopen the item.");
    var old = id == null ? List.<Assignment>of() : seats(i);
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
              .map(a -> name(a.getGroupMember()) + (a.isResponsible() ? " ★" : ""))
              .sorted()
              .collect(java.util.stream.Collectors.joining(", "));
      String after =
          roster.stream()
              .map(m -> name(m) + (m.getId().equals(in.lead()) ? " ★" : ""))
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
      db.persist(i);
    } else {
      i.setUpdatedAt(Instant.now());
    }
    for (var a : old)
      if (!in.members().contains(a.getGroupMember().getId())) {
        if (!a.getGroupMember().getId().equals(by.getId()))
          notify(
              a.getGroupMember(),
              i,
              NotificationType.ASSIGNMENT_CANCELLED,
              "Removed from assignment");
        clearOffers(a);
        db.remove(a);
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
        db.persist(a);
      } else
        for (var s :
            rows("from SwapRequest where assignment=:v and status=PENDING", SwapRequest.class, a))
          s.setExpiresAt(i.getStartAt().minusSeconds(3600));
      a.setResponsible(m.getId().equals(in.lead()));
      a.setConfirmationStatus(ConfirmationStatus.PENDING);
      a.setConfirmedAt(null);
      a.setReminderSentAt(null);
      a.setAssignedAt(Instant.now());
      if (!m.getId().equals(by.getId()))
        notify(
            m,
            i,
            added ? NotificationType.ASSIGNMENT_CREATED : NotificationType.ASSIGNMENT_UPDATED,
            added
                ? "Assigned · " + i.getStartAt() + " · " + i.getLocation()
                : String.join(" · ", changes));
    }
    return i.getId();
  }

  private static void changed(List<String> changes, String field, Object before, Object after) {
    if (!Objects.equals(before, after))
      changes.add(
          field + " " + Objects.toString(before, "—") + " → " + Objects.toString(after, "—"));
  }

  public void delete(long team, long id) {
    var by = actor(locked(team));
    allowed(by.getRole() != GroupRole.VIEWER);
    var i = item(team, id);
    for (var a : seats(i)) {
      if (!a.getGroupMember().getId().equals(by.getId()))
        notify(a.getGroupMember(), i, NotificationType.ASSIGNMENT_CANCELLED, "Item cancelled");
      clearOffers(a);
      db.remove(a);
    }
    db.createQuery("update Notification set scheduleItem=null where scheduleItem=:i")
        .setParameter("i", i)
        .executeUpdate();
    db.remove(i);
  }

  private Assignment seat(long team, long id) {
    var a = db.find(Assignment.class, id);
    allowed(a != null && a.getScheduleItem().getGroup().getId() == team);
    return a;
  }

  public void confirm(long team, long id, ConfirmationStatus status) {
    var by = actor(locked(team));
    var a = seat(team, id);
    allowed(a.getGroupMember().getId().equals(by.getId()) && status != ConfirmationStatus.PENDING);
    a.setConfirmationStatus(status);
    a.setConfirmedAt(Instant.now());
  }

  public void remind(long team, long id) {
    var by = actor(locked(team));
    allowed(by.getRole() != GroupRole.VIEWER);
    var i = item(team, id);
    for (var a : seats(i))
      if (a.getConfirmationStatus() == ConfirmationStatus.PENDING)
        notify(a.getGroupMember(), i, NotificationType.REMINDER, "Please confirm your assignment");
  }

  public void offer(long team, long id) {
    var g = locked(team);
    var by = actor(g);
    var a = seat(team, id);
    var i = a.getScheduleItem();
    allowed(a.getGroupMember().getId().equals(by.getId()));
    var expiry = i.getStartAt().minusSeconds(3600);
    if (!expiry.isAfter(Instant.now())) throw conflict("Swaps close one hour before start");
    if (!rows("from SwapRequest where assignment=:v and status=PENDING", SwapRequest.class, a)
        .isEmpty()) throw conflict("Swap already open");
    var s = new SwapRequest();
    s.setAssignment(a);
    s.setRequestedBy(by);
    s.setExpiresAt(expiry);
    db.persist(s);
    for (var m : members(g))
      if (!m.getId().equals(by.getId()))
        notify(m, i, NotificationType.SWAP_REQUESTED, name(by) + " · " + i.getStartAt());
  }

  public void accept(long team, long id) {
    var g = locked(team);
    var by = actor(g);
    var s = db.find(SwapRequest.class, id);
    allowed(s != null && s.getAssignment().getScheduleItem().getGroup().getId() == team);
    var a = s.getAssignment();
    var i = a.getScheduleItem();
    if (s.getStatus() != SwapRequestStatus.PENDING || !s.getExpiresAt().isAfter(Instant.now()))
      throw conflict("Swap already handled or expired");
    if (seats(i).stream().anyMatch(x -> x.getGroupMember().getId().equals(by.getId())))
      throw conflict("Already assigned");
    s.setStatus(SwapRequestStatus.APPROVED);
    s.setAcceptedBy(by);
    s.setResolvedAt(Instant.now());
    a.setGroupMember(by);
    a.setConfirmationStatus(ConfirmationStatus.CONFIRMED);
    a.setConfirmedAt(Instant.now());
    a.setReminderSentAt(null);
    i.setUpdatedAt(Instant.now());
    for (var m : members(g))
      if (!m.getId().equals(by.getId()))
        notify(m, i, NotificationType.SWAP_APPROVED, name(by) + " ← " + name(s.getRequestedBy()));
  }

  public void read() {
    db.createQuery(
            "update Notification n set n.isRead=true,n.readAt=:t where n.user=:u and"
                + " n.isRead=false")
        .setParameter("u", users.getAuthenticatedUser())
        .setParameter("t", Instant.now())
        .executeUpdate();
  }

  public void tick(long team) {
    var g = locked(team);
    var now = Instant.now();
    for (var s :
        rows(
            "from SwapRequest s where s.assignment.scheduleItem.group=:v and s.status=PENDING and"
                + " s.expiresAt<=CURRENT_TIMESTAMP",
            SwapRequest.class,
            g)) {
      s.setStatus(SwapRequestStatus.EXPIRED);
      s.setResolvedAt(now);
      notify(
          s.getRequestedBy(),
          s.getAssignment().getScheduleItem(),
          NotificationType.SWAP_EXPIRED,
          "No replacement before the deadline");
    }
    var config = settings(g);
    for (var a :
        rows(
            "from Assignment a join fetch a.scheduleItem i where i.group=:v and"
                + " coalesce(i.endAt,i.startAt)>CURRENT_TIMESTAMP and (a.reminderSentAt is null or"
                + " a.confirmationStatus=PENDING)",
            Assignment.class,
            g)) {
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
        notify(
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
