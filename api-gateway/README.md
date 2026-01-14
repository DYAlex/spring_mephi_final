# API Gateway

Единая точка входа для микросервисной системы бронирования отелей. Обеспечивает маршрутизацию, аутентификацию, балансировку нагрузки и отказоустойчивость.

## Описание

API Gateway отвечает за:
- Маршрутизацию запросов к соответствующим микросервисам
- JWT аутентификацию и авторизацию на уровне шлюза
- Балансировку нагрузки через Service Discovery (Eureka)
- Circuit Breaker для отказоустойчивости
- CORS настройки
- Логирование и трассировку запросов
- Fallback responses при недоступности сервисов

## Требования

- Java 17+
- Maven 3.8+
- Docker (опционально)
- Eureka Server (зависимый сервис)
- Booking Service и Hotel Service (зависимые сервисы)

## Конфигурация

### Порт сервиса
- По умолчанию: 8080
- Можно изменить в `application.yml`

### Service Discovery
- Регистрируется в Eureka Server
- Имя сервиса: `api-gateway`
- Автоматически обнаруживает другие сервисы

## Маршрутизация

### Основные маршруты
| Маршрут | Сервис назначения | Аутентификация | Описание |
|---------|-------------------|----------------|----------|
| `/api/bookings/**` | Booking Service | Да (кроме регистрации/авторизации) | Все операции с бронированиями и пользователями |
| `/api/bookings/user/register` | Booking Service | Нет | Регистрация пользователя |
| `/api/bookings/user/auth` | Booking Service | Нет | Аутентификация пользователя |
| `/api/hotels/**` | Hotel Service | Да | Операции с отелями |
| `/api/rooms/**` | Hotel Service | Да | Операции с номерами |
| `/actuator/**` | API Gateway | Нет | Мониторинг и метрики |
| `/fallback/**` | API Gateway | Нет | Fallback responses |

### Правила аутентификации
- Публичные эндпоинты: регистрация, авторизация, мониторинг
- Все остальные эндпоинты требуют JWT токена
- Токен проверяется на уровне Gateway, затем передается в backend сервисы

## Circuit Breaker

Gateway использует Resilience4j для реализации Circuit Breaker:

### Настройки для всех сервисов:
- Timeout: 5 секунд
- Sliding Window: 10 запросов
- Failure Threshold: 50%
- Wait Duration: 30 секунд
- Slow Call Threshold: 2 секунды

### Fallback responses
При недоступности сервисов возвращаются:
- `503 Service Unavailable` для Booking Service
- `503 Service Unavailable` для Hotel Service
- JSON ответ с описанием ошибки

## JWT Аутентификация

### Токен
- Формат: Bearer token
- Срок действия: 1 час
- Алгоритм: HMAC SHA-256
- Секретный ключ настраивается в конфигурации

### Проверка токена
1. Извлекается из заголовка `Authorization: Bearer <token>`
2. Проверяется валидность подписи
3. Извлекаются claims (username, role)
4. Добавляются в заголовки для backend сервисов:
    - `X-User-Name`: имя пользователя
    - `X-User-Role`: роль пользователя
    - `X-User-ID`: ID пользователя (если есть)

## Логирование и трассировка

### Структурированные логи
- Каждый запрос получает уникальный `Trace-ID`
- Логируются входящие и исходящие запросы
- Измеряется время выполнения
- Логируются ошибки и circuit breaker события

### Формат логов
```text
2024-01-06 14:30:25 [reactor-http-nio-2] INFO c.h.a.filter.RequestLoggingFilter - [Trace-ID: 123e4567-e89b-12d3-a456-426614174000] Incoming request: [POST] /api/bookings/booking from /0:0:0:0:0:0:0:1:64231
```


## CORS Настройки

Разрешены:
- Все источники (`*`)
- Методы: GET, POST, PUT, PATCH, DELETE, OPTIONS
- Заголовки: Authorization, Content-Type, X-Requested-With, и др.
- Максимальный возраст: 3600 секунд

## Мониторинг

### Actuator Endpoints
- `/actuator/health` - Health check
- `/actuator/info` - Информация о приложении
- `/actuator/metrics` - Метрики
- `/actuator/gateway` - Информация о маршрутах Gateway

### Метрики Prometheus
- Доступны по адресу: `/actuator/prometheus`
- Можно интегрировать с Grafana для визуализации

## Запуск

### Локально
```bash
# Запустить Eureka Server, Booking Service и Hotel Service сначала
# Затем запустить API Gateway
mvn spring-boot:run
```

### Через Docker
```bash
docker build -t api-gateway .
docker run -p 8080:8080 api-gateway
```

### В составе системы
```bash
# Из корня проекта
docker-compose up api-gateway
```

## Конфигурация окружения
### Основные настройки

```yaml
server:
  port: 8080

spring:
  cloud:
    gateway:
      # Конфигурация маршрутов

eureka:
  client:
    service-url:
      defaultZone: http://eureka-server:8761/eureka/

jwt:
  secret: your-secret-key
  expiration: 3600000
```

## Профили
- `default` - локальная разработка

- `docker` - запуск в Docker контейнере

## Тестирование
### Примеры запросов

```bash
# Регистрация пользователя
curl -X POST http://localhost:8080/api/bookings/user/register \
  -H "Content-Type: application/json" \
  -d '{"username": "testuser", "password": "password123", "role": "USER"}'

# Аутентификация
curl -X POST http://localhost:8080/api/bookings/user/auth \
  -H "Content-Type: application/json" \
  -d '{"username": "testuser", "password": "password123"}'

# Создание бронирования (с токеном)
curl -X POST http://localhost:8080/api/bookings/booking \
  -H "Authorization: Bearer <your_token>" \
  -H "Content-Type: application/json" \
  -d '{"roomId": 1, "startDate": "2024-01-15", "endDate": "2024-01-20"}'

# Получение списка отелей
curl -X GET http://localhost:8080/api/hotels \
  -H "Authorization: Bearer <your_token>"
```

## Интеграция с другими сервисами
### Service Discovery
- Автоматически обнаруживает сервисы через Eureka

- Использует имена сервисов: booking-service, hotel-service

### Load Balancing
- Распределение нагрузки между инстансами сервисов

- Использует Ribbon через Spring Cloud LoadBalancer

### Retry Mechanism
- Автоматические повторные попытки при временных сбоях

- Настраиваемые задержки между попытками

## Безопасность
### Защита от атак
- Rate limiting (можно добавить через Redis)

- CORS protection

- JWT validation

- Request/Response logging

## Best Practices
- Секретный ключ JWT должен храниться в secure storage

- Регулярная ротация секретных ключей

- Мониторинг неавторизованных запросов

- Аудит логов доступа

## Производительность
### Оптимизации
- Reactive programming (Project Reactor)

- Non-blocking I/O

- Connection pooling

- Response caching (можно добавить через Redis)

### Мониторинг производительности
- Метрики latency, throughput, error rate

- Circuit breaker состояния

- Memory и CPU usage

## Gateway включает:
1. Маршрутизацию через Spring Cloud Gateway
2. JWT аутентификацию на уровне шлюза
3. Circuit Breaker для отказоустойчивости
4. CORS настройки
5. Логирование с trace-id для трассировки
6. Fallback responses при недоступности сервисов
7. Интеграцию с Eureka для Service Discovery
8. Мониторинг через Actuator
