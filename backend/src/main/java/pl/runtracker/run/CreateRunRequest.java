package pl.runtracker.run;

import jakarta.validation.constraints.*;
import java.math.BigDecimal;
import java.time.LocalDate;

public record CreateRunRequest(
    @NotNull @PastOrPresent LocalDate trainingDate,
    @NotNull @DecimalMin("0.01") @DecimalMax("1000.00")
    @Digits(integer = 4, fraction = 2) BigDecimal distanceKm,
    @NotNull @Min(1) @Max(604800) Integer durationSeconds,
    @NotNull RunType type,
    @Size(max = 300) String notes
) {}
