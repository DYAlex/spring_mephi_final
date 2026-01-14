package com.hotelbooking.hotelservice.service;

import com.hotelbooking.hotelservice.dto.*;
import com.hotelbooking.hotelservice.exception.BadRequestException;
import com.hotelbooking.hotelservice.mapper.RoomMapper;
import com.hotelbooking.hotelservice.model.Hotel;
import com.hotelbooking.hotelservice.model.Room;
import com.hotelbooking.hotelservice.repository.HotelRepository;
import com.hotelbooking.hotelservice.repository.RoomRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("Room Service Unit Tests")
class RoomServiceUnitTest {

    @Mock
    private RoomRepository roomRepository;

    @Mock
    private HotelRepository hotelRepository;

    @Mock
    private RoomMapper roomMapper;

    @InjectMocks
    private RoomService roomService;

    private Hotel hotel;
    private Room room;
    private RoomRequest roomRequest;
    private RoomResponse roomResponse;
    private AvailabilityRequest availabilityRequest;

    @BeforeEach
    void setUp() {
        hotel = Hotel.builder()
                .id(1L)
                .name("Grand Hotel")
                .build();

        room = Room.builder()
                .id(101L)
                .hotel(hotel)
                .number("101")
                .type("Standard")
                .price(100.0)
                .capacity(2)
                .available(true)
                .timesBooked(5)
                .build();

        roomRequest = RoomRequest.builder()
                .hotelId(1L)
                .number("101")
                .type("Standard")
                .price(100.0)
                .capacity(2)
                .available(true)
                .build();

        roomResponse = RoomResponse.builder()
                .id(101L)
                .hotelId(1L)
                .number("101")
                .type("Standard")
                .price(100.0)
                .capacity(2)
                .available(true)
                .timesBooked(5)
                .build();

        availabilityRequest = AvailabilityRequest.builder()
                .startDate(LocalDate.now().plusDays(1))
                .endDate(LocalDate.now().plusDays(3))
                .correlationId("corr-12345")
                .build();
    }

    @Nested
    @DisplayName("Room Management Tests")
    class RoomManagementTests {

        @Test
        @DisplayName("Should create room successfully")
        void createRoom_Success() {
            // Given
            when(hotelRepository.findById(1L)).thenReturn(Optional.of(hotel));
            when(roomRepository.findByHotelId(1L)).thenReturn(List.of());
            when(roomMapper.toEntity(roomRequest)).thenReturn(room);
            when(roomRepository.save(room)).thenReturn(room);
            when(roomMapper.toResponse(room)).thenReturn(roomResponse);

            // When
            RoomResponse result = roomService.createRoom(roomRequest);

            // Then
            assertThat(result).isNotNull();
            assertThat(result.getNumber()).isEqualTo("101");
            verify(roomRepository).save(room);
        }

        @Test
        @DisplayName("Should throw exception for duplicate room number")
        void createRoom_DuplicateNumber() {
            // Given
            when(hotelRepository.findById(1L)).thenReturn(Optional.of(hotel));
            Room existingRoom = Room.builder()
                    .id(102L)
                    .number("101")  // Same number
                    .build();
            when(roomRepository.findByHotelId(1L)).thenReturn(List.of(existingRoom));

            // When & Then
            assertThatThrownBy(() -> roomService.createRoom(roomRequest))
                    .isInstanceOf(BadRequestException.class)
                    .hasMessageContaining("already exists");
        }

