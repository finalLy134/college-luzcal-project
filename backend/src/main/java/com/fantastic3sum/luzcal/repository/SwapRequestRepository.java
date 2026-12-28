package com.fantastic3sum.luzcal.repository;

import com.fantastic3sum.luzcal.entity.*;
import com.fantastic3sum.luzcal.enums.*;
import java.util.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

public interface SwapRequestRepository extends JpaRepository<SwapRequest, Long> {

  @Query(
      "from SwapRequest s where s.assignment.scheduleItem.group.id in :ids and s.status=PENDING and"
          + " s.expiresAt>CURRENT_TIMESTAMP")
  List<SwapRequest> openIn(@Param("ids") Collection<Long> ids);

  List<SwapRequest> findByAssignmentAndStatus(Assignment assignment, SwapRequestStatus status);

  @Modifying
  @Query("delete from SwapRequest where assignment=:assignment")
  void deleteFor(@Param("assignment") Assignment assignment);

  @Query(
      "from SwapRequest s where s.assignment.scheduleItem.group=:group and s.status=PENDING and"
          + " s.expiresAt<=CURRENT_TIMESTAMP")
  List<SwapRequest> expiredIn(@Param("group") Group group);
}
