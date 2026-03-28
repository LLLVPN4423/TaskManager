# syntax=docker/dockerfile:1

## Build stage
FROM maven:3.9.6-eclipse-temurin-17 AS builder
WORKDIR /app

# Copy Maven wrapper + build files first (better layer caching)
COPY pom.xml mvnw mvnwDebug ./
COPY .mvn .mvn

# Copy source
COPY src ./src

# Ensure wrapper script is executable (Linux container)
RUN chmod +x mvnw

# Build jar (skip tests for faster container build)
RUN ./mvnw -DskipTests package

## Runtime stage
FROM eclipse-temurin:17-jre
WORKDIR /app

# Copy the built Spring Boot jar (version matches pom.xml)
COPY --from=builder /app/target/task-management-0.0.1-SNAPSHOT.jar app.jar

EXPOSE 8080
ENTRYPOINT ["java","-jar","app.jar"]

