package com.hotelbooking.bookingservice.service;

import com.hotelbooking.bookingservice.client.HotelServiceClient;
import com.hotelbooking.bookingservice.client.dto.HotelRoomResponse;
import com.hotelbooking.bookingservice.dto.AvailabilityRequest;
import com.hotelbooking.bookingservice.dto.AvailabilityResponse;
import com.hotelbooking.bookingservice.dto.BookingRequest;
import com.hotelbooking.bookingservice.dto.BookingResponse;
import com.hotelbooking.bookingservice.exception.BadRequestException;
import com.hotelbooking.bookingservice.exception.ResourceNotFoundException;
import com.hotelbooking.bookingservice.mapper.BookingMapper;
import com.hotelbooking.bookingservice.model.Booking;
import com.hotelbooking.bookingservice.model.User;
import com.hotelbooking.bookingservice.repository.BookingRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.cloud.client.circuitbreaker.CircuitBreakerFactory;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("Booking Service Unit Tests")
class BookingServiceUnitTest {

    @Mock
    private BookingRepository bookingRepository;

    @Mock
    private BookingMapper bookingMapper;

    @Mock
    private UserService userService;

    @Mock
    private HotelServiceClient hotelServiceClient;

    @Mock
    private CircuitBreakerFactory circuitBreakerFactory;

    @InjectMocks
    private BookingService bookingService;

    private User testUser;
    private BookingRequest bookingRequest;
    private Booking booking;
    private HotelRoomResponse roomResponse;

    @BeforeEach
    void setUp() {
        testUser = User.builder()
                .id(1L)
                .username("testuser")
                .role(User.Role.USER)
                .build();

        bookingRequest = BookingRequest.builder()
                .roomId(101L)
                .startDate(LocalDate.now().plusDays(1))
                .endDate(LocalDate.now().plusDays(3))
                .autoSelect(false)
                .build();

        booking = Booking.builder()
                .id(1L)
                .user(testUser)
                .roomId(101L)
                .hotelId(1L)
                .startDate(LocalDate.now().plusDays(1))
                .endDate(LocalDate.now().plusDays(3))
                .status(Booking.Status.PENDING)
                .build();

        roomResponse = HotelRoomResponse.builder()
                .id(101L)
                .hotelId(1L)
                .price(100.0)
                .available(true)
                .timesBooked(5)
                .build();
    }

    @Test
    @DisplayName("Should create booking successfully with saga pattern")
    void createBooking_Success() {
        // Given
        when(userService.getUserByUsername("testuser")).thenReturn(testUser);
        when(bookingRepository.findByCorrelationId(anyString())).thenReturn(Optional.empty());
        when(bookingMapper.toEntity(any(BookingRequest.class))).thenReturn(booking);
        when(hotelServiceClient.getRoomById(101L)).thenReturn(roomResponse);

        AvailabilityResponse availabilityResponse = new AvailabilityResponse();
        availabilityResponse.setAvailable(true);
        availabilityResponse.setRoomId(101L);

        when(hotelServiceClient.confirmAvailability(anyLong(), any(AvailabilityRequest.class)))
                .thenReturn(availabilityResponse);
        when(bookingRepository.save(any(Booking.class))).thenReturn(booking);

        // When
        BookingResponse response = bookingService.createBooking("testuser", bookingRequest);

        // Then
        assertThat(response).isNotNull();
        verify(bookingRepository, times(2)).save(any(Booking.class));
        verify(hotelServiceClient).confirmAvailability(anyLong(), any(AvailabilityRequest.class));
    }

    @Test
    @DisplayName("Should throw exception for invalid dates")
    void createBooking_InvalidDates() {
        // Given
        bookingRequest.setEndDate(LocalDate.now().minusDays(1)); // End before start

        // When & Then
        assertThatThrownBy(() -> bookingService.createBooking("testuser", bookingRequest))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("End date must be after or equal to start date");
    }

    @Test
    @DisplayName("Should perform compensation when hotel service unavailable")
    void createBooking_HotelServiceUnavailable() {
        // Given
        when(userService.getUserByUsername("testuser")).thenReturn(testUser);
        when(bookingRepository.findByCorrelationId(anyString())).thenReturn(Optional.empty());
        when(bookingMapper.toEntity(any(BookingRequest.class))).thenReturn(booking);
        when(hotelServiceClient.getRoomById(101L)).thenReturn(roomResponse);
        when(bookingRepository.save(any(Booking.class))).thenReturn(booking);

        when(hotelServiceClient.confirmAvailability(anyLong(), any(AvailabilityRequest.class)))
                .thenThrow(new RuntimeException("Service unavailable"));

        // When & Then
        assertThatThrownBy(() -> bookingService.createBooking("testuser", bookingRequest))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("Failed to create booking");

        verify(bookingRepository, times(2)).save(any(Booking.class));
        verify(hotelServiceClient).releaseRoom(anyLong(), anyString());
    }

    @Test
    @DisplayName("Should cancel booking successfully")
    void cancelBooking_Success() {
        // Given
        when(userService.getUserByUsername("testuser")).thenReturn(testUser);
        when(bookingRepository.findById(1L)).thenReturn(Optional.of(booking));
        booking.setStatus(Booking.Status.CONFIRMED);
        when(bookingRepository.save(any(Booking.class))).thenReturn(booking);

        // When
        BookingResponse response = bookingService.cancelBooking(1L, "testuser");

        // Then
        assertThat(response).isNotNull();
        assertThat(booking.getStatus()).isEqualTo(Booking.Status.CANCELLED);
        verify(hotelServiceClient).releaseRoom(anyLong(), anyString());
    }

    @Test
    @DisplayName("Should throw exception when cancelling non-existent booking")
    void cancelBooking_NotFound() {
        // Given
        when(userService.getUserByUsername("testuser")).thenReturn(testUser);
        when(bookingRepository.findById(1L)).thenReturn(Optional.empty());

        // When & Then
        assertThatThrownBy(() -> bookingService.cancelBooking(1L, "testuser"))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Booking not found");
    }

    @Test
    @DisplayName("Should return user bookings")
    void getUserBookings_Success() {
        // Given
        when(userService.getUserByUsername("testuser")).thenReturn(testUser);
        when(bookingRepository.findByUserId(1L)).thenReturn(List.of(booking));

        // When
        List<BookingResponse> responses = bookingService.getUserBookings("testuser");

        // Then
        assertThat(responses).hasSize(1);
        verify(bookingRepository).findByUserId(1L);
    }
}
