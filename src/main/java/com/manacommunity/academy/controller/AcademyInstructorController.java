package com.manacommunity.academy.controller;

import com.manacommunity.academy.security.AcademyAccess;
import com.manacommunity.academy.security.Learner;
import com.manacommunity.common.security.TenantAccessGuard;
import com.manacommunity.common.user.security.UserPrincipal;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import com.manacommunity.academy.domain.enums.InstructorStatus;
import com.manacommunity.academy.dto.InstructorApplicationRequest;
import com.manacommunity.academy.dto.InstructorResponseDto;
import com.manacommunity.academy.service.AcademyInstructorService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping({"/api/v1/academy/instructors", "/api/academy/instructors"})
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class AcademyInstructorController {

    private final AcademyInstructorService instructorService;
    private final AcademyAccess access;

    @GetMapping
    public ResponseEntity<List<InstructorResponseDto>> getInstructors(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) Long communityId
    ) {
        return ResponseEntity.ok(instructorService.getApprovedInstructors(TenantAccessGuard.resolveCommunityId(principal, communityId)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<InstructorResponseDto> getInstructorById(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable String id) {
        access.instructor(principal, id);
        return ResponseEntity.ok(instructorService.getInstructorById(id));
    }

    @GetMapping("/user/{userId}")
    public ResponseEntity<InstructorResponseDto> getInstructorByUserId(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long userId) {
        return instructorService.getInstructorByUserId(userId)
                .filter(instructor -> TenantAccessGuard.inSameCommunity(principal, instructor.getCommunityId()))
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/apply")
    public ResponseEntity<InstructorResponseDto> applyAsInstructor(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody InstructorApplicationRequest req
    ) {
        return ResponseEntity.status(HttpStatus.CREATED).body(instructorService.applyAsInstructor(Learner.of(principal), req));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<InstructorResponseDto> updateStatus(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable String id,
            @RequestParam InstructorStatus status
    ) {
        TenantAccessGuard.assertManagerOf(principal, access.instructor(principal, id).getCommunityId());
        return ResponseEntity.ok(instructorService.updateStatus(id, status, TenantAccessGuard.userId(principal)));
    }
}
