package com.fantastic3sum.luzcal.repository;

import com.fantastic3sum.luzcal.entity.*;
import com.fantastic3sum.luzcal.enums.*;
import jakarta.persistence.LockModeType;
import java.util.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

public interface GroupRepository extends JpaRepository<Group, Long> {

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select g from Group g where g.id = :id")
  Optional<Group> findLocked(@Param("id") long id);

  @Lock(LockModeType.PESSIMISTIC_WRITE)
  @Query("select g from Group g where g.inviteCode = :code")
  Optional<Group> findByInviteCodeLocked(@Param("code") String code);
}
