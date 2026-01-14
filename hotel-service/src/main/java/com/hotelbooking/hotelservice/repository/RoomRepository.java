package com.hotelbooking.hotelservice.repository;

import com.hotelbooking.hotelservice.model.Room;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface RoomRepository extends JpaRepository<Room, Long> {

    List<Room> findByHotelId(Long hotelId);

    List<Room> findByAvailableTrue();

    @Query("SELECT r FROM Room r WHERE r.available = true AND r.hotel.id = :hotelId ORDER BY r.timesBooked ASC, r.id ASC")
    List<Room> findAvailableRoomsByHotelIdOrderByTimesBooked(@Param("hotelId") Long hotelId);

    @Query("SELECT r FROM Room r WHERE r.available = true ORDER BY r.timesBooked ASC, r.id ASC")
    List<Room> findAllAvailableRoomsOrderByTimesBooked();
}
