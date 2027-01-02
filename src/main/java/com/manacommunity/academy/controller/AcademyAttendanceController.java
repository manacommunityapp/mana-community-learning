package com.manacommunity.academy.controller;

import com.manacommunity.academy.domain.entity.AcademyProgramEntity;
import com.manacommunity.academy.security.AcademyAccess;
import com.manacommunity.academy.security.Learner;
import com.manacommunity.common.user.security.UserPrincipal;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import com.manacommunity.academy.dto.AttendanceResponseDto;
import com.manacommunity.academy.dto.MarkAttendanceRequest;
import com.manacommunity.academy.service.AcademyAttendanceService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping({"/api/v1/academy/sessions", "/api/academy/sessions"})
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class AcademyAttendanceController {

    private final AcademyAttendanceService attendanceService;
    private final AcademyAccess access;

    @GetMapping("/{sessionId}/attendance")
    public ResponseEntity<List<AttendanceResponseDto>> getSessionAttendance(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable String sessionId) {
        access.taughtProgram(principal, access.programOfSession(sessionId));
        return ResponseEntity.ok(attendanceService.getSessionAttendance(sessionId));
    }

    @PostMapping("/{sessionId}/attendance")
    public ResponseEntity<AttendanceResponseDto> markAttendance(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable String sessionId,
            @Valid @RequestBody MarkAttendanceRequest req
    ) {
        AcademyProgramEntity program = access.program(principal, access.programOfSession(sessionId));
        Learner caller = Learner.of(principal);
        if (req.getUserId() == null || req.getUserId().equals(caller.userId())) {
            return ResponseEntity.ok(attendanceService.checkIn(sessionId, caller, req.getQrCodeScanned()));
        }
        access.taughtProgram(principal, program.getId());
        return ResponseEntity.ok(attendanceService.markAttendance(sessionId, caller.userId(), req));
    }
}
