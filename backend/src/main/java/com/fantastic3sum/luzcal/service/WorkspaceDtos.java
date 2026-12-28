package com.fantastic3sum.luzcal.service;

import com.fantastic3sum.luzcal.dto.response.UserResponse;
import com.fantastic3sum.luzcal.enums.*;
import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.*;

public final class WorkspaceDtos {
  private WorkspaceDtos() {}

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

  public record Team(
      long id,
      String name,
      String description,
      GroupRole role,
      String inviteCode,
      Settings settings) {}

  public record Member(long id, long team, long user, String name, GroupRole role) {}

  public record Seat(long id, long member, String name, boolean lead, ConfirmationStatus status) {}

  public record Item(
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

  public record Offer(long id, long assignment, long member, Instant expiresAt) {}

  public record Notice(
      long id, String title, String message, NotificationType type, boolean read, Instant at) {}

  public record View(
      UserResponse user,
      List<Team> teams,
      List<Member> members,
      List<Item> items,
      List<Offer> swaps,
      List<Notice> notices) {}
}
