package pl.runtracker.run;

import java.math.BigDecimal;
import java.math.RoundingMode;

final class Pace {
    private Pace() {}

    static long secondsPerKm(long durationSeconds, BigDecimal distanceKm) {
        if (distanceKm.signum() == 0) return 0L;
        return BigDecimal.valueOf(durationSeconds)
                .divide(distanceKm, 0, RoundingMode.HALF_UP).longValueExact();
    }
}
