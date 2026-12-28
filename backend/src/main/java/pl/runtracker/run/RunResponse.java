package pl.runtracker.run;

import java.math.BigDecimal;
import java.time.LocalDate;

public record RunResponse(Long id, LocalDate trainingDate, BigDecimal distanceKm,
                          int durationSeconds, long paceSecondsPerKm,
                          RunType type, String notes) {

    public static RunResponse from(Run run) {
        return new RunResponse(run.getId(), run.getTrainingDate(), run.getDistanceKm(),
                run.getDurationSeconds(), Pace.secondsPerKm(run.getDurationSeconds(), run.getDistanceKm()),
                run.getType(), run.getNotes());
    }
}
