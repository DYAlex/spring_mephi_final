# Booking Service

Микросервис для управления бронированиями и аутентификацией пользователей в системе бронирования отелей.

## Описание

Booking Service отвечает за:
- Аутентификацию и регистрацию пользователей (JWT)
- Управление бронированиями (CRUD операции)
- Интеграцию с Hotel Service для проверки доступности
- Реализацию Saga Pattern для распределенных транзакций
- Алгоритм автоподбора номеров с равномерным распределением

## Требования

- Java 17+
- Maven 3.8+
- Docker (опционально)
- Hotel Service (зависимый сервис)

## Конфигурация

### Порт сервиса
- По умолчанию: 8081
- Можно изменить в `application.yml`

### База данных
- Используется H2 in-memory база данных
- Консоль H2 доступна по адресу: `http://localhost:8081/booking-service/h2-console`
- JDBC URL: `jdbc:h2:mem:bookingdb`
- Username: `sa`
- Password: (пустой)

### Service Discovery
- Регистрируется в Eureka Server
- Имя сервиса: `booking-service`

## API Endpoints

### Аутентификация и пользователи
| Метод | Эндпоинт | Роль | Описание |
|-------|----------|------|----------|
| POST | `/api/bookings/user/register` | PUBLIC | Регистрация нового пользователя |
| POST | `/api/bookings/user/auth` | PUBLIC | Аутентификация, получение JWT |
| GET | `/api/bookings/user` | ADMIN | Получить всех пользователей |
| GET | `/api/bookings/user/{id}` | ADMIN | Получить пользователя по ID |
| POST | `/api/bookings/user` | ADMIN | Создать пользователя |
| PATCH | `/api/bookings/user/{id}` | ADMIN | Обновить пользователя |
| DELETE | `/api/bookings/user/{id}` | ADMIN | Удалить пользователя |

### Бронирования
| Метод | Эндпоинт | Роль | Описание |
|-------|----------|------|----------|
| POST | `/api/bookings/booking` | USER | Создать бронирование |
| GET | `/api/bookings/bookings` | USER | Получить свои бронирования |
| GET | `/api/bookings/booking/{id}` | USER | Получить бронирование по ID |
| DELETE | `/api/bookings/booking/{id}` | USER | Отменить бронирование |
| GET | `/api/bookings/admin/bookings` | ADMIN | Получить все бронирования |

## Алгоритм создания бронирования (Saga Pattern)

### Шаг 1: Создание в статусе PENDING
1. Пользователь отправляет запрос на создание бронирования
2. Если `autoSelect = true`, система выбирает наименее загруженный номер
3. Booking Service создает запись в статусе `PENDING`
4. Генерируется `correlationId` для идемпотентности

### Шаг 2: Подтверждение доступности
1. Booking Service вызывает Hotel Service для подтверждения доступности
2. Hotel Service проверяет доступность и увеличивает `times_booked`
3. При успехе - возвращает подтверждение
4. При ошибке - выбрасывает исключение

### Шаг 3: Подтверждение или отмена
1. **При успехе**: статус меняется на `CONFIRMED`
2. **При ошибке**:
    - Статус меняется на `CANCELLED`
    - Вызывается компенсирующее действие в Hotel Service
    - Счетчик `times_booked` уменьшается

### Идемпотентность
- Все запросы используют `correlationId`
- Повторный запрос с тем же `correlationId` не создает дубликатов

## Circuit Breaker и Retry

Сервис использует Resilience4j для устойчивости:
- **Circuit Breaker**: Открывается при 50% ошибок за 10 запросов
- **Retry**: 3 попытки с задержкой 500ms
- **Timeout**: 5 секунд на вызов Hotel Service

## Предзаполненные данные

При запуске создаются:
- 4 пользователя (1 ADMIN, 3 USER)
- 5 тестовых бронирований в разных статусах
- Пароль для всех пользователей: `password123`

## JWT Аутентификация

- Токен действителен 1 час
- Содержит username и role
- Передается в заголовке `Authorization: Bearer <token>`

## Мониторинг

- Health check: `http://localhost:8081/booking-service/actuator/health`
- Circuit Breakers: `http://localhost:8081/booking-service/actuator/circuitbreakers`
- Swagger UI: `http://localhost:8081/booking-service/swagger-ui.html`
- H2 Console: `http://localhost:8081/booking-service/h2-console`

## Запуск

### Локально
```bash
# Запустить Hotel Service сначала
# Затем запустить Booking Service
mvn spring-boot:run
```

### Через Docker
```bash
docker build -t booking-service .
docker run -p 8081:8081 booking-service
```

### В составе системы
```bash
# Из корня проекта
docker-compose up booking-service
```

## Тестирование
### Пример запроса на создание бронирования
```bash
# Аутентификация
curl -X POST http://localhost:8081/booking-service/api/bookings/user/auth \
-H "Content-Type: application/json" \
-d '{"username": "user1", "password": "password123"}'

# Создание бронирования с автоподбором
curl -X POST http://localhost:8081/booking-service/api/bookings/booking \
-H "Authorization: Bearer <your_token>" \
-H "Content-Type: application/json" \
-d '{
  "startDate": "2024-01-15",
  "endDate": "2024-01-20",
  "autoSelect": true
}'

# Создание бронирования с выбором комнаты
curl -X POST http://localhost:8081/booking-service/api/bookings/booking \
-H "Authorization: Bearer <your_token>" \
-H "Content-Type: application/json" \
-d '{
  "roomId": 1,
  "startDate": "2024-01-15",
  "endDate": "2024-01-20",
  "autoSelect": false
}'
```

## Интеграция с Hotel Service
Booking Service вызывает Hotel Service через Feign Client:

- `GET /api/rooms/recommend` - для автоподбора

- `GET /api/rooms/{id}` - для получения информации о номере

- `POST /api/rooms/{id}/confirm-availability` - для подтверждения доступности

- `POST /api/rooms/{id}/release` - для компенсации

## Логирование
Уровни логирования:

- `DEBUG` - детальная отладка Saga, Circuit Breaker

- `INFO` - информация о бизнес-операциях

- `WARN` - предупреждения, компенсации

- `ERROR` - ошибки, сбои в интеграции

## Безопасность
- BCrypt хеширование паролей

- JWT валидация на каждом запросе

- Разделение ролей (USER, ADMIN)

- Защита от CSRF

- Валидация входных данных

## Сервис включает:
1. JWT аутентификацию и регистрацию
2. Saga Pattern с компенсацией
3. Circuit Breaker и Retry для устойчивости
4. Интеграцию с Hotel Service через Feign
5. Алгоритм автоподбора номеров
6. Ролевую модель безопасности
7. Предзаполненные данные для тестирования