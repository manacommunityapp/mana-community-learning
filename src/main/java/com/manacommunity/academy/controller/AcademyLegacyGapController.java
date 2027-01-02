package com.manacommunity.academy.controller;

import com.manacommunity.academy.domain.entity.AcademyCertificateEntity;
import com.manacommunity.academy.domain.entity.AcademyProgramSessionEntity;
import com.manacommunity.academy.dto.AttendanceResponseDto;
import com.manacommunity.academy.dto.EnrollmentResponseDto;
import com.manacommunity.academy.dto.MarkAttendanceRequest;
import com.manacommunity.academy.dto.ProgramResponseDto;
import com.manacommunity.academy.repository.AcademyCertificateRepository;
import com.manacommunity.academy.repository.AcademyProgramRepository;
import com.manacommunity.academy.repository.AcademyProgramSessionRepository;
import com.manacommunity.academy.security.AcademyAccess;
import com.manacommunity.academy.security.Learner;
import com.manacommunity.academy.service.AcademyAttendanceService;
import com.manacommunity.academy.service.AcademyEnrollmentService;
import com.manacommunity.academy.service.AcademyInstructorService;
import com.manacommunity.common.security.TenantAccessGuard;
import com.manacommunity.common.user.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Provides the monolith /api/academy convenience endpoints (/attendance/check-in,
 * /certificates, /checkout-options, /my-enrollments, /teaching/**) inside
 * mana-community-learning.
 */
@RestController
@RequestMapping({"/api/academy", "/api/v1/academy"})
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class AcademyLegacyGapController {

    private final AcademyEnrollmentService enrollmentService;
    private final AcademyAttendanceService attendanceService;
    private final AcademyCertificateRepository certificateRepository;
    private final AcademyProgramRepository programRepository;
    private final AcademyProgramSessionRepository sessionRepository;
    private final AcademyInstructorService instructorService;
    private final AcademyAccess access;

    @GetMapping("/my-enrollments")
    public ResponseEntity<List<EnrollmentResponseDto>> myEnrollments(
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(enrollmentService.getEnrollmentsForUser(TenantAccessGuard.userId(principal)));
    }

    @GetMapping("/certificates")
    public ResponseEntity<List<AcademyCertificateEntity>> myCertificates(
            @AuthenticationPrincipal UserPrincipal principal) {
        return ResponseEntity.ok(certificateRepository.findByUserId(TenantAccessGuard.userId(principal)));
    }

    @GetMapping("/certificates/{certId}")
    public ResponseEntity<AcademyCertificateEntity> getCertificate(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable String certId) {
        Long userId = TenantAccessGuard.userId(principal);
        return certificateRepository.findById(certId)
                .filter(c -> userId.equals(c.getUserId()) || TenantAccessGuard.isManager(principal))
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/certificates/verify/{certificateNumber}")
    public ResponseEntity<AcademyCertificateEntity> verifyCertificate(@PathVariable String certificateNumber) {
        return certificateRepository.findByCertificateNumber(certificateNumber)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    @GetMapping("/checkout-options")
    public ResponseEntity<Map<String, Object>> checkoutOptions(
            @AuthenticationPrincipal UserPrincipal principal) {
        Long communityId = TenantAccessGuard.ownCommunityId(principal);
        return ResponseEntity.ok(Map.of(
                "communityId", communityId,
                "currency", "INR",
                "onlinePaymentEnabled", true,
                "walletEnabled", true,
                "providers", List.of("CASHFREE", "RAZORPAY", "WALLET")
        ));
    }

    @PostMapping("/attendance/check-in")
    public ResponseEntity<AttendanceResponseDto> checkInByToken(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestBody Map<String, String> body) {
        String sessionId = body != null ? body.get("sessionId") : null;
        String token = body != null ? body.getOrDefault("qrToken", body.get("qrCodeScanned")) : null;
        if (sessionId == null || sessionId.isBlank()) {
            throw new IllegalArgumentException("sessionId is required");
        }
        return ResponseEntity.ok(attendanceService.checkIn(sessionId, Learner.of(principal), token));
    }

    @GetMapping("/teaching/dashboard")
    public ResponseEntity<Map<String, Object>> teachingDashboard(
            @AuthenticationPrincipal UserPrincipal principal) {
        Long userId = TenantAccessGuard.userId(principal);
        var instructorOpt = instructorService.getInstructorByUserId(userId);
        List<ProgramResponseDto> programs = instructorOpt.map(inst ->
                programRepository.findByInstructorId(inst.getId()).stream()
                        .map(ProgramResponseDto::fromEntity)
                        .toList())
                .orElse(List.of());
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("userId", userId);
        result.put("instructor", instructorOpt.orElse(null));
        result.put("programs", programs);
        result.put("totalPrograms", programs.size());
        return ResponseEntity.ok(result);
    }

    @PostMapping("/teaching/attendees/{enrollmentId}/toggle-attendance")
    public ResponseEntity<AttendanceResponseDto> toggleAttendance(
            @PathVariable String enrollmentId,
            @RequestBody(required = false) Map<String, Object> body,
            @AuthenticationPrincipal UserPrincipal principal) {
        String sessionId = body != null && body.get("sessionId") != null ? body.get("sessionId").toString() : null;
        Long studentUserId = body != null && body.get("userId") != null ? Long.valueOf(body.get("userId").toString()) : null;
        if (sessionId == null || studentUserId == null) {
            throw new IllegalArgumentException("sessionId and userId are required");
        }
        access.taughtProgram(principal, access.programOfSession(sessionId));
        MarkAttendanceRequest req = new MarkAttendanceRequest();
        req.setUserId(studentUserId);
        return ResponseEntity.ok(attendanceService.markAttendance(sessionId, TenantAccessGuard.userId(principal), req));
    }
}
