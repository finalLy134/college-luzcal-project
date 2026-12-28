package com.fantastic3sum.luzcal.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.fantastic3sum.luzcal.repository.GroupRepository;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;

class TeamServiceTest {
  @Test
  void missingTeamReturnsNotFound() {
    GroupRepository groups = mock(GroupRepository.class);
    when(groups.findLocked(42L)).thenReturn(Optional.empty());
    TeamService service = new TeamService(groups, null, null, null, null, null, null);

    ResponseStatusException error =
        assertThrows(ResponseStatusException.class, () -> service.locked(42L));

    assertEquals(404, error.getStatusCode().value());
  }
}
