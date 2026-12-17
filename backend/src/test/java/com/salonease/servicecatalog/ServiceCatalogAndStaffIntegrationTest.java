package com.salonease.servicecatalog;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.salonease.auth.dto.LoginRequest;
import com.salonease.servicecatalog.dto.CategoryRequest;
import com.salonease.servicecatalog.dto.ServiceRequest;
import com.salonease.staff.dto.CreateStaffRequest;
import com.salonease.staff.dto.StaffLeaveRequest;
import com.salonease.staff.dto.StaffScheduleDayDto;
import com.salonease.staff.dto.UpdateStaffScheduleRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import static org.hamcrest.Matchers.greaterThanOrEqualTo;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestPropertySource(properties = {
        "salonease.admin-bootstrap.name=Catalog Admin",
        "salonease.admin-bootstrap.email=catalog.admin@salonease.local",
        "salonease.admin-bootstrap.phone=+919999999991",
        "salonease.admin-bootstrap.password=AdminPass#2026"
})
class ServiceCatalogAndStaffIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private String loginAsAdmin() throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new LoginRequest("catalog.admin@salonease.local", "AdminPass#2026"))))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode json = objectMapper.readTree(result.getResponse().getContentAsString());
        return json.path("data").path("accessToken").asText();
    }

    @Test
    void publicCatalogAndAdminCrudAndStaffScheduleWorkflow() throws Exception {
        // Public endpoints work without auth
        mockMvc.perform(get("/api/service-categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(greaterThanOrEqualTo(5)));

        mockMvc.perform(get("/api/services"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.length()").value(greaterThanOrEqualTo(9)));

        // Unauthenticated admin mutation blocked
        mockMvc.perform(post("/api/admin/services")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isUnauthorized());

        String adminToken = loginAsAdmin();

        // Create new category
        MvcResult catRes = mockMvc.perform(post("/api/admin/service-categories")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(
                                new CategoryRequest("Spa Wellness", null, "Aromatherapy treatments", 10, true))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.slug").value("spa-wellness"))
                .andReturn();
        long categoryId = objectMapper.readTree(catRes.getResponse().getContentAsString())
                .path("data").path("id").asLong();

        // Create new service
        MvcResult svcRes = mockMvc.perform(post("/api/admin/services")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new ServiceRequest(
                                categoryId,
                                "Aromatherapy Back Ritual",
                                null,
                                "Relaxing herbal oil back ritual",
                                new BigDecimal("1200.00"),
                                45,
                                10,
                                null,
                                true,
                                null,
                                true
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.price").value(1200.0))
                .andReturn();
        long serviceId = objectMapper.readTree(svcRes.getResponse().getContentAsString())
                .path("data").path("id").asLong();

        // Create staff member specialized in the new service
        MvcResult staffRes = mockMvc.perform(post("/api/admin/staff")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new CreateStaffRequest(
                                "Meera Kapoor",
                                "meera.stylist@salonease.local",
                                "+919888877776",
                                "StylistPass1!",
                                "Meera K.",
                                "Senior Spa Specialist",
                                "8 years in holistic spa rituals",
                                8,
                                null,
                                true,
                                List.of(1L, serviceId)
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.displayName").value("Meera K."))
                .andExpect(jsonPath("$.data.services.length()").value(2))
                .andReturn();
        long staffId = objectMapper.readTree(staffRes.getResponse().getContentAsString())
                .path("data").path("id").asLong();

        // Public staff filter by serviceId finds Meera
        mockMvc.perform(get("/api/staff").param("serviceId", String.valueOf(serviceId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].displayName").value("Meera K."));

        // Invalid schedule rejected (startTime after endTime)
        mockMvc.perform(put("/api/admin/staff/" + staffId + "/schedule")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new UpdateStaffScheduleRequest(List.of(
                                new StaffScheduleDayDto(1, true, LocalTime.of(18, 0), LocalTime.of(10, 0), null, null)
                        )))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.data.errorCode").value("INVALID_SCHEDULE_HOURS"));

        // Valid schedule update succeeds
        mockMvc.perform(put("/api/admin/staff/" + staffId + "/schedule")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new UpdateStaffScheduleRequest(List.of(
                                new StaffScheduleDayDto(1, true, LocalTime.of(10, 0), LocalTime.of(19, 0),
                                        LocalTime.of(13, 30), LocalTime.of(14, 15))
                        )))))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].startTime").value("10:00:00"));

        // Add leave date
        mockMvc.perform(post("/api/admin/staff/" + staffId + "/leaves")
                        .header("Authorization", "Bearer " + adminToken)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new StaffLeaveRequest(
                                LocalDate.now().plusDays(10), true, null, null, "Personal leave"
                        ))))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.data.fullDay").value(true));

        // Deactivate service
        mockMvc.perform(delete("/api/admin/services/" + serviceId)
                        .header("Authorization", "Bearer " + adminToken))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/services/" + serviceId))
                .andExpect(status().isNotFound());
    }
}
