package com.fantastic3sum.luzcal.repository;

import com.fantastic3sum.luzcal.entity.*;
import com.fantastic3sum.luzcal.enums.*;
import java.util.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

public interface NotificationRepository extends JpaRepository<Notification, Long> {

  List<Notification> findTop100ByUserOrderByIdDesc(User user);

  @Modifying
  @Query(
      "update Notification n set n.isRead=true,n.readAt=:time where n.user=:user and"
          + " n.isRead=false")
  void markRead(@Param("user") User user, @Param("time") java.time.Instant time);

  @Modifying
  @Query("update Notification set scheduleItem=null where scheduleItem=:item")
  void detachItem(@Param("item") ScheduleItem item);
}
