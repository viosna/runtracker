package pl.runtracker.run;

import java.math.BigDecimal;

public record RunSummary(long runCount, BigDecimal totalDistanceKm, long totalDurationSeconds,
                         long averagePaceSecondsPerKm, BigDecimal longestRunKm) {}
