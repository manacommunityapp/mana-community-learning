package com.manacommunity.academy.repository;

import com.manacommunity.academy.domain.entity.AcademyEnrollmentEntity;
import com.manacommunity.academy.domain.enums.EnrollmentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface AcademyEnrollmentRepository extends JpaRepository<AcademyEnrollmentEntity, String> {
    Optional<AcademyEnrollmentEntity> findByProgramIdAndUserId(String programId, Long userId);
    List<AcademyEnrollmentEntity> findByUserId(Long userId);
    List<AcademyEnrollmentEntity> findByProgramId(String programId);
    List<AcademyEnrollmentEntity> findByProgramIdAndStatus(String programId, EnrollmentStatus status);
    Optional<AcademyEnrollmentEntity> findByQrPassCode(String qrPassCode);
    boolean existsByProgramIdAndUserIdAndStatus(String programId, Long userId, EnrollmentStatus status);
}
