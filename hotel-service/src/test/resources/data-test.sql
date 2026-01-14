-- Предзаполнение тестовых данных для алгоритмов
INSERT INTO hotels (id, name, address, created_at)
VALUES (1, 'Grand Hotel', '123 Main Street, City', CURRENT_TIMESTAMP),
       (2, 'Seaside Resort', '456 Beach Road, Coast', CURRENT_TIMESTAMP);

INSERT INTO rooms (id, hotel_id, number, type, price, capacity, available, times_booked, description, created_at)
VALUES (101, 1, '101', 'Standard', 100.0, 2, true, 5, 'Comfortable standard room', CURRENT_TIMESTAMP),
       (102, 1, '102', 'Standard', 100.0, 2, true, 3, 'Comfortable standard room', CURRENT_TIMESTAMP),
       (103, 1, '103', 'Deluxe', 150.0, 2, true, 1, 'Luxurious deluxe room', CURRENT_TIMESTAMP),
       (104, 1, '104', 'Standard', 100.0, 2, false, 0, 'Under renovation', CURRENT_TIMESTAMP),
       (105, 2, '201', 'Suite', 200.0, 4, true, 2, 'Spacious suite', CURRENT_TIMESTAMP);
