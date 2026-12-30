package com.learnsphere.course.dto.request;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public record UpdateRatingSummaryRequest(
        @NotNull(message = "Average rating is required")
        @DecimalMin(value = "0.00", message = "Average rating must be >= 0.00")
        @DecimalMax(value = "5.00", message = "Average rating must be <= 5.00")
        BigDecimal averageRating,

        @Min(value = 0, message = "Rating count must be >= 0")
        int ratingCount
) {
}
