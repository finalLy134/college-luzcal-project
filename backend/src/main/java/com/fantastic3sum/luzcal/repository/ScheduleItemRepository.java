package com.fantastic3sum.luzcal.repository;

import com.fantastic3sum.luzcal.entity.*;
import com.fantastic3sum.luzcal.enums.*;
import java.util.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;

public interface ScheduleItemRepository extends JpaRepository<ScheduleItem, Long> {

  @Query("from ScheduleItem i where i.group.id in :ids order by i.startAt,i.id")
  List<ScheduleItem> inGroups(@Param("ids") Collection<Long> ids);
}
