package com.fantastic3sum.luzcal.service;

import static com.fantastic3sum.luzcal.service.DomainRules.*;

import com.fantastic3sum.luzcal.entity.*;
import com.fantastic3sum.luzcal.enums.*;
import com.fantastic3sum.luzcal.repository.*;
import com.fantastic3sum.luzcal.service.WorkspaceDtos.*;
import java.time.Instant;
import java.util.*;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class NotificationService {
  private final NotificationRepository notificationRepository;
  private final UserService users;

  void notify(GroupMember m, ScheduleItem i, NotificationType type, String message) {
    Notification n = new Notification();
    n.setUser(m.getUser());
    n.setTitle(i.getTitle());
    n.setMessage(message.substring(0, Math.min(500, message.length())));
    n.setType(type);
    notificationRepository.save(n);
  }

  @Transactional(readOnly = true)
  public List<Notification> latest(User user) {
    return notificationRepository.findTop100ByUserOrderByIdDesc(user);
  }

  @Transactional
  public void read() {
    notificationRepository.markRead(users.getAuthenticatedUser(), Instant.now());
  }
}
