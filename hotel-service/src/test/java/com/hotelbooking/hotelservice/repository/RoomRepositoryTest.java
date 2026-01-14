package com.hotelbooking.hotelservice.repository;

import com.hotelbooking.hotelservice.model.Hotel;
import com.hotelbooking.hotelservice.model.Room;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.test.context.ActiveProfiles;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

@DataJpaTest
@ActiveProfiles("test")
@DisplayName("Room Repository Tests - Algorithm Implementation")
class RoomRepositoryTest {

    @Autowired
    private RoomRepository roomRepository;

    @Autowired
    private HotelRepository hotelRepository;

    private Hotel hotel;

    @BeforeEach
    void setUp() {
        hotel = Hotel.builder()
                .name("Test Hotel")
                .address("Test Address")
                .build();
        hotel = hotelRepository.save(hotel);
    }

    @Test
    @DisplayName("Should find available rooms ordered by timesBooked ascending")
    void findAllAvailableRoomsOrderByTimesBooked() {
        // Given - Create rooms with different booking counts
        Room room1 = Room.builder()
                .hotel(hotel)
                .number("101")
                .type("Standard")
                .price(100.0)
                .capacity(2)
                .available(true)
                .timesBooked(5)  // Most booked
                .build();

        Room room2 = Room.builder()
                .hotel(hotel)
                .number("102")
                .type("Standard")
                .price(100.0)
                .capacity(2)
                .available(true)
                .timesBooked(1)  // Least booked
                .build();

        Room room3 = Room.builder()
                .hotel(hotel)
                .number("103")
                .type("Deluxe")
                .price(150.0)
                .capacity(2)
                .available(true)
                .timesBooked(3)  // Medium
                .build();

        Room unavailableRoom = Room.builder()
                .hotel(hotel)
                .number("104")
                .type("Standard")
                .price(100.0)
                .capacity(2)
                .available(false)  // Unavailable
                .timesBooked(0)
                .build();

        roomRepository.saveAll(List.of(room1, room2, room3, unavailableRoom));

        // When
        List<Room> availableRooms = roomRepository.findAllAvailableRoomsOrderByTimesBooked();

        // Then - Should return only available rooms, sorted by timesBooked ascending
        assertThat(availableRooms).hasSize(3);
        assertThat(availableRooms).extracting(Room::getNumber)
                .containsExactly("102", "103", "101"); // Sorted by timesBooked: 1, 3, 5
        assertThat(availableRooms).extracting(Room::getTimesBooked)
                .containsExactly(1, 3, 5);
    }

    @Test
    @DisplayName("Should handle equal timesBooked (secondary sort by id)")
    void findAllAvailableRoomsOrderByTimesBooked_EqualTimesBooked() {
        // Given - Rooms with same timesBooked
        Room room1 = Room.builder()
                .hotel(hotel)
                .number("103")
                .type("Standard")
                .price(100.0)
                .capacity(2)
                .available(true)
                .timesBooked(3)
                .build();

        Room room2 = Room.builder()
                .hotel(hotel)
                .number("101")
                .type("Standard")
                .price(100.0)
                .capacity(2)
                .available(true)
                .timesBooked(3)
                .build();

        Room room3 = Room.builder()
                .hotel(hotel)
                .number("102")
                .type("Standard")
                .price(100.0)
                .capacity(2)
                .available(true)
                .timesBooked(3)
                .build();

        roomRepository.saveAll(List.of(room1, room2, room3));

        // When
        List<Room> availableRooms = roomRepository.findAllAvailableRoomsOrderByTimesBooked();

        // Then - When timesBooked is equal, order should be by id (insertion order in this case)
        // Since we save in order: room1(id=1), room2(id=2), room3(id=3)
        assertThat(availableRooms).extracting(Room::getNumber)
                .containsExactly("103", "101", "102");
    }

    @Test
    @DisplayName("Should exclude unavailable rooms from available rooms query")
    void findByAvailableTrue() {
        // Given
        Room availableRoom = Room.builder()
                .hotel(hotel)
                .number("101")
                .type("Standard")
                .price(100.0)
                .capacity(2)
                .available(true)
                .timesBooked(3)
                .build();

        Room unavailableRoom = Room.builder()
                .hotel(hotel)
                .number("102")
                .type("Standard")
                .price(100.0)
                .capacity(2)
                .available(false)
                .timesBooked(0)
                .build();

        roomRepository.saveAll(List.of(availableRoom, unavailableRoom));

        // When
        List<Room> availableRooms = roomRepository.findByAvailableTrue();

        // Then
        assertThat(availableRooms).hasSize(1);
        assertThat(availableRooms.get(0).getNumber()).isEqualTo("101");
        assertThat(availableRooms.get(0).isAvailable()).isTrue();
    }

    @Test
    @DisplayName("Should find rooms by hotel ID")
    void findByHotelId() {
        // Given
        Hotel hotel2 = Hotel.builder()
                .name("Another Hotel")
                .address("Another Address")
                .build();
        hotelRepository.save(hotel2);

        Room room1 = Room.builder()
                .hotel(hotel)
                .number("101")
                .build();

        Room room2 = Room.builder()
                .hotel(hotel)
                .number("102")
                .build();

        Room room3 = Room.builder()
                .hotel(hotel2)  // Different hotel
                .number("201")
                .build();

        roomRepository.saveAll(List.of(room1, room2, room3));

        // When
        List<Room> hotel1Rooms = roomRepository.findByHotelId(hotel.getId());
        List<Room> hotel2Rooms = roomRepository.findByHotelId(hotel2.getId());

        // Then
        assertThat(hotel1Rooms).hasSize(2);
        assertThat(hotel1Rooms).extracting(Room::getNumber)
                .containsExactly("101", "102");

        assertThat(hotel2Rooms).hasSize(1);
        assertThat(hotel2Rooms.get(0).getNumber()).isEqualTo("201");
    }
}
