package com.hotelbooking.hotelservice.service;

import com.hotelbooking.hotelservice.dto.HotelRequest;
import com.hotelbooking.hotelservice.dto.HotelResponse;
import com.hotelbooking.hotelservice.dto.RoomResponse;
import com.hotelbooking.hotelservice.exception.ResourceNotFoundException;
import com.hotelbooking.hotelservice.mapper.HotelMapper;
import com.hotelbooking.hotelservice.model.Hotel;
import com.hotelbooking.hotelservice.repository.HotelRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("Hotel Service Unit Tests")
class HotelServiceUnitTest {

    @Mock
    private HotelRepository hotelRepository;

    @Mock
    private RoomService roomService;

    @Mock
    private HotelMapper hotelMapper;

    @InjectMocks
    private HotelService hotelService;

    private Hotel hotel;
    private HotelRequest hotelRequest;
    private HotelResponse hotelResponse;
    private RoomResponse roomResponse;

    @BeforeEach
    void setUp() {
        hotel = Hotel.builder()
                .id(1L)
                .name("Grand Hotel")
                .address("123 Main Street")
                .build();

        hotelRequest = HotelRequest.builder()
                .name("Grand Hotel")
                .address("123 Main Street")
                .build();

        hotelResponse = HotelResponse.builder()
                .id(1L)
                .name("Grand Hotel")
                .address("123 Main Street")
                .build();

        roomResponse = RoomResponse.builder()
                .id(101L)
                .hotelId(1L)
                .number("101")
                .price(100.0)
                .build();
    }

    @Test
    @DisplayName("Should create hotel successfully")
    void createHotel_Success() {
        // Given
        when(hotelMapper.toEntity(hotelRequest)).thenReturn(hotel);
        when(hotelRepository.save(hotel)).thenReturn(hotel);
        when(hotelMapper.toResponse(hotel)).thenReturn(hotelResponse);

        // When
        HotelResponse result = hotelService.createHotel(hotelRequest);

        // Then
        assertThat(result).isNotNull();
        assertThat(result.getName()).isEqualTo("Grand Hotel");
        verify(hotelRepository).save(hotel);
    }

    @Test
    @DisplayName("Should get all hotels")
    void getAllHotels_Success() {
        // Given
        when(hotelRepository.findAll()).thenReturn(List.of(hotel));
        when(hotelMapper.toResponse(hotel)).thenReturn(hotelResponse);

        // When
        List<HotelResponse> result = hotelService.getAllHotels();

        // Then
        assertThat(result).hasSize(1);
        assertThat(result.get(0).getName()).isEqualTo("Grand Hotel");
        verify(hotelRepository).findAll();
    }

    @Test
    @DisplayName("Should get hotel by ID with rooms")
    void getHotelById_Success() {
        // Given
        when(hotelRepository.findById(1L)).thenReturn(Optional.of(hotel));
        when(hotelMapper.toResponse(hotel)).thenReturn(hotelResponse);
        when(roomService.getRoomsByHotelId(1L)).thenReturn(List.of(roomResponse));

        // When
        HotelResponse result = hotelService.getHotelById(1L);

        // Then
        assertThat(result).isNotNull();
        assertThat(result.getRooms()).hasSize(1);
        assertThat(result.getRooms().get(0).getNumber()).isEqualTo("101");
        verify(hotelRepository).findById(1L);
    }

    @Test
    @DisplayName("Should throw exception when hotel not found")
    void getHotelById_NotFound() {
        // Given
        when(hotelRepository.findById(999L)).thenReturn(Optional.empty());

        // When & Then
        assertThatThrownBy(() -> hotelService.getHotelById(999L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("Hotel not found");
    }

    @Test
    @DisplayName("Should update hotel successfully")
    void updateHotel_Success() {
        // Given
        when(hotelRepository.findById(1L)).thenReturn(Optional.of(hotel));
        when(hotelRepository.save(hotel)).thenReturn(hotel);
        when(hotelMapper.toResponse(hotel)).thenReturn(hotelResponse);

        // When
        HotelResponse result = hotelService.updateHotel(1L, hotelRequest);

        // Then
        assertThat(result).isNotNull();
        verify(hotelRepository).save(hotel);
    }

    @Test
    @DisplayName("Should delete hotel and its rooms")
    void deleteHotel_Success() {
        // Given
        when(hotelRepository.findById(1L)).thenReturn(Optional.of(hotel));
        doNothing().when(roomService).deleteRoomsByHotelId(1L);

        // When
        hotelService.deleteHotel(1L);

        // Then
        verify(roomService).deleteRoomsByHotelId(1L);
        verify(hotelRepository).delete(hotel);
    }
}
