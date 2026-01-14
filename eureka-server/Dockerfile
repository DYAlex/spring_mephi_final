FROM maven:3.9.6-eclipse-temurin-17 AS build

WORKDIR /workspace

# Копируем ВЕСЬ проект
COPY . .

WORKDIR /workspace

# Собираем только eureka-server
RUN mvn clean package -DskipTests -pl eureka-server -am

FROM eclipse-temurin:17-jre-alpine

WORKDIR /app

COPY --from=build /workspace/eureka-server/target/*.jar app.jar

EXPOSE 8761

ENV SPRING_PROFILES_ACTIVE=docker
ENV JAVA_OPTS="-Xmx256m -Xms128m -Djava.security.egd=file:/dev/./urandom"

# Ждем немного перед запуском health check
HEALTHCHECK --interval=30s --timeout=10s --retries=3 --start-period=60s \
  CMD wget --quiet --tries=1 --spider http://localhost:8761/actuator/health || exit 1

ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
