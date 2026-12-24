package com.manacommunity.academy.controller;

import com.manacommunity.academy.security.AcademyAccess;
import com.manacommunity.common.security.TenantAccessGuard;
import com.manacommunity.common.user.security.UserPrincipal;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import com.manacommunity.academy.domain.entity.CourseAssignmentEntity;
import com.manacommunity.academy.domain.entity.CourseQuizEntity;
import com.manacommunity.academy.domain.entity.QuizQuestionEntity;
import com.manacommunity.academy.domain.entity.StudentSubmissionEntity;
import com.manacommunity.academy.service.CourseAssessmentService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/academy/assessments")
@RequiredArgsConstructor
public class CourseAssessmentController {

    private final CourseAssessmentService assessmentService;
    private final AcademyAccess access;

    @PostMapping("/assignments")
    public ResponseEntity<CourseAssignmentEntity> createAssignment(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestBody CourseAssignmentEntity assignment) {
        access.taughtProgram(principal, access.programOfModule(assignment.getModuleId()));
        assignment.setId(null); // always a new record, never an overwrite
        return ResponseEntity.ok(assessmentService.createAssignment(assignment));
    }

    @PostMapping("/assignments/{assignmentId}/submit")
    public ResponseEntity<StudentSubmissionEntity> submitAssignment(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long assignmentId,
            @RequestBody Map<String, String> body) {
        access.program(principal, access.programOfAssignment(assignmentId));
        Long studentUserId = TenantAccessGuard.userId(principal);
        String text = body.get("text");
        String attachmentUrl = body.get("attachmentUrl");
        return ResponseEntity.ok(assessmentService.submitAssignment(assignmentId, studentUserId, text, attachmentUrl));
    }

    @PostMapping("/submissions/{submissionId}/grade")
    public ResponseEntity<StudentSubmissionEntity> gradeSubmission(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long submissionId,
            @RequestBody Map<String, Object> body) {
        Long communityId = access.taughtProgram(principal, access.programOfSubmission(submissionId)).getCommunityId();
        int score = Integer.parseInt(body.get("score").toString());
        String feedback = (String) body.get("feedback");
        return ResponseEntity.ok(assessmentService.gradeSubmission(submissionId, score, feedback, communityId));
    }

    @PostMapping("/quizzes")
    public ResponseEntity<CourseQuizEntity> createQuiz(
            @AuthenticationPrincipal UserPrincipal principal,
            @RequestBody CourseQuizEntity quiz,
            @RequestParam(required = false) List<QuizQuestionEntity> questions) {
        access.taughtProgram(principal, access.programOfModule(quiz.getModuleId()));
        quiz.setId(null);
        return ResponseEntity.ok(assessmentService.createQuiz(quiz, questions));
    }

    @PostMapping("/quizzes/{quizId}/evaluate")
    public ResponseEntity<Map<String, Object>> evaluateQuiz(
            @AuthenticationPrincipal UserPrincipal principal,
            @PathVariable Long quizId,
            @RequestBody List<Integer> submittedAnswers) {
        Long communityId = access.program(principal, access.programOfQuiz(quizId)).getCommunityId();
        Long studentUserId = TenantAccessGuard.userId(principal);
        return ResponseEntity.ok(assessmentService.evaluateQuiz(quizId, communityId, studentUserId, submittedAnswers));
    }
}