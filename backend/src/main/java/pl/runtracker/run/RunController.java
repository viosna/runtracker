package pl.runtracker.run;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/runs")
public class RunController {
    private final RunService service;

    public RunController(RunService service) { this.service = service; }

    @GetMapping
    public List<RunResponse> getRuns() {
        return service.getAll();
    }

    @GetMapping("/summary")
    public RunSummary getSummary() {
        return service.getSummary();
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RunResponse createRun(@Valid @RequestBody CreateRunRequest request) {
        return service.create(request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteRun(@PathVariable Long id) {
        service.delete(id);
    }
}
