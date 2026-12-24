package com.manacommunity.academy.dto;

import lombok.*;


@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EnrollProgramRequest {

    private String userPhone;
    private String paymentId;
}
