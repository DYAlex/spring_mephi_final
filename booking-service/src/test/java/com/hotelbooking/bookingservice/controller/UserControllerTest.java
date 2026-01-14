package com.hotelbooking.bookingservice.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.hotelbooking.bookingservice.dto.AuthRequest;
import com.hotelbooking.bookingservice.dto.AuthResponse;
import com.hotelbooking.bookingservice.dto.UserRequest;
import com.hotelbooking.bookingservice.dto.UserResponse;
import com.hotelbooking.bookingservice.model.User;
import com.hotelbooking.bookingservice.security.JwtTokenProvider;
import com.hotelbooking.bookingservice.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ExtendWith(MockitoExtension.class)
@ActiveProfiles("test")
@Transactional
@DisplayName("User Controller Tests")
class UserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private UserService userService;

    @MockBean
    private JwtTokenProvider jwtTokenProvider;

    private UserRequest userRequest;
    private UserResponse userResponse;
    private AuthRequest authRequest;
    private AuthResponse authResponse;

    @BeforeEach
    void setUp() {
        userRequest = UserRequest.builder()
                .username("testuser")
                .password("password123")
                .role(User.Role.USER)
                .build();

        userResponse = UserResponse.builder()
                .id(1L)
                .username("testuser")
                .role(User.Role.USER)
                .build();

        authRequest = AuthRequest.builder()
                .username("testuser")
                .password("password123")
                .build();

        authResponse = AuthResponse.builder()
                .token("jwt-token")
                .username("testuser")
                .role("USER")
                .userId(1L)
                .build();
    }

    @Nested
    @DisplayName("Public Endpoints")
    class PublicEndpointsTests {

        @Test
        @DisplayName("POST /api/bookings/user/register - Should register user successfully")
        void registerUser_Success() throws Exception {
            when(userService.registerUser(any(UserRequest.class))).thenReturn(userResponse);

            mockMvc.perform(post("/api/bookings/user/register")
                            .with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(userRequest)))
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.username").value("testuser"))
                    .andExpect(jsonPath("$.role").value("USER"));

            verify(userService).registerUser(any(UserRequest.class));
        }

        @Test
        @DisplayName("POST /api/bookings/user/register - Should return 400 for duplicate username")
        void registerUser_DuplicateUsername() throws Exception {
            when(userService.registerUser(any(UserRequest.class)))
                    .thenThrow(new RuntimeException("Username already exists"));

            mockMvc.perform(post("/api/bookings/user/register")
                            .with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(userRequest)))
                    .andExpect(status().isBadRequest());

            verify(userService).registerUser(any(UserRequest.class));
        }

        @Test
        @DisplayName("POST /api/bookings/user/auth - Should authenticate successfully")
        void authenticate_Success() throws Exception {
            when(userService.authenticate(any(AuthRequest.class))).thenReturn(authResponse);

            mockMvc.perform(post("/api/bookings/user/auth")
                            .with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(authRequest)))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.token").value("jwt-token"))
                    .andExpect(jsonPath("$.username").value("testuser"));

            verify(userService).authenticate(any(AuthRequest.class));
        }

        @Test
        @DisplayName("POST /api/bookings/user/auth - Should return 401 for invalid credentials")
        void authenticate_InvalidCredentials() throws Exception {
            when(userService.authenticate(any(AuthRequest.class)))
                    .thenThrow(new RuntimeException("Invalid credentials"));

            mockMvc.perform(post("/api/bookings/user/auth")
                            .with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(authRequest)))
                    .andExpect(status().isUnauthorized());

            verify(userService).authenticate(any(AuthRequest.class));
        }
    }

    @Nested
    @DisplayName("Admin Endpoints")
    class AdminEndpointsTests {

        @Test
        @WithMockUser(roles = "ADMIN")
        @DisplayName("POST /api/bookings/user - Admin should create user")
        void createUser_Admin_Success() throws Exception {
            when(userService.registerUser(any(UserRequest.class))).thenReturn(userResponse);

            mockMvc.perform(post("/api/bookings/user")
                            .with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(userRequest)))
                    .andExpect(status().isCreated());

            verify(userService).registerUser(any(UserRequest.class));
        }

        @Test
        @WithMockUser(roles = "USER")
        @DisplayName("POST /api/bookings/user - User should get 403")
        void createUser_User_Forbidden() throws Exception {
            mockMvc.perform(post("/api/bookings/user")
                            .with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(userRequest)))
                    .andExpect(status().isForbidden());
        }

        @Test
        @WithMockUser(roles = "ADMIN")
        @DisplayName("PATCH /api/bookings/user - Admin should update user")
        void updateUser_Admin_Success() throws Exception {
            when(userService.updateUser(anyLong(), any(UserRequest.class))).thenReturn(userResponse);

            mockMvc.perform(patch("/api/bookings/user")
                            .with(csrf())
                            .param("id", "1")
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(userRequest)))
                    .andExpect(status().isOk());

            verify(userService).updateUser(anyLong(), any(UserRequest.class));
        }

        @Test
        @WithMockUser(roles = "ADMIN")
        @DisplayName("GET /api/bookings/users - Admin should get all users")
        void getAllUsers_Admin_Success() throws Exception {
            when(userService.getAllUsers()).thenReturn(List.of(userResponse));

            mockMvc.perform(get("/api/bookings/users")
                            .with(csrf()))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$[0].username").value("testuser"));

            verify(userService).getAllUsers();
        }

        @Test
        @WithMockUser(roles = "ADMIN")
        @DisplayName("DELETE /api/bookings/user/{id} - Admin should delete user")
        void deleteUser_Admin_Success() throws Exception {
            doNothing().when(userService).deleteUser(anyLong());

            mockMvc.perform(delete("/api/bookings/user/{id}", 1L)
                            .with(csrf()))
                    .andExpect(status().isNoContent());

            verify(userService).deleteUser(anyLong());
        }

        @Test
        @WithMockUser(roles = "USER")
        @DisplayName("DELETE /api/bookings/user/{id} - User should get 403")
        void deleteUser_User_Forbidden() throws Exception {
            mockMvc.perform(delete("/api/bookings/user/{id}", 1L)
                            .with(csrf()))
                    .andExpect(status().isForbidden());
        }
    }

    @Nested
    @DisplayName("Validation Tests")
    class ValidationTests {

        @Test
        @DisplayName("Should validate registration request")
        void registerUser_Validation() throws Exception {
            UserRequest invalidRequest = UserRequest.builder()
                    .username("")  // Empty username
                    .password("")  // Empty password
                    .build();

            mockMvc.perform(post("/api/bookings/user/register")
                            .with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(invalidRequest)))
                    .andExpect(status().isBadRequest());
        }

        @Test
        @DisplayName("Should validate authentication request")
        void authenticate_Validation() throws Exception {
            AuthRequest invalidRequest = AuthRequest.builder()
                    .username("")
                    .password("")
                    .build();

            mockMvc.perform(post("/api/bookings/user/auth")
                            .with(csrf())
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(objectMapper.writeValueAsString(invalidRequest)))
                    .andExpect(status().isBadRequest());
        }
    }
}
