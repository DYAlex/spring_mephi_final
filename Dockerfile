# Этот Dockerfile для сборки всего проекта (не для запуска)
FROM maven:3.9.6-eclipse-temurin-17 AS build
WORKDIR /workspace

# Копируем все pom файлы
COPY pom.xml .
COPY api-gateway/pom.xml api-gateway/
COPY booking-service/pom.xml booking-service/
COPY hotel-service/pom.xml hotel-service/
COPY eureka-server/pom.xml eureka-server/

# Скачиваем зависимости
RUN mvn dependency:go-offline -B

# Копируем исходный код
COPY api-gateway/src api-gateway/src/
COPY booking-service/src booking-service/src/
COPY hotel-service/src hotel-service/src/
COPY eureka-server/src eureka-server/src/

# Собираем все модули
RUN mvn clean package -DskipTests

# Копируем JAR файлы в соответствующие образы
# (используется в multi-stage сборке)
