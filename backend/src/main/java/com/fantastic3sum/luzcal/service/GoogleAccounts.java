package com.fantastic3sum.luzcal.service;

import com.fantastic3sum.luzcal.entity.User;
import com.fantastic3sum.luzcal.repository.UserRepository;
import java.util.Locale;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.security.oauth2.core.*;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class GoogleAccounts {
  private final UserRepository users;

  @Transactional
  public void registerIdentity(OidcUser identity) {
    if (users.findByGoogleId(identity.getSubject()).isPresent()) return;
    if (!Boolean.TRUE.equals(identity.getEmailVerified()) || identity.getEmail() == null)
      throw new OAuth2AuthenticationException(new OAuth2Error("unverified_email"));
    String email = identity.getEmail().toLowerCase(Locale.ROOT);
    if (users.existsByEmail(email))
      throw new OAuth2AuthenticationException(new OAuth2Error("email_already_registered"));
    User user = new User();
    user.setGoogleId(identity.getSubject());
    user.setEmail(email);
    user.setUsername("member-" + UUID.randomUUID());
    user.setFirstName(shortName(identity.getGivenName(), "Member"));
    user.setLastName(shortName(identity.getFamilyName(), ""));
    users.save(user);
  }

  private String shortName(String name, String fallback) {
    return name == null ? fallback : name.substring(0, Math.min(50, name.length()));
  }
}
