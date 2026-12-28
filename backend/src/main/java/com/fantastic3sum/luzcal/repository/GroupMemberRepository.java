package com.fantastic3sum.luzcal.repository;

import com.fantastic3sum.luzcal.entity.*;
import com.fantastic3sum.luzcal.enums.*;
import java.util.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

public interface GroupMemberRepository extends JpaRepository<GroupMember, Long> {

  @Query(
      "from GroupMember m join fetch m.user where m.group=:group and m.leftAt is null order by"
          + " m.id")
  List<GroupMember> activeMembers(@Param("group") Group group);

  @Query(
      "from GroupMember m join fetch m.group where m.user=:user and m.leftAt is null order by m.id")
  List<GroupMember> memberships(@Param("user") User user);

  @Query(
      "from GroupMember m join fetch m.user where m.group.id in :ids and m.leftAt is null order by"
          + " m.id")
  List<GroupMember> activeMembersIn(@Param("ids") Collection<Long> ids);

  List<GroupMember> findByGroupAndUser(Group group, User user);

  @Query("select m.group.id from GroupMember m where m.role=OWNER and m.leftAt is null")
  List<Long> ownedGroupIds();
}
