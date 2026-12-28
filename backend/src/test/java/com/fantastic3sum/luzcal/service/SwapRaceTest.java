package com.fantastic3sum.luzcal.service;

import static org.junit.jupiter.api.Assertions.*;

import com.fantastic3sum.luzcal.dto.request.RegisterRequest;
import com.fantastic3sum.luzcal.enums.ScheduleItemType;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.concurrent.*;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.web.server.ResponseStatusException;

@SpringBootTest
@ActiveProfiles("test")
class SwapRaceTest {
  @Autowired TeamService teams;
  @Autowired ItemService items;
  @Autowired SwapService swaps;
  @Autowired WorkspaceQueryService workspace;
  @Autowired AuthService auth;

  private long account(String name) {
    return auth.register(
            new RegisterRequest(name, name, "Test", name + "@example.org", "test-password"))
        .id();
  }

  private void signIn(long id) {
    var context = SecurityContextHolder.createEmptyContext();
    context.setAuthentication(
        UsernamePasswordAuthenticationToken.authenticated(String.valueOf(id), null, List.of()));
    SecurityContextHolder.setContext(context);
  }

  @Test
  void onlyOneViewerCanTakeAnAssignment() throws Exception {
    long owner = account("owner"), first = account("first"), second = account("second");
    try {
      signIn(owner);
      long team = teams.create(new WorkspaceDtos.TeamInput("Studio", ""));
      var initial = workspace.view();
      String code = initial.teams().getFirst().inviteCode();
      long lead = initial.members().getFirst().id();
      Instant start = Instant.now().plusSeconds(7200);
      items.save(
          team,
          null,
          new WorkspaceDtos.ItemInput(
              "Review",
              "",
              "Studio",
              start,
              start.plusSeconds(900),
              ScheduleItemType.EVENT,
              Set.of(lead),
              lead,
              null));
      swaps.offer(team, workspace.view().items().getFirst().seats().getFirst().id());
      long offer = workspace.view().swaps().getFirst().id();
      for (long user : List.of(first, second)) {
        signIn(user);
        teams.join(code);
      }
      var gate = new CyclicBarrier(2);
      try (var pool = Executors.newFixedThreadPool(2)) {
        var responses =
            List.of(first, second).stream()
                .map(
                    user ->
                        pool.submit(
                            () -> {
                              signIn(user);
                              try {
                                gate.await(5, TimeUnit.SECONDS);
                                swaps.accept(team, offer);
                                return 200;
                              } catch (ResponseStatusException ex) {
                                return ex.getStatusCode().value();
                              } finally {
                                SecurityContextHolder.clearContext();
                              }
                            }))
                .toList();
        assertEquals(
            Set.of(200, 409),
            Set.of(
                responses.get(0).get(10, TimeUnit.SECONDS),
                responses.get(1).get(10, TimeUnit.SECONDS)));
      }
      signIn(owner);
      var result = workspace.view();
      assertTrue(result.swaps().isEmpty());
      assertNotEquals(lead, result.items().getFirst().seats().getFirst().member());
      assertTrue(result.notices().stream().anyMatch(n -> n.type().name().equals("SWAP_APPROVED")));
    } finally {
      SecurityContextHolder.clearContext();
    }
  }
}
