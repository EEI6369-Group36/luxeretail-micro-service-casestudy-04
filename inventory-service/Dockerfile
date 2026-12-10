# syntax=docker/dockerfile:1
# ---------- Stage 1: build the jar with Maven ----------
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
COPY src ./src
# Tests run in the CI pipeline (Stage 7), so they are skipped here.
# The cache mount keeps downloaded dependencies between builds.
RUN --mount=type=cache,target=/root/.m2 mvn -B -q package -DskipTests

# ---------- Stage 2: small runtime image (JRE only, no Maven, no source code) ----------
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

# Security: run as a non-root user
RUN addgroup -S app && adduser -S app -G app
COPY --from=build /app/target/*.jar app.jar
USER app

EXPOSE 8082
# Use up to 75% of the container's memory limit for the heap
ENV JAVA_OPTS="-XX:MaxRAMPercentage=75"
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar app.jar"]
