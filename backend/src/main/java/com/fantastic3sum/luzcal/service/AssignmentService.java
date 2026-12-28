package com.fantastic3sum.luzcal.service;

import static com.fantastic3sum.luzcal.service.DomainRules.*;

import com.fantastic3sum.luzcal.entity.*;
import com.fantastic3sum.luzcal.enums.*;
import com.fantastic3sum.luzcal.repository.*;
import com.fantastic3sum.luzcal.service.WorkspaceDtos.*;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class AssignmentService {
  private final AssignmentRepository assignmentRepository;
  private final SwapRequestRepository swapRequestRepository;

  List<Assignment> seats(ScheduleItem i) {
    return assignmentRepository.findByScheduleItem(i);
  }

  Assignment seat(long team, long id) {
    var a = assignmentRepository.findById(id).orElse(null);
    allowed(a != null && a.getScheduleItem().getGroup().getId() == team);
    return a;
  }

  void clearOffers(Assignment a) {
    swapRequestRepository.deleteFor(a);
  }
}
