package com.manacommunity.academy.dto;

import com.manacommunity.academy.domain.enums.AttendanceStatus;
import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class MarkAttendanceRequest {

    /** Who attended. Instructors and managers name the learner; leave empty to check yourself in. */
    private Long userId;

    private String userName;
    private AttendanceStatus status;
    private String checkInMethod; // QR_SCAN, MANUAL_INSTRUCTOR, ADMIN
    /** The code shown at the session; needed to check yourself in. */
    private String qrCodeScanned;
}
