# Eureka Server

Сервер обнаружения сервисов (Service Discovery) для микросервисной системы бронирования отелей.

## Описание

Eureka Server отвечает за:
- Регистрацию и обнаружение микросервисов
- Поддержку реестра доступных инстансов сервисов
- Проверку работоспособности зарегистрированных сервисов (heartbeat)
- Предоставление информации о сервисах через REST API и Dashboard

## Архитектура

```text
┌─────────────────┐
│ Микросервисы │
│ (Booking, │
│ Hotel, │
│ API Gateway) │
└────────┬────────┘
│ Регистрация / Discovery
▼
┌─────────────────┐
│ Eureka Server │
│ (Service │
│ Registry) │
└─────────────────┘
```

## Требования

- Java 17+
- Maven 3.8+
- Docker (опционально)

## Конфигурация

### Порт сервиса
- По умолчанию: 8761
- Можно изменить в `application.yml`

### Основные настройки
```yaml
eureka:
  client:
    register-with-eureka: false  # Server не регистрируется сам в себе
    fetch-registry: false        # Server не получает реестр от других
  server:
    enable-self-preservation: true      # Защита от network issues
    eviction-interval-timer-in-ms: 60000 # Интервал очистки неактивных
```

## Запуск

### Локально (рекомендуется первым)
```bash
mvn spring-boot:run
```

Eureka Server должен запускаться первым, так как другие сервисы зависят от него.

### Через Docker
```bash
docker build -t eureka-server .
docker run -p 8761:8761 eureka-server
```

### С использованием профилей
```bash
# Локальная разработка
mvn spring-boot:run -Dspring-boot.run.profiles=default

# Docker окружение
mvn spring-boot:run -Dspring-boot.run.profiles=docker

# Кластерная конфигурация (опционально)
mvn spring-boot:run -Dspring-boot.run.profiles=node1
```

## Dashboard

### Web интерфейс

Доступен по адресу: http://localhost:8761

### Основные разделы:
1. DS Replicas - Реплики Eureka сервера (для кластера)

2. Instances currently registered with Eureka - Зарегистрированные инстансы

3. General Info - Общая информация о сервере

4. Instance Info - Детальная информация об инстансах

### Пример Dashboard:
```text
EUREKA SERVER DASHBOARD

System Status:
- Environment: test
- Data center: default
- Current time: 2024-01-06T14:30:25Z
- Uptime: 5m 30s

Registered Instances (3):
- API-GATEWAY (1 instance)
- BOOKING-SERVICE (1 instance)
- HOTEL-SERVICE (1 instance)
```

## REST API

Eureka предоставляет REST API для управления сервисами:

Основные endpoints:
- `GET /eureka/apps` - Получить все зарегистрированные приложения

- `GET /eureka/apps/{appName}` - Получить информацию о конкретном приложении

- `POST /eureka/apps/{appName}` - Зарегистрировать новый инстанс

- `DELETE /eureka/apps/{appName}/{instanceId}` - Удалить инстанс

- `PUT /eureka/apps/{appName}/{instanceId}` - Обновить статус инстанса

- `GET /eureka/instances/{instanceId}` - Получить информацию об инстансе

### Пример запроса:
```bash
# Получить все зарегистрированные сервисы
curl -H "Accept: application/json" http://localhost:8761/eureka/apps

# Получить информацию о booking-service
curl -H "Accept: application/json" http://localhost:8761/eureka/apps/BOOKING-SERVICE
```

## Интеграция с микросервисами
### Регистрация сервиса
Каждый микросервис должен:

1. Подключить зависимость `spring-cloud-starter-netflix-eureka-client`

2. Добавить аннотацию `@EnableDiscoveryClient`

3. Настроить `eureka.client.service-url.defaultZone`

### Пример конфигурации клиента:

```yaml
eureka:
  client:
    service-url:
      defaultZone: http://localhost:8761/eureka/
    fetch-registry: true
    register-with-eureka: true
  instance:
    hostname: localhost
    prefer-ip-address: true
    lease-renewal-interval-in-seconds: 30
    lease-expiration-duration-in-seconds: 90
```

## Мониторинг и здоровье

### Actuator Endpoints
- `GET /actuator/health` - Health check

- `GET /actuator/info` - Информация о приложении

- `GET /actuator/metrics` - Метрики

### Метрики Prometheus
Доступны по адресу: `/actuator/prometheus`

### Key Metrics:
- `eureka_registrations` - Количество регистраций

- `eureka_registrations_canceled` - Количество отмененных регистраций

- `eureka_registry_size` - Размер реестра

- `eureka_lease_expirations` - Истекающие lease

## Self-Preservation Mode
### Что это?
Режим self-preservation защищает Eureka от случайного удаления всех инстансов при временных сетевых проблемах.

