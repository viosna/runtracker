package pl.runtracker.run;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;

@Entity
@Table(name = "training_runs")
public class Run {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private LocalDate trainingDate;

    @Column(nullable = false, precision = 6, scale = 2)
    private BigDecimal distanceKm;

    @Column(nullable = false)
    private int durationSeconds;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private RunType type;

    @Column(nullable = false, length = 300)
    private String notes;

    protected Run() {}

    public Run(LocalDate trainingDate, BigDecimal distanceKm, int durationSeconds,
               RunType type, String notes) {
        this.trainingDate = trainingDate;
        this.distanceKm = distanceKm;
        this.durationSeconds = durationSeconds;
        this.type = type;
        this.notes = notes;
    }

    public Long getId() { return id; }
    public LocalDate getTrainingDate() { return trainingDate; }
    public BigDecimal getDistanceKm() { return distanceKm; }
    public int getDurationSeconds() { return durationSeconds; }
    public RunType getType() { return type; }
    public String getNotes() { return notes; }
}
