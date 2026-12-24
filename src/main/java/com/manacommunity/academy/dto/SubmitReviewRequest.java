package com.manacommunity.academy.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class SubmitReviewRequest {

    @NotNull(message = "Rating is required")
    @Min(1)
    @Max(5)
    private Integer overallRating;

    private Integer instructorRating;
    private Integer contentRating;
    private String reviewComment;
    private Boolean wouldRecommend;
}
