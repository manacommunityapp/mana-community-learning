package com.manacommunity.academy.controller;

import com.manacommunity.common.security.TenantAccessGuard;
import com.manacommunity.common.user.security.UserPrincipal;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import com.manacommunity.academy.domain.entity.UserGamificationProfile;
import com.manacommunity.academy.service.GamificationService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/academy/gamification")
@RequiredArgsConstructor
public class GamificationController {

    private final GamificationService gamificationService;

    @GetMapping("/profile")
    public ResponseEntity<UserGamificationProfile> getProfile(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) Long communityId,
            @RequestParam(required = false) Long userId) {
        Long target = TenantAccessGuard.resolveCommunityId(principal, communityId);
        Long self = TenantAccessGuard.userId(principal);
        if (userId != null && !userId.equals(self)) {
            TenantAccessGuard.assertManagerOf(principal, target);
        }
        return ResponseEntity.ok(gamificationService.getOrCreateProfile(target, userId != null ? userId : self));
    }

    @PostMapping("/award")
    public ResponseEntity<UserGamificationProfile> awardXp(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) Long communityId,
            @RequestParam Long userId,
            @RequestParam int xp,
            @RequestParam(required = false) String badge) {
        Long target = TenantAccessGuard.resolveCommunityId(principal, communityId);
        TenantAccessGuard.assertManagerOf(principal, target);
        return ResponseEntity.ok(gamificationService.awardXp(target, userId, xp, badge));
    }

    @GetMapping("/leaderboard")
    public ResponseEntity<Page<UserGamificationProfile>> getLeaderboard(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) Long communityId,
            @PageableDefault(size = 20) Pageable pageable) {
        return ResponseEntity.ok(gamificationService.getLeaderboard(
                TenantAccessGuard.resolveCommunityId(principal, communityId), pageable));
    }
}