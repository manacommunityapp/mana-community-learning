package com.manacommunity.academy.security;

import com.manacommunity.common.security.TenantAccessGuard;
import com.manacommunity.common.user.security.UserPrincipal;

/** The signed-in person, as stated by their token. */
public record Learner(Long userId, Long communityId, String name, String email, String flatNumber) {

    public static Learner of(UserPrincipal principal) {
        Long userId = TenantAccessGuard.userId(principal);
        Long communityId = TenantAccessGuard.ownCommunityId(principal);
        String name = principal.getUser() != null ? principal.getUser().getFullName() : null;
        String flat = principal.getUser() != null ? principal.getUser().getFlatNo() : null;
        return new Learner(userId, communityId,
                name == null || name.isBlank() ? "Resident " + userId : name, principal.getUsername(), flat);
    }
}
