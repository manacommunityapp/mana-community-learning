package com.manacommunity.academy.service;

import com.manacommunity.academy.domain.entity.AcademyEnrollmentEntity;
import com.manacommunity.academy.domain.enums.EnrollmentStatus;
import com.manacommunity.academy.repository.AcademyEnrollmentRepository;
import com.manacommunity.academy.security.Learner;
import com.manacommunity.academy.domain.entity.AcademyAttendanceEntity;
import com.manacommunity.academy.domain.entity.AcademyProgramSessionEntity;
import com.manacommunity.academy.domain.enums.AttendanceStatus;
import com.manacommunity.academy.dto.AttendanceResponseDto;
import com.manacommunity.academy.dto.MarkAttendanceRequest;
import com.manacommunity.academy.repository.AcademyAttendanceRepository;
import com.manacommunity.academy.repository.AcademyProgramSessionRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class AcademyAttendanceService {

    private final AcademyAttendanceRepository attendanceRepository;
    private final AcademyProgramSessionRepository sessionRepository;
    private final AcademyEnrollmentRepository enrollmentRepository;

    @Transactional(readOnly = true)
    public List<AttendanceResponseDto> getSessionAttendance(String sessionId) {
        return attendanceRepository.findBySessionId(sessionId).stream()
                .map(AttendanceResponseDto::fromEntity)
                .collect(Collectors.toList());
    }

    /** A learner checks themself in, by showing the code displayed at the session. */
    @Transactional
    public AttendanceResponseDto checkIn(String sessionId, Learner learner, String scannedCode) {
        AcademyProgramSessionEntity session = session(sessionId);
        if (session.getQrCheckInToken() == null || !session.getQrCheckInToken().equals(scannedCode)) {
            throw new IllegalArgumentException("Scan the code shown at the session to check in");
        }
        if (!enrollmentRepository.existsByProgramIdAndUserIdAndStatus(
                session.getProgram().getId(), learner.userId(), EnrollmentStatus.CONFIRMED)) {
            throw new IllegalStateException("You are not enrolled in this program");
        }
        return record(session, learner.userId(), learner.name(), learner.flatNumber(),
                AttendanceStatus.PRESENT, "QR_SCAN", learner.userId());
    }

    /** An instructor or manager records someone else's attendance. */
    @Transactional
    public AttendanceResponseDto markAttendance(String sessionId, Long markedBy, MarkAttendanceRequest req) {
        AcademyProgramSessionEntity session = session(sessionId);
        AcademyEnrollmentEntity enrollment = enrollmentRepository
                .findByProgramIdAndUserId(session.getProgram().getId(), req.getUserId()).orElse(null);
        String name = enrollment != null ? enrollment.getUserName() : req.getUserName();
        return record(session, req.getUserId(),
                name != null && !name.isBlank() ? name : "Resident " + req.getUserId(),
                enrollment != null ? enrollment.getFlatNumber() : null,
                req.getStatus() != null ? req.getStatus() : AttendanceStatus.PRESENT,
                req.getCheckInMethod() != null ? req.getCheckInMethod() : "MANUAL_INSTRUCTOR",
                markedBy);
    }

    private AttendanceResponseDto record(AcademyProgramSessionEntity session, Long userId, String userName,
                                         String flatNumber, AttendanceStatus status, String method, Long markedBy) {
        AcademyAttendanceEntity att = attendanceRepository.findBySessionIdAndUserId(session.getId(), userId)
                .orElseGet(() -> AcademyAttendanceEntity.builder()
                        .id("att-" + UUID.randomUUID().toString().substring(0, 8))
                        .sessionId(session.getId())
                        .programId(session.getProgram().getId())
                        .userId(userId)
                        .userName(userName)
                        .flatNumber(flatNumber)
                        .build());
        att.setStatus(status);
        att.setCheckInTime(LocalDateTime.now());
        att.setCheckInMethod(method);
        att.setMarkedBy(markedBy);
        return AttendanceResponseDto.fromEntity(attendanceRepository.save(att));
    }

    private AcademyProgramSessionEntity session(String sessionId) {
        return sessionRepository.findById(sessionId)
                .orElseThrow(() -> new IllegalArgumentException("Session not found with ID: " + sessionId));
    }
}
