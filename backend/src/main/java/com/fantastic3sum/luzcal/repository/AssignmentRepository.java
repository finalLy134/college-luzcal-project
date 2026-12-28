package com.fantastic3sum.luzcal.repository;

import com.fantastic3sum.luzcal.entity.*;
import com.fantastic3sum.luzcal.enums.*;
import java.util.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

public interface AssignmentRepository extends JpaRepository<Assignment, Long> {

  List<Assignment> findByScheduleItem(ScheduleItem item);

  @Query(
      "from Assignment a join fetch a.groupMember m join fetch m.user where a.scheduleItem.group.id"
          + " in :ids order by a.id")
  List<Assignment> inGroups(@Param("ids") Collection<Long> ids);

  @Query(
      "from Assignment a join fetch a.scheduleItem i where a.groupMember=:member and"
          + " coalesce(i.endAt,i.startAt)>CURRENT_TIMESTAMP")
  List<Assignment> upcomingFor(@Param("member") GroupMember member);

  @Query(
      "from Assignment a join fetch a.scheduleItem i where i.group=:group and"
          + " coalesce(i.endAt,i.startAt)>CURRENT_TIMESTAMP and (a.reminderSentAt is null or"
          + " a.confirmationStatus=PENDING)")
  List<Assignment> dueIn(@Param("group") Group group);
}