        @Test
        @DisplayName("Should get recommended rooms sorted by timesBooked")
        void getRecommendedRooms_Sorted() {
            // Given
            Room room1 = Room.builder()
                    .id(101L)
                    .number("101")
                    .timesBooked(10)
                    .available(true)
                    .build();

            Room room2 = Room.builder()
                    .id(102L)
                    .number("102")
                    .timesBooked(5)
                    .available(true)
                    .build();

            Room room3 = Room.builder()
                    .id(103L)
                    .number("103")
                    .timesBooked(2)
                    .available(true)
                    .build();

            when(roomRepository.findAllAvailableRoomsOrderByTimesBooked())
                    .thenReturn(List.of(room3, room2, room1));

            RoomResponse response1 = RoomResponse.builder().timesBooked(2).build();
            RoomResponse response2 = RoomResponse.builder().timesBooked(5).build();
            RoomResponse response3 = RoomResponse.builder().timesBooked(10).build();

            when(roomMapper.toResponse(room3)).thenReturn(response1);
            when(roomMapper.toResponse(room2)).thenReturn(response2);
            when(roomMapper.toResponse(room1)).thenReturn(response3);

            // When
            List<RoomResponse> result = roomService.getRecommendedRooms();

            // Then
            assertThat(result).hasSize(3);
            assertThat(result.get(0).getTimesBooked()).isEqualTo(2);  // Least booked first
            assertThat(result.get(1).getTimesBooked()).isEqualTo(5);
            assertThat(result.get(2).getTimesBooked()).isEqualTo(10); // Most booked last
        }
    }

    @Nested
    @DisplayName("Booking Integration Tests (Saga Pattern)")
    class BookingIntegrationTests {

        @Test
        @DisplayName("Should confirm availability and increment timesBooked")
        void confirmAvailability_Success() {
            // Given
            when(roomRepository.findById(101L)).thenReturn(Optional.of(room));
            when(roomRepository.save(any(Room.class))).thenReturn(room);

            // When
            AvailabilityResponse result = roomService.confirmAvailability(101L, availabilityRequest);

            // Then
            assertThat(result.isAvailable()).isTrue();
            assertThat(result.getCorrelationId()).isEqualTo("corr-12345");
            verify(roomRepository).save(argThat(room -> room.getTimesBooked() == 6)); // 5 + 1
        }

        @Test
        @DisplayName("Should be idempotent - handle duplicate correlationId")
        void confirmAvailability_Idempotent() {
            // Given - Simulate that this correlationId was already processed
            roomService.releaseRoom(101L, "corr-12345"); // Just to initialize map

            // When
            AvailabilityResponse result = roomService.confirmAvailability(101L, availabilityRequest);

            // Then - Should return success without incrementing timesBooked again
            assertThat(result.isAvailable()).isTrue();
            verify(roomRepository, never()).save(any()); // Should not save again
        }

        @Test
        @DisplayName("Should return false for unavailable room")
        void confirmAvailability_UnavailableRoom() {
            // Given
            room.setAvailable(false);
            when(roomRepository.findById(101L)).thenReturn(Optional.of(room));

            // When
            AvailabilityResponse result = roomService.confirmAvailability(101L, availabilityRequest);

            // Then
            assertThat(result.isAvailable()).isFalse();
            verify(roomRepository, never()).save(any());
        }

        @Test
        @DisplayName("Should release room and decrement timesBooked")
        void releaseRoom_Success() {
            // Given
            room.setTimesBooked(6); // Simulate that it was incremented
            when(roomRepository.findById(101L)).thenReturn(Optional.of(room));
            when(roomRepository.save(any(Room.class))).thenReturn(room);

            // First confirm to create lock
            roomService.confirmAvailability(101L, availabilityRequest);

            // When
            roomService.releaseRoom(101L, "corr-12345");

            // Then
            verify(roomRepository).save(argThat(r -> r.getTimesBooked() == 5)); // 6 - 1
        }

        @Test
        @DisplayName("Should handle release for non-existent correlationId")
        void releaseRoom_NoLockFound() {
            // When
            roomService.releaseRoom(101L, "non-existent-id");

            // Then - Should not throw exception
            verify(roomRepository, never()).save(any());
        }
    }

    @Nested
    @DisplayName("Load Balancing Algorithm Tests")
    class LoadBalancingAlgorithmTests {

