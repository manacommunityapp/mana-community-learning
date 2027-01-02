package com.manacommunity.academy.controller;

import com.manacommunity.academy.domain.entity.AcademyInstructorEntity;
import com.manacommunity.academy.security.AcademyAccess;
import com.manacommunity.common.security.TenantAccessGuard;
import com.manacommunity.common.user.security.UserPrincipal;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import com.manacommunity.academy.domain.enums.LearningType;
import com.manacommunity.academy.domain.enums.ProgramStatus;
import com.manacommunity.academy.dto.CreateProgramRequest;
import com.manacommunity.academy.dto.ProgramResponseDto;
import com.manacommunity.academy.service.AcademyProgramService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping({"/api/v1/academy/programs", "/api/academy/programs"})
@RequiredArgsConstructor
@CrossOrigin(origins = "*")
public class AcademyProgramController {

    private final AcademyProgramService programService;
    private final AcademyAccess access;

    @GetMapping
    public ResponseEntity<List<ProgramResponseDto>> getPrograms(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) Long communityId,
            @RequestParam(required = false) String categoryId,
            @RequestParam(required = false) LearningType learningType,
            @RequestParam(required = false) ProgramStatus status
    ) {
        Long target = TenantAccessGuard.resolveCommunityId(principal, communityId);
        return ResponseEntity.ok(withoutCheckInCodes(TenantAccessGuard.isManagerOf(principal, target),
                programService.getPrograms(target, categoryId, learningType, status)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ProgramResponseDto> getProgramById(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable String id) {
        boolean teaches = access.canTeach(principal, access.program(principal, id));
        return ResponseEntity.ok(withoutCheckInCodes(teaches, List.of(programService.getProgramById(id))).get(0));
    }

    @GetMapping("/search")
    public ResponseEntity<List<ProgramResponseDto>> searchPrograms(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestParam(required = false) Long communityId,
            @RequestParam(required = false) String q
    ) {
        Long target = TenantAccessGuard.resolveCommunityId(principal, communityId);
        return ResponseEntity.ok(withoutCheckInCodes(TenantAccessGuard.isManagerOf(principal, target),
                programService.searchPrograms(target, q)));
    }

    @GetMapping("/instructor/{instructorId}")
    public ResponseEntity<List<ProgramResponseDto>> getProgramsByInstructor(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable String instructorId) {
        AcademyInstructorEntity instructor = access.instructor(principal, instructorId);
        boolean teaches = TenantAccessGuard.isManagerOf(principal, instructor.getCommunityId())
                || TenantAccessGuard.userId(principal).equals(instructor.getResidentUserId());
        return ResponseEntity.ok(withoutCheckInCodes(teaches, programService.getProgramsByInstructor(instructorId)));
    }

    @PostMapping
    public ResponseEntity<ProgramResponseDto> createProgram(
            @AuthenticationPrincipal UserPrincipal principal,
            @Valid @RequestBody CreateProgramRequest req) {
        access.assignableInstructor(principal, req.getInstructorId());
        return ResponseEntity.status(HttpStatus.CREATED).body(programService.createProgram(req));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<ProgramResponseDto> updateStatus(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable String id,
            @RequestParam ProgramStatus status
    ) {
        access.taughtProgram(principal, id);
        return ResponseEntity.ok(programService.updateStatus(id, status));
    }

    /** The check-in code proves someone was in the room, so only those running the session get it. */
    private static List<ProgramResponseDto> withoutCheckInCodes(boolean teaches, List<ProgramResponseDto> programs) {
        if (!teaches) {
            programs.forEach(program -> program.getSessions().forEach(session -> session.setQrCheckInToken(null)));
        }
        return programs;
    }
}
