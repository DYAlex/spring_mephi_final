-- Предзаполнение отелей
INSERT INTO hotels (name, address, created_at) VALUES
                                                   ('Grand Hotel', '123 Main Street, New York, NY', CURRENT_TIMESTAMP),
                                                   ('Seaside Resort', '456 Beach Boulevard, Miami, FL', CURRENT_TIMESTAMP),
                                                   ('Mountain Lodge', '789 Pine Road, Denver, CO', CURRENT_TIMESTAMP),
                                                   ('City Center Hotel', '101 Downtown Avenue, Chicago, IL', CURRENT_TIMESTAMP),
                                                   ('Business Hotel', '202 Corporate Drive, San Francisco, CA', CURRENT_TIMESTAMP);

-- Предзаполнение номеров для Grand Hotel (ID: 1)
INSERT INTO rooms (hotel_id, number, type, price, capacity, available, times_booked, description, created_at) VALUES
                                                                                                                  (1, '101', 'Standard', 100.00, 2, true, 5, 'Standard room with city view', CURRENT_TIMESTAMP),
                                                                                                                  (1, '102', 'Standard', 100.00, 2, true, 3, 'Standard room with garden view', CURRENT_TIMESTAMP),
                                                                                                                  (1, '201', 'Deluxe', 150.00, 3, true, 2, 'Deluxe room with balcony', CURRENT_TIMESTAMP),
                                                                                                                  (1, '202', 'Deluxe', 150.00, 3, true, 7, 'Deluxe room with jacuzzi', CURRENT_TIMESTAMP),
                                                                                                                  (1, '301', 'Suite', 250.00, 4, true, 1, 'Luxury suite with living room', CURRENT_TIMESTAMP);

-- Предзаполнение номеров для Seaside Resort (ID: 2)
INSERT INTO rooms (hotel_id, number, type, price, capacity, available, times_booked, description, created_at) VALUES
                                                                                                                  (2, '101', 'Ocean View', 200.00, 2, true, 4, 'Room with ocean view', CURRENT_TIMESTAMP),
                                                                                                                  (2, '102', 'Ocean View', 200.00, 2, true, 6, 'Room with ocean view and balcony', CURRENT_TIMESTAMP),
                                                                                                                  (2, '103', 'Beachfront', 300.00, 4, true, 2, 'Direct access to beach', CURRENT_TIMESTAMP),
                                                                                                                  (2, '201', 'Penthouse', 500.00, 6, true, 0, 'Luxury penthouse with private pool', CURRENT_TIMESTAMP);

-- Предзаполнение номеров для Mountain Lodge (ID: 3)
INSERT INTO rooms (hotel_id, number, type, price, capacity, available, times_booked, description, created_at) VALUES
                                                                                                                  (3, '101', 'Cabin', 120.00, 2, true, 3, 'Cozy cabin room', CURRENT_TIMESTAMP),
                                                                                                                  (3, '102', 'Cabin', 120.00, 2, false, 8, 'Cozy cabin room (under renovation)', CURRENT_TIMESTAMP),
                                                                                                                  (3, '201', 'Family Suite', 180.00, 5, true, 1, 'Spacious family suite', CURRENT_TIMESTAMP);

-- Предзаполнение номеров для City Center Hotel (ID: 4)
INSERT INTO rooms (hotel_id, number, type, price, capacity, available, times_booked, description, created_at) VALUES
                                                                                                                  (4, '101', 'Business', 180.00, 2, true, 9, 'Business room with workspace', CURRENT_TIMESTAMP),
                                                                                                                  (4, '102', 'Business', 180.00, 2, true, 4, 'Business room with meeting area', CURRENT_TIMESTAMP),
                                                                                                                  (4, '201', 'Executive', 280.00, 2, true, 2, 'Executive room with city view', CURRENT_TIMESTAMP);

-- Предзаполнение номеров для Business Hotel (ID: 5)
INSERT INTO rooms (hotel_id, number, type, price, capacity, available, times_booked, description, created_at) VALUES
                                                                                                                  (5, '101', 'Standard', 120.00, 1, true, 5, 'Single room for business travelers', CURRENT_TIMESTAMP),
                                                                                                                  (5, '102', 'Standard', 120.00, 1, true, 3, 'Single room with desk', CURRENT_TIMESTAMP),
                                                                                                                  (5, '201', 'Conference', 400.00, 20, true, 1, 'Conference room for meetings', CURRENT_TIMESTAMP);