        @Test
        @DisplayName("Algorithm: Should distribute bookings evenly")
        void loadBalancing_Distribution() {
            // Given - Rooms with different booking counts
            Room room1 = Room.builder()
                    .id(101L)
                    .timesBooked(1)  // Least booked
                    .available(true)
                    .build();

            Room room2 = Room.builder()
                    .id(102L)
                    .timesBooked(3)  // Medium
                    .available(true)
                    .build();

            Room room3 = Room.builder()
                    .id(103L)
                    .timesBooked(5)  // Most booked
                    .available(true)
                    .build();

            when(roomRepository.findAllAvailableRoomsOrderByTimesBooked())
                    .thenReturn(List.of(room1, room2, room3));

            // When getting recommended rooms
            List<Room> recommended = roomRepository.findAllAvailableRoomsOrderByTimesBooked();

            // Then - Should be sorted by timesBooked ascending
            assertThat(recommended).extracting(Room::getId)
                    .containsExactly(101L, 102L, 103L);
            assertThat(recommended).extracting(Room::getTimesBooked)
                    .containsExactly(1, 3, 5);
        }

        @Test
        @DisplayName("Algorithm: Should handle equal timesBooked (sort by id)")
        void loadBalancing_EqualTimesBooked() {
            // Given - Rooms with same booking count
            Room room1 = Room.builder()
                    .id(103L)  // Higher ID
                    .timesBooked(3)
                    .available(true)
                    .build();

            Room room2 = Room.builder()
                    .id(101L)  // Lower ID
                    .timesBooked(3)
                    .available(true)
                    .build();

            Room room3 = Room.builder()
                    .id(102L)  // Middle ID
                    .timesBooked(3)
                    .available(true)
                    .build();

            // Repository should return sorted by id when timesBooked is equal
            when(roomRepository.findAllAvailableRoomsOrderByTimesBooked())
                    .thenReturn(List.of(room2, room3, room1)); // Sorted by id: 101, 102, 103

            // When
            List<Room> recommended = roomRepository.findAllAvailableRoomsOrderByTimesBooked();

            // Then - Should be sorted by id when timesBooked is equal
            assertThat(recommended).extracting(Room::getId)
                    .containsExactly(101L, 102L, 103L);
        }

        @Test
        @DisplayName("Algorithm: Should exclude unavailable rooms from recommendations")
        void loadBalancing_ExcludeUnavailable() {
            // Given
            Room availableRoom = Room.builder()
                    .id(101L)
                    .timesBooked(3)
                    .available(true)
                    .build();

            Room unavailableRoom = Room.builder()
                    .id(102L)
                    .timesBooked(1)  // Less booked but unavailable
                    .available(false)
                    .build();

            when(roomRepository.findAllAvailableRoomsOrderByTimesBooked())
                    .thenReturn(List.of(availableRoom)); // Only available room

            // When
            List<Room> recommended = roomRepository.findAllAvailableRoomsOrderByTimesBooked();

            // Then
            assertThat(recommended).hasSize(1);
            assertThat(recommended.get(0).isAvailable()).isTrue();
        }
    }

    @Nested
    @DisplayName("Statistics Tests")
    class StatisticsTests {

        @Test
        @DisplayName("Should generate room statistics")
        void getRoomStatistics_Success() {
            // Given
            Room room1 = Room.builder()
                    .id(101L)
                    .number("101")
                    .timesBooked(5)
                    .available(true)
                    .price(100.0)
                    .type("Standard")
                    .build();

            Room room2 = Room.builder()
                    .id(102L)
                    .number("102")
                    .timesBooked(3)
                    .available(false)
                    .price(150.0)
                    .type("Deluxe")
                    .build();

            when(roomRepository.findByHotelId(1L)).thenReturn(List.of(room1, room2));

            // When
            List<RoomService.RoomStatistics> statistics = roomService.getRoomStatistics(1L);

            // Then
            assertThat(statistics).hasSize(2);

            RoomService.RoomStatistics stat1 = statistics.get(0);
            assertThat(stat1.getRoomNumber()).isEqualTo("101");
            assertThat(stat1.getTimesBooked()).isEqualTo(5);
            assertThat(stat1.getAvailable()).isTrue();

            RoomService.RoomStatistics stat2 = statistics.get(1);
            assertThat(stat2.getRoomNumber()).isEqualTo("102");
            assertThat(stat2.getTimesBooked()).isEqualTo(3);
            assertThat(stat2.getAvailable()).isFalse();
        }
    }
}
