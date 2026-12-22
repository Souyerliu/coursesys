package com.example.coursesys.api;

import com.example.coursesys.controller.AdminStatsController;
import com.example.coursesys.dto.response.ClassStatsResponse;
import com.example.coursesys.dto.response.RoundStatsResponse;
import com.example.coursesys.dto.response.StatsOverviewResponse;
import com.example.coursesys.service.stats.StatsService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class AdminStatsControllerTest {

    @Mock
    private StatsService statsService;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        AdminStatsController controller = new AdminStatsController(statsService);
        mockMvc = MockMvcBuilders.standaloneSetup(controller).build();
    }

    @Test
    void overview_shouldReturnStats() throws Exception {
        StatsOverviewResponse resp = new StatsOverviewResponse();
        resp.setStudentCount(2000L);
        resp.setCourseCount(1885L);
        resp.setClassCount(3142L);
        resp.setTotalCapacity(140514L);
        resp.setEnrolledCount(0L);
        resp.setPendingReleaseCount(0L);
        resp.setFillRate(0.0);
        when(statsService.overview()).thenReturn(resp);

        mockMvc.perform(get("/api/admin/stats/overview"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("OK"))
                .andExpect(jsonPath("$.data.studentCount").value(2000))
                .andExpect(jsonPath("$.data.classCount").value(3142));
    }

    @Test
    void rounds_shouldReturnList() throws Exception {
        RoundStatsResponse r = new RoundStatsResponse();
        r.setRoundNo(1);
        r.setState("PUBLISHED");
        r.setBidCount(5000L);
        r.setBidStudentCount(1400L);
        r.setWinnerCount(2400L);
        r.setLoserCount(2600L);
        r.setWithdrawnBidCount(300L);
        r.setAveragePoints(42.6);
        when(statsService.roundStats()).thenReturn(List.of(r));

        mockMvc.perform(get("/api/admin/stats/rounds"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("OK"))
                .andExpect(jsonPath("$.data[0].roundNo").value(1))
                .andExpect(jsonPath("$.data[0].winnerCount").value(2400));
    }

    @Test
    void classes_shouldReturnList() throws Exception {
        ClassStatsResponse c = new ClassStatsResponse();
        c.setClassId(123L);
        c.setJxbmc("(2026-2027-2)-COMM0707.01");
        c.setCourseName("设计的秘密");
        c.setCapacity(40);
        c.setEnrolledCount(40);
        c.setPendingReleaseCount(0);
        c.setAvailableCount(0);
        c.setFillRate(1.0);
        c.setBidCount(860L);
        when(statsService.classStats(anyString(), anyInt())).thenReturn(List.of(c));

        mockMvc.perform(get("/api/admin/stats/classes").param("sort", "fillRate").param("limit", "20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value("OK"))
                .andExpect(jsonPath("$.data[0].classId").value(123))
                .andExpect(jsonPath("$.data[0].fillRate").value(1.0));
    }
}