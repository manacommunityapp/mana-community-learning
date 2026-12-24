package com.manacommunity.academy.security;

import com.manacommunity.academy.domain.entity.*;
import com.manacommunity.academy.domain.enums.InstructorStatus;
import com.manacommunity.academy.repository.*;
import com.manacommunity.common.exception.UnauthorizedActionException;
import com.manacommunity.common.security.TenantAccessGuard;
import com.manacommunity.common.user.security.UserPrincipal;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Decides who may see or change course content. Everything hangs off a program, and the program
 * belongs to a community: residents of it may read, its approved instructor and the community's
 * managers may also teach (change content, see learners, grade).
 */
@Component
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class AcademyAccess {

    private final AcademyProgramRepository programRepository;
    private final AcademyProgramSessionRepository sessionRepository;
    private final AcademyInstructorRepository instructorRepository;
    private final CourseModuleRepository moduleRepository;
    private final CourseLessonRepository lessonRepository;
    private final CourseAssignmentRepository assignmentRepository;
    private final CourseQuizRepository quizRepository;
    private final StudentSubmissionRepository submissionRepository;

    public AcademyProgramEntity program(UserPrincipal principal, String programId) {
        AcademyProgramEntity program = programRepository.findById(programId)
                .orElseThrow(() -> notFound("Academy program", programId));
        TenantAccessGuard.assertSameCommunity(principal, program.getCommunityId());
        return program;
    }

    public AcademyProgramEntity taughtProgram(UserPrincipal principal, String programId) {
        AcademyProgramEntity program = program(principal, programId);
        if (!canTeach(principal, program)) {
            throw new UnauthorizedActionException("Access denied: only the instructor or a community admin can do this");
        }
        return program;
    }

    public boolean canTeach(UserPrincipal principal, AcademyProgramEntity program) {
        return TenantAccessGuard.isManagerOf(principal, program.getCommunityId())
                || instructorRepository.findById(program.getInstructorId())
                        .filter(instructor -> isApproved(principal, instructor))
                        .isPresent();
    }

    /** An instructor who can be given a program by this caller: themself, or anyone a manager picks. */
    public AcademyInstructorEntity assignableInstructor(UserPrincipal principal, String instructorId) {
        AcademyInstructorEntity instructor = instructor(principal, instructorId);
        if (!TenantAccessGuard.isManagerOf(principal, instructor.getCommunityId()) && !isApproved(principal, instructor)) {
            throw new UnauthorizedActionException("Access denied: only an approved instructor or a community admin can do this");
        }
        if (instructor.getStatus() != InstructorStatus.APPROVED) {
            throw new IllegalStateException("This instructor has not been approved yet.");
        }
        return instructor;
    }

    public AcademyInstructorEntity instructor(UserPrincipal principal, String instructorId) {
        AcademyInstructorEntity instructor = instructorRepository.findById(instructorId)
                .orElseThrow(() -> notFound("Instructor", instructorId));
        TenantAccessGuard.assertSameCommunity(principal, instructor.getCommunityId());
        return instructor;
    }

    public String programOfSession(String sessionId) {
        return sessionRepository.findById(sessionId)
                .orElseThrow(() -> notFound("Session", sessionId)).getProgram().getId();
    }

    public String programOfModule(Long moduleId) {
        return moduleRepository.findById(require(moduleId, "Module"))
                .orElseThrow(() -> notFound("Module", moduleId)).getProgramId();
    }

    public String programOfLesson(Long lessonId) {
        return programOfModule(lessonRepository.findById(lessonId)
                .orElseThrow(() -> notFound("Lesson", lessonId)).getModuleId());
    }

    public String programOfAssignment(Long assignmentId) {
        return programOfModule(assignmentRepository.findById(assignmentId)
                .orElseThrow(() -> notFound("Assignment", assignmentId)).getModuleId());
    }

    public String programOfQuiz(Long quizId) {
        return programOfModule(quizRepository.findById(quizId)
                .orElseThrow(() -> notFound("Quiz", quizId)).getModuleId());
    }

    public String programOfSubmission(Long submissionId) {
        return programOfAssignment(submissionRepository.findById(submissionId)
                .orElseThrow(() -> notFound("Submission", submissionId)).getAssignmentId());
    }

    private static boolean isApproved(UserPrincipal principal, AcademyInstructorEntity instructor) {
        return instructor.getStatus() == InstructorStatus.APPROVED
                && TenantAccessGuard.userId(principal).equals(instructor.getResidentUserId())
                && TenantAccessGuard.inSameCommunity(principal, instructor.getCommunityId());
    }

    private static <T> T require(T id, String what) {
        if (id == null) throw new IllegalArgumentException(what + " ID is required");
        return id;
    }

    private static IllegalArgumentException notFound(String what, Object id) {
        return new IllegalArgumentException(what + " not found with ID: " + id);
    }
}
