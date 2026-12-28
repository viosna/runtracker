package pl.runtracker;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import pl.runtracker.run.RunRepository;
import java.time.LocalDate;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:runtracker_test;DB_CLOSE_DELAY=-1",
        "spring.jpa.hibernate.ddl-auto=create-drop"
})
@AutoConfigureMockMvc
class RunApiTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper mapper;
    @Autowired RunRepository repository;

    private String runJson(double distance, int seconds) {
        return """
                {"trainingDate":"%s","distanceKm":%s,"durationSeconds":%d,"type":"EASY","notes":"Test"}
                """.formatted(LocalDate.now(), distance, seconds);
    }

    @BeforeEach
    void clearDatabase() { repository.deleteAll(); }

    @Test
    void getEmptyList() throws Exception {
        mvc.perform(get("/api/runs")).andExpect(status().isOk()).andExpect(content().json("[]"));
    }

    @Test
    void postCreatesRunAndCalculatesPace() throws Exception {
        mvc.perform(post("/api/runs").contentType(MediaType.APPLICATION_JSON).content(runJson(10, 3000)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.paceSecondsPerKm").value(300));
        mvc.perform(get("/api/runs")).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].distanceKm").value(10.0))
                .andExpect(jsonPath("$[0].type").value("EASY"));
    }

    @Test
    void summaryUsesDistanceWeightedPace() throws Exception {
        createRun(5, 1200); // 4:00/km
        createRun(10, 3600); // 6:00/km
        mvc.perform(get("/api/runs/summary")).andExpect(status().isOk())
                .andExpect(jsonPath("$.runCount").value(2))
                .andExpect(jsonPath("$.totalDistanceKm").value(15.0))
                .andExpect(jsonPath("$.totalDurationSeconds").value(4800))
                .andExpect(jsonPath("$.averagePaceSecondsPerKm").value(320))
                .andExpect(jsonPath("$.longestRunKm").value(10.0));
    }

    @Test
    void emptySummaryHasZeroValues() throws Exception {
        mvc.perform(get("/api/runs/summary")).andExpect(status().isOk())
                .andExpect(jsonPath("$.runCount").value(0))
                .andExpect(jsonPath("$.totalDurationSeconds").value(0))
                .andExpect(jsonPath("$.averagePaceSecondsPerKm").value(0));
    }

    @Test
    void zeroDistanceIsRejected() throws Exception {
        mvc.perform(post("/api/runs").contentType(MediaType.APPLICATION_JSON).content(runJson(0, 1200)))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/runs")).andExpect(content().json("[]"));
    }

    @Test
    void zeroDurationIsRejected() throws Exception {
        mvc.perform(post("/api/runs").contentType(MediaType.APPLICATION_JSON).content(runJson(5, 0)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void futureDateIsRejected() throws Exception {
        String body = runJson(5, 1200).replace(LocalDate.now().toString(), LocalDate.now().plusDays(1).toString());
        mvc.perform(post("/api/runs").contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isBadRequest());
    }

    @Test
    void deleteRemovesRunAndUpdatesSummary() throws Exception {
        long id = createRun(5, 1500);
        mvc.perform(delete("/api/runs/{id}", id)).andExpect(status().isNoContent());
        mvc.perform(get("/api/runs")).andExpect(content().json("[]"));
        mvc.perform(get("/api/runs/summary")).andExpect(jsonPath("$.runCount").value(0));
    }

    @Test
    void missingRunReturns404() throws Exception {
        mvc.perform(delete("/api/runs/99999")).andExpect(status().isNotFound());
    }

    @Test
    void roundsPaceToNearestSecond() throws Exception {
        mvc.perform(post("/api/runs").contentType(MediaType.APPLICATION_JSON).content(runJson(3, 1000)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.paceSecondsPerKm").value(333));
    }

    private long createRun(double distance, int seconds) throws Exception {
        String body = mvc.perform(post("/api/runs").contentType(MediaType.APPLICATION_JSON).content(runJson(distance, seconds)))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return mapper.readTree(body).get("id").asLong();
    }
}
