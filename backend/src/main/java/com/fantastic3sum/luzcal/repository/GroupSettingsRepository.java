package com.fantastic3sum.luzcal.repository;

import com.fantastic3sum.luzcal.entity.*;
import com.fantastic3sum.luzcal.enums.*;
import java.util.*;
import org.springframework.data.jpa.repository.*;

public interface GroupSettingsRepository extends JpaRepository<GroupSettings, Long> {
  Optional<GroupSettings> findByGroup(Group group);
}
