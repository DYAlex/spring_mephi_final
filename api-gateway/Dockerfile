FROM maven:3.9.6-eclipse-temurin-17 AS build

WORKDIR /workspace

# Копируем ВЕСЬ проект
COPY . .

WORKDIR /workspace

# Собираем только api-gateway модуль
RUN mvn clean package -DskipTests -pl api-gateway -am

FROM eclipse-temurin:17-jre-alpine

WORKDIR /app

COPY --from=build /workspace/api-gateway/target/*.jar app.jar

EXPOSE 8080

ENV SPRING_PROFILES_ACTIVE=docker
ENV JAVA_OPTS="-Xmx256m -Xms128m"

ENTRYPOINT ["sh", "-c", "java $JAVA_OPTS -jar app.jar"]