### Как работает:
- Eureka отслеживает количество heartbeat от клиентов

- Если менее 85% клиентов отправляют heartbeat, включается режим self-preservation

- В этом режиме Eureka не удаляет "просроченные" инстансы

- Режим отключается когда возвращается более 85% heartbeat

### Конфигурация:
```yaml
eureka:
  server:
    enable-self-preservation: true
    renewal-percent-threshold: 0.85
```

## Кластеризация (High Availability)
### Зачем нужна?
- Отказоустойчивость

- Балансировка нагрузки

- Геораспределение

### Базовая конфигурация кластера из 2 нод:
```yaml
# Node 1 (application-node1.yml)
server:
  port: 8761
eureka:
  instance:
    hostname: eureka-node1
  client:
    service-url:
      defaultZone: http://eureka-node2:8762/eureka/
```

```yaml
# Node 2 (application-node2.yml)
server:
  port: 8762
eureka:
  instance:
    hostname: eureka-node2
  client:
    service-url:
      defaultZone: http://eureka-node1:8761/eureka/
```

## Логирование
### Уровни логирования:
- `DEBUG` - Детальная отладка регистрации/обнаружения

- `INFO` - Информация о регистрации/удалении инстансов

- `WARN` - Предупреждения (например, self-preservation mode)

- `ERROR` - Ошибки сервера

### Ключевые события:
```text
2024-01-06 14:30:25 INFO  c.n.e.registry.PeerAwareInstanceRegistryImpl - Registered instance BOOKING-SERVICE/localhost:booking-service:8081 with status UP
2024-01-06 14:31:25 INFO  c.n.e.registry.AbstractInstanceRegistry - Completed eviction with expirationThreshold 90s
2024-01-06 14:32:25 WARN  c.n.e.registry.AbstractInstanceRegistry - EMS: self-preservation is activated
```

## Troubleshooting
### Распространенные проблемы:
1. Сервисы не регистрируются

  - Проверьте, что Eureka Server запущен

  - Проверьте URL в конфигурации клиента
  
  - Проверьте network connectivity

2. Self-preservation mode активирован

   - Это нормально при небольшом количестве сервисов

  - Можно отключить: enable-self-preservation: false

  - Или уменьшить threshold: renewal-percent-threshold: 0.5

3. Инстансы удаляются без причины

  - Проверьте heartbeat интервалы

  - Увеличьте lease-expiration-duration-in-seconds

  - Уменьшите eviction-interval-timer-in-ms

4. High CPU/Memory usage

  - Увеличьте интервалы проверок

  - Уменьшите количество инстансов на одном сервере

  - Рассмотрите кластеризацию

## Безопасность
### Защита Dashboard (опционально):
```yaml
spring:
security:
user:
name: admin
password: ${EUREKA_PASSWORD:admin123}
```

### HTTPS (опционально):
```yaml
server:
  ssl:
    enabled: true
    key-store: classpath:keystore.p12
    key-store-password: changeit
    key-store-type: PKCS12
    key-alias: eureka
```

## Производительность
### Рекомендации:
- Для production: минимум 2 ноды в кластере

- Настройте подходящие интервалы heartbeat

- Мониторьте метрики через Actuator/Prometheus

- Используйте отдельные инстансы для development/staging/production

### Оптимальные настройки для production:
```yaml
eureka:
  server:
    response-cache-update-interval-ms: 30000
    eviction-interval-timer-in-ms: 60000
    renewal-threshold-update-interval-ms: 15000
  instance:
    lease-renewal-interval-in-seconds: 30
    lease-expiration-duration-in-seconds: 90
```

# Приложение A: Конфигурация для системы бронирования отелей
## Сервисы, которые будут регистрироваться:
1. **API-GATEWAY (порт 8080)** - Единая точка входа

2. **BOOKING-SERVICE (порт 8081)** - Управление бронированиями

3. **HOTEL-SERVICE (порт 8082)** - Управление отелями и номерами

## Порядок запуска:
1. Запустить Eureka Server (8761)

2. Запустить Hotel Service (8082)

3. Запустить Booking Service (8081)

4. Запустить API Gateway (8080)

## Проверка работоспособности:
1. Откройте http://localhost:8761

2. Убедитесь, что все 3 сервиса зарегистрированы

3. Статус каждого сервиса должен быть "UP"

Это Eureka Server, который будет работать как Service Discovery для всей системы. Eureka Server - самый простой модуль, но критически важный для микросервисной архитектуры.

**Важные моменты:**
1. Eureka Server должен запускаться первым
2. Все другие сервисы должны указывать на него в конфигурации
3. Dashboard доступен по адресу http://localhost:8761
4. Для production рекомендуется кластерная конфигурация
