package com.manacommunity.academy.controller;

import com.manacommunity.academy.security.AcademyAccess;
import com.manacommunity.academy.security.Learner;
import com.manacommunity.common.security.TenantAccessGuard;
import com.manacommunity.common.user.security.UserPrincipal;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import com.manacommunity.academy.dto.ReviewResponseDto;
import com.manacommunity.academy.dto.SubmitReviewRequest;
import com.manacommunity.academy.service.AcademyReviewService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping({"/api/v1/academy/reviews", "/api/academy/reviews"})
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class AcademyReviewController {

    private final AcademyReviewService reviewService;
    private final AcademyAccess access;

    @GetMapping("/program/{programId}")
    public ResponseEntity<List<ReviewResponseDto>> getReviewsForProgram(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable String programId) {
        access.program(principal, programId);
        return ResponseEntity.ok(reviewService.getReviewsForProgram(programId));
    }

    @GetMapping("/instructor/{instructorId}")
    public ResponseEntity<List<ReviewResponseDto>> getReviewsForInstructor(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable String instructorId) {
        access.instructor(principal, instructorId);
        return ResponseEntity.ok(reviewService.getReviewsForInstructor(instructorId));
    }

    @PostMapping("/program/{programId}")
    public ResponseEntity<ReviewResponseDto> submitReview(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable String programId,
            @Valid @RequestBody SubmitReviewRequest req
    ) {
        TenantAccessGuard.assertMember(principal, access.program(principal, programId).getCommunityId());
        return ResponseEntity.status(HttpStatus.CREATED).body(reviewService.submitReview(programId, Learner.of(principal), req));
    }
}
