package com.manacommunity.academy.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class InstructorApplicationRequest {

    private String profession;
    private String bio;
    private String profilePicUrl;
    @NotBlank(message = "Skills are required")
    private String skills;

    private Integer experienceYears;
}
