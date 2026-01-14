-- Предзаполнение пользователей
-- Пароль для всех пользователей: password123
INSERT INTO users (username, password, role, created_at) VALUES
                                                             ('admin', '$2a$10$8.UnVuG9HHgffUDAlk8qfOuVGkqRzgVymGe07xd00DMxs.AQubh4a', 'ADMIN', CURRENT_TIMESTAMP),
                                                             ('user1', '$2a$10$8.UnVuG9HHgffUDAlk8qfOuVGkqRzgVymGe07xd00DMxs.AQubh4a', 'USER', CURRENT_TIMESTAMP),
                                                             ('user2', '$2a$10$8.UnVuG9HHgffUDAlk8qfOuVGkqRzgVymGe07xd00DMxs.AQubh4a', 'USER', CURRENT_TIMESTAMP),
                                                             ('user3', '$2a$10$8.UnVuG9HHgffUDAlk8qfOuVGkqRzgVymGe07xd00DMxs.AQubh4a', 'USER', CURRENT_TIMESTAMP);

-- Предзаполнение бронирований
INSERT INTO bookings (user_id, room_id, hotel_id, start_date, end_date, status, correlation_id, total_price, created_at) VALUES
                                                                                                                             (2, 1, 1, DATEADD('DAY', 7, CURRENT_DATE), DATEADD('DAY', 10, CURRENT_DATE), 'CONFIRMED', 'corr-001', 300.00, CURRENT_TIMESTAMP),
                                                                                                                             (2, 2, 1, DATEADD('DAY', 15, CURRENT_DATE), DATEADD('DAY', 20, CURRENT_DATE), 'PENDING', 'corr-002', 500.00, CURRENT_TIMESTAMP),
                                                                                                                             (3, 3, 2, DATEADD('DAY', 5, CURRENT_DATE), DATEADD('DAY', 8, CURRENT_DATE), 'CONFIRMED', 'corr-003', 900.00, CURRENT_TIMESTAMP),
                                                                                                                             (3, 4, 2, DATEADD('DAY', 25, CURRENT_DATE), DATEADD('DAY', 30, CURRENT_DATE), 'CANCELLED', 'corr-004', 1500.00, CURRENT_TIMESTAMP),
                                                                                                                             (4, 5, 3, DATEADD('DAY', 10, CURRENT_DATE), DATEADD('DAY', 12, CURRENT_DATE), 'CONFIRMED', 'corr-005', 240.00, CURRENT_TIMESTAMP);
