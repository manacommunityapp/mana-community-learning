package com.manacommunity.academy.controller;

import com.manacommunity.academy.domain.entity.AcademyProgramEntity;
import com.manacommunity.academy.security.AcademyAccess;
import com.manacommunity.academy.security.Learner;
import com.manacommunity.common.security.TenantAccessGuard;
import com.manacommunity.common.user.security.UserPrincipal;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import com.manacommunity.academy.domain.entity.AcademyWaitlistEntity;
import com.manacommunity.academy.dto.EnrollProgramRequest;
import com.manacommunity.academy.dto.EnrollmentResponseDto;
import com.manacommunity.academy.service.AcademyEnrollmentService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping({"/api/v1/academy/enrollments", "/api/academy/enrollments"})
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class AcademyEnrollmentController {

    private final AcademyEnrollmentService enrollmentService;
    private final AcademyAccess access;

    @PostMapping("/program/{programId}")
    public ResponseEntity<EnrollmentResponseDto> enroll(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable String programId,
            @Valid @RequestBody EnrollProgramRequest req
    ) {
        TenantAccessGuard.assertMember(principal, access.program(principal, programId).getCommunityId());
        return ResponseEntity.status(HttpStatus.CREATED).body(enrollmentService.enrollUser(programId, Learner.of(principal), req));
    }

    @DeleteMapping("/program/{programId}/user/{userId}")
    public ResponseEntity<Void> cancelEnrollment(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable String programId,
            @PathVariable Long userId
    ) {
        AcademyProgramEntity program = access.program(principal, programId);
        if (!userId.equals(TenantAccessGuard.userId(principal))) {
            TenantAccessGuard.assertManagerOf(principal, program.getCommunityId());
        }
        enrollmentService.cancelEnrollment(programId, userId);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/program/{programId}/waitlist")
    public ResponseEntity<AcademyWaitlistEntity> joinWaitlist(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable String programId
    ) {
        TenantAccessGuard.assertMember(principal, access.program(principal, programId).getCommunityId());
        Learner learner = Learner.of(principal);
        return ResponseEntity.ok(enrollmentService.joinWaitlist(programId, learner.userId(), learner.name()));
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<List<EnrollmentResponseDto>> getEnrollmentsForUser(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long userId) {
        if (userId.equals(TenantAccessGuard.userId(principal))) {
            return ResponseEntity.ok(enrollmentService.getEnrollmentsForUser(userId));
        }
        // Managers see someone else's enrollments only in programs of their own community.
        Long communityId = TenantAccessGuard.ownCommunityId(principal);
        TenantAccessGuard.assertManagerOf(principal, communityId);
        return ResponseEntity.ok(enrollmentService.getEnrollmentsForUser(userId, communityId));
    }

    @GetMapping("/program/{programId}")
    public ResponseEntity<List<EnrollmentResponseDto>> getEnrollmentsForProgram(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable String programId) {
        access.taughtProgram(principal, programId);
        return ResponseEntity.ok(enrollmentService.getEnrollmentsForProgram(programId));
    }
}
