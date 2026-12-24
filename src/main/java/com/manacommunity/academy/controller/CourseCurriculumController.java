package com.manacommunity.academy.controller;

import com.manacommunity.academy.security.AcademyAccess;
import com.manacommunity.common.security.TenantAccessGuard;
import com.manacommunity.common.user.security.UserPrincipal;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import com.manacommunity.academy.domain.entity.CourseLessonEntity;
import com.manacommunity.academy.domain.entity.CourseModuleEntity;
import com.manacommunity.academy.domain.entity.LessonProgressEntity;
import com.manacommunity.academy.service.CourseCurriculumService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/academy/curriculum")
@RequiredArgsConstructor
public class CourseCurriculumController {

    private final CourseCurriculumService curriculumService;
    private final AcademyAccess access;

    @PostMapping("/modules")
    public ResponseEntity<CourseModuleEntity> createModule(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestBody CourseModuleEntity module) {
        if (module.getProgramId() == null) throw new IllegalArgumentException("Program ID is required");
        access.taughtProgram(principal, module.getProgramId());
        module.setId(null); // always a new record, never an overwrite
        return ResponseEntity.ok(curriculumService.createModule(module));
    }

    @GetMapping("/programs/{programId}/modules")
    public ResponseEntity<List<CourseModuleEntity>> getModules(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable String programId) {
        access.program(principal, programId);
        return ResponseEntity.ok(curriculumService.getModulesForProgram(programId));
    }

    @PostMapping("/lessons")
    public ResponseEntity<CourseLessonEntity> createLesson(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestBody CourseLessonEntity lesson) {
        access.taughtProgram(principal, access.programOfModule(lesson.getModuleId()));
        lesson.setId(null);
        return ResponseEntity.ok(curriculumService.createLesson(lesson));
    }

    @GetMapping("/modules/{moduleId}/lessons")
    public ResponseEntity<List<CourseLessonEntity>> getLessons(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long moduleId) {
        access.program(principal, access.programOfModule(moduleId));
        return ResponseEntity.ok(curriculumService.getLessonsForModule(moduleId));
    }

    @PostMapping("/lessons/{lessonId}/progress")
    public ResponseEntity<LessonProgressEntity> updateProgress(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long lessonId,
            @RequestBody Map<String, Object> body) {
        Long communityId = access.program(principal, access.programOfLesson(lessonId)).getCommunityId();
        Long studentUserId = TenantAccessGuard.userId(principal);
        boolean completed = body.containsKey("completed") && Boolean.parseBoolean(body.get("completed").toString());
        int positionSeconds = body.containsKey("positionSeconds") ? Integer.parseInt(body.get("positionSeconds").toString()) : 0;
        return ResponseEntity.ok(curriculumService.recordLessonProgress(communityId, studentUserId, lessonId, completed, positionSeconds));
    }
}