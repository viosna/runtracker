package pl.runtracker.run;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.math.BigDecimal;
import java.util.List;

@Service
public class RunService {
    private final RunRepository repository;

    public RunService(RunRepository repository) { this.repository = repository; }

    @Transactional(readOnly = true)
    public List<RunResponse> getAll() {
        return repository.findAllByOrderByTrainingDateDescIdDesc()
                .stream().map(RunResponse::from).toList();
    }

    @Transactional
    public RunResponse create(CreateRunRequest request) {
        String notes = request.notes() == null ? "" : request.notes().strip();
        Run run = new Run(request.trainingDate(), request.distanceKm(),
                request.durationSeconds(), request.type(), notes);
        return RunResponse.from(repository.save(run));
    }

    @Transactional(readOnly = true)
    public RunSummary getSummary() {
        List<Run> runs = repository.findAll();
        BigDecimal totalDistance = BigDecimal.ZERO;
        BigDecimal longest = BigDecimal.ZERO;
        long totalDuration = 0;
        for (Run run : runs) {
            totalDistance = totalDistance.add(run.getDistanceKm());
            totalDuration += run.getDurationSeconds();
            longest = longest.max(run.getDistanceKm());
        }
        // Średnie tempo jest ważone dystansem: łączny czas / łączny dystans.
        return new RunSummary(runs.size(), totalDistance, totalDuration,
                Pace.secondsPerKm(totalDuration, totalDistance), longest);
    }

    @Transactional
    public void delete(Long id) {
        Run run = repository.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Nie znaleziono treningu."));
        repository.delete(run);
    }
}
