# Backend Dockerfile for BAY Parfume
# Builds the Spring Boot jar with Maven Wrapper, then runs it on Java 21.
FROM eclipse-temurin:21-jdk-alpine AS build

WORKDIR /app

COPY .mvn .mvn
COPY mvnw mvnw
COPY pom.xml pom.xml

RUN chmod +x mvnw
RUN ./mvnw -q -DskipTests dependency:go-offline

COPY src src
RUN ./mvnw -q -DskipTests package

FROM eclipse-temurin:21-jre-alpine

WORKDIR /app

RUN addgroup -g 10001 app && adduser -D -u 10001 -G app app
COPY --from=build --chown=10001:10001 /app/target/*.jar app.jar
USER 10001:10001

EXPOSE 8081

ENTRYPOINT ["java", "-jar", "/app/app.jar"]
