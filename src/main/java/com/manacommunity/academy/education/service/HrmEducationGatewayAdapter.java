package com.manacommunity.academy.education.service;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;

@Component
public class HrmEducationGatewayAdapter implements EducationHrGateway {

    @Override
    public long createEmployee(long hrOrganizationId, long communityId, long manaUserId, String firstName, String lastName,
                               String email, String phone, String employmentType, LocalDate joiningDate,
                               Long designationId, Long departmentId, Long branchId, long createdBy) {
        throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                "HRM service bridge requires the external HRM microservice integration");
    }

    @Override
    public void startOffboarding(long hrOrganizationId, long hrEmployeeId, String status, LocalDate exitDate) {
        throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                "HRM service bridge requires the external HRM microservice integration");
    }
}
