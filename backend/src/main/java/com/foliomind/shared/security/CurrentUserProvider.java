package com.foliomind.shared.security;

import com.foliomind.identity.persistence.AppUserEntity;
import com.foliomind.identity.persistence.AppUserRepository;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Resolves the authenticated user to a local owner id and enforces that every document query is
 * owner-scoped (docs 13 §4). Auto-provisions a local {@code app_user} mirror on first sight of a
 * new OIDC subject. In dev/test the principal name is used as the identity subject.
 */
@Component
public class CurrentUserProvider {

    private final AppUserRepository userRepository;

    public CurrentUserProvider(AppUserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Transactional
    public UUID requireUserId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || "anonymousUser".equals(auth.getPrincipal())) {
            throw new com.foliomind.shared.error.ApiException(
                    com.foliomind.shared.error.ErrorCode.UNAUTHORIZED, 401, "Authentication required");
        }
        String subject = resolveSubject(auth);
        AppUserEntity user = userRepository.findByIdentitySubject(subject).orElseGet(() -> {
            AppUserEntity u = new AppUserEntity();
            u.setIdentitySubject(subject);
            return userRepository.save(u); // id is assigned on persist
        });
        return user.getId();
    }

    private String resolveSubject(Authentication auth) {
        Object principal = auth.getPrincipal();
        if (principal instanceof Jwt jwt) {
            return jwt.getSubject();
        }
        return auth.getName();
    }
}
