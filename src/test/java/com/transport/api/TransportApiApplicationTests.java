package com.transport.api;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.transport.api.repository.DriverRepository;
import com.transport.api.repository.OrderRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.LocalDate;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class TransportApiApplicationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private OrderRepository orderRepository;

    @Autowired
    private DriverRepository driverRepository;

    private String authHeader;

    @BeforeEach
    void setUp() throws Exception {
        orderRepository.deleteAll();
        driverRepository.deleteAll();
        authHeader = "Bearer " + authenticate();
    }

    @Test
    void rejectsRequestsWithoutToken() throws Exception {
        mockMvc.perform(get("/api/orders"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void createsAndListsOnlyActiveDrivers() throws Exception {
        MvcResult activeResult = mockMvc.perform(post("/api/drivers")
                        .header("Authorization", authHeader)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Miguel Torres\",\"licenseNumber\":\"LIC-3041\",\"active\":true}"))
                .andExpect(status().isCreated())
                .andReturn();
        String activeId = readField(activeResult, "id");

        mockMvc.perform(post("/api/drivers")
                        .header("Authorization", authHeader)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Sofia Reyes\",\"licenseNumber\":\"LIC-7712\",\"active\":false}"))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/drivers/active").header("Authorization", authHeader))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].id").value(activeId));
    }

    @Test
    void handlesOrderAssignmentAttachmentsFiltersAndStatusFlow() throws Exception {
        MvcResult driverResult = mockMvc.perform(post("/api/drivers")
                        .header("Authorization", authHeader)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Daniel Ortega\",\"licenseNumber\":\"LIC-9102\",\"active\":true}"))
                .andExpect(status().isCreated())
                .andReturn();
        String driverId = readField(driverResult, "id");

        MvcResult orderResult = mockMvc.perform(post("/api/orders")
                        .header("Authorization", authHeader)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"origin\":\"Leon\",\"destination\":\"Toluca\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("CREATED"))
                .andReturn();
        String orderId = readField(orderResult, "id");

        mockMvc.perform(post("/api/orders/" + orderId + "/assign")
                        .header("Authorization", authHeader)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"driverId\":\"" + driverId + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.driver.id").value(driverId));

        MockMultipartFile pdf = new MockMultipartFile("file", "remision.pdf", "application/pdf", "%PDF-1.4".getBytes());
        mockMvc.perform(multipart("/api/orders/" + orderId + "/assignment/document")
                        .file(pdf)
                        .header("Authorization", authHeader))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.documentPath").isNotEmpty());

        MockMultipartFile jpg = new MockMultipartFile("file", "entrega.jpg", "image/jpeg", "jpg-data".getBytes());
        mockMvc.perform(multipart("/api/orders/" + orderId + "/assignment/image")
                        .file(jpg)
                        .header("Authorization", authHeader))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.imagePath").isNotEmpty());

        mockMvc.perform(get("/api/orders")
                        .param("status", "CREATED")
                        .param("date", LocalDate.now().toString())
                        .param("origin", "leon")
                        .param("destination", "tol")
                        .header("Authorization", authHeader))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(orderId));

        mockMvc.perform(get("/api/orders/" + orderId)
                        .header("Authorization", authHeader))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(orderId));

        mockMvc.perform(patch("/api/orders/" + orderId + "/status")
                        .header("Authorization", authHeader)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"status\":\"IN_TRANSIT\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("IN_TRANSIT"));
    }

    @Test
    void returnsValidationErrorsForInvalidOrderPayload() throws Exception {
        mockMvc.perform(post("/api/orders")
                        .header("Authorization", authHeader)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.details.origin").isNotEmpty())
                .andExpect(jsonPath("$.details.destination").isNotEmpty());
    }

    @Test
    void exposesOpenApiDocumentationWithoutAuth() throws Exception {
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.openapi").isNotEmpty());
    }

    private String authenticate() throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"admin123\"}"))
                .andExpect(status().isOk())
                .andReturn();
        return readField(result, "token");
    }

    private String readField(MvcResult result, String field) throws Exception {
        return objectMapper.readTree(result.getResponse().getContentAsString()).get(field).asText();
    }
}
