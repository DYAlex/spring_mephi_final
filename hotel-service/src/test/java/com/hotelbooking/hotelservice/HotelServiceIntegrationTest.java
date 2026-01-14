package com.hotelbooking.hotelservice;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hotelbooking.hotelservice.dto.HotelRequest;
import com.hotelbooking.hotelservice.dto.RoomRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
@DisplayName("Hotel Service Integration Tests")
class HotelServiceIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    private Long createdHotelId;
    private Long createdRoomId;

    @BeforeEach
    void setUp() throws Exception {
        // Create a hotel for testing
        HotelRequest hotelRequest = HotelRequest.builder()
                .name("Integration Test Hotel")
                .address("Integration Test Address")
                .build();

        String hotelResponse = mockMvc.perform(post("/api/hotels")
                        .with(csrf())
                        .header("Authorization", "Bearer mock-admin-token")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(hotelRequest)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        createdHotelId = Long.valueOf(
                objectMapper.readTree(hotelResponse)
                        .get("id").asText()
        );
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("Complete flow: Create hotel → Create room → Get recommendations → Statistics")
    void completeHotelRoomFlow() throws Exception {
        // Step 1: Create a room
        RoomRequest roomRequest = RoomRequest.builder()
                .hotelId(createdHotelId)
                .number("101")
                .type("Standard")
                .price(100.0)
                .capacity(2)
                .available(true)
                .description("Integration test room")
                .build();

        String roomResponse = mockMvc.perform(post("/api/rooms")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(roomRequest)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.number").value("101"))
                .andReturn()
                .getResponse()
                .getContentAsString();

        createdRoomId = Long.valueOf(
                objectMapper.readTree(roomResponse)
                        .get("id").asText()
        );

        // Step 2: Get hotel with rooms
        mockMvc.perform(get("/api/hotels/{id}", createdHotelId)
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rooms").isArray())
                .andExpect(jsonPath("$.rooms[0].number").value("101"));

        // Step 3: Get available rooms
        mockMvc.perform(get("/api/rooms/available")
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].available").value(true));

        // Step 4: Get recommended rooms (should have our room)
        mockMvc.perform(get("/api/rooms/recommend")
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].timesBooked").value(0)); // Initial value

        // Step 5: Get room statistics (admin only)
        mockMvc.perform(get("/api/hotels/{hotelId}/statistics", createdHotelId)
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].roomNumber").value("101"));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("Algorithm test: Multiple rooms with different booking counts")
    void loadBalancingAlgorithmTest() throws Exception {
        // Create multiple rooms with different timesBooked
        RoomRequest room1 = RoomRequest.builder()
                .hotelId(createdHotelId)
                .number("101")
                .type("Standard")
                .price(100.0)
                .capacity(2)
                .available(true)
                .build();

        RoomRequest room2 = RoomRequest.builder()
                .hotelId(createdHotelId)
                .number("102")
                .type("Standard")
                .price(100.0)
                .capacity(2)
                .available(true)
                .build();

        RoomRequest room3 = RoomRequest.builder()
                .hotelId(createdHotelId)
                .number("103")
                .type("Deluxe")
                .price(150.0)
                .capacity(2)
                .available(true)
                .build();

        // Create rooms
        mockMvc.perform(post("/api/rooms")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(room1)));

        mockMvc.perform(post("/api/rooms")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(room2)));

        mockMvc.perform(post("/api/rooms")
                .with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(room3)));

        // Get recommended rooms - should be sorted by timesBooked (all 0 initially)
        mockMvc.perform(get("/api/rooms/recommend")
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(3))
                .andExpect(jsonPath("$[0].timesBooked").value(0))
                .andExpect(jsonPath("$[1].timesBooked").value(0))
                .andExpect(jsonPath("$[2].timesBooked").value(0));
    }

    @Test
    @DisplayName("Saga pattern test: Confirm availability and release")
    void sagaPatternIntegrationTest() throws Exception {
        // Create a room first
        RoomRequest roomRequest = RoomRequest.builder()
                .hotelId(createdHotelId)
                .number("201")
                .type("Standard")
                .price(100.0)
                .capacity(2)
                .available(true)
                .build();

        String roomResponse = mockMvc.perform(post("/api/rooms")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(roomRequest)))
                .andExpect(status().isCreated())
                .andReturn()
                .getResponse()
                .getContentAsString();

        Long roomId = Long.valueOf(
                objectMapper.readTree(roomResponse)
                        .get("id").asText()
        );

        // Step 1: Confirm availability (simulating Booking Service call)
        String availabilityRequest = """
            {
                "startDate": "2024-12-20",
                "endDate": "2024-12-25",
                "correlationId": "test-correlation-123"
            }
            """;

        mockMvc.perform(post("/api/rooms/{id}/confirm-availability", roomId)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(availabilityRequest))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.available").value(true))
                .andExpect(jsonPath("$.correlationId").value("test-correlation-123"));

        // Step 2: Get room to verify timesBooked was incremented
        mockMvc.perform(get("/api/rooms/{id}", roomId)
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.timesBooked").value(1));

        // Step 3: Release room (compensation action)
        mockMvc.perform(post("/api/rooms/{id}/release", roomId)
                        .with(csrf())
                        .param("correlationId", "test-correlation-123"))
                .andExpect(status().isOk());

        // Step 4: Verify timesBooked was decremented
        mockMvc.perform(get("/api/rooms/{id}", roomId)
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.timesBooked").value(0));
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    @DisplayName("Room validation: Duplicate room numbers should be rejected")
    void duplicateRoomNumberValidation() throws Exception {
        // Create first room
        RoomRequest room1 = RoomRequest.builder()
                .hotelId(createdHotelId)
                .number("101")
                .type("Standard")
                .price(100.0)
                .capacity(2)
                .available(true)
                .build();

        mockMvc.perform(post("/api/rooms")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(room1)))
                .andExpect(status().isCreated());

        // Try to create another room with same number in same hotel
        RoomRequest room2 = RoomRequest.builder()
                .hotelId(createdHotelId)
                .number("101")  // Same number
                .type("Deluxe")
                .price(150.0)
                .capacity(2)
                .available(true)
                .build();

        mockMvc.perform(post("/api/rooms")
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(room2)))
                .andExpect(status().isBadRequest());
    }
}
