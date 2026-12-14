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
# Application Insights Java agent (checksum-pinned). Inactive unless Azure sets
# JAVA_TOOL_OPTIONS=-javaagent:/app/ai-agent.jar, so local runs are unaffected.
ADD --checksum=sha256:93a70c8f5d364c7e777f6c4d1b235dba91aef8448bd3fa94359f1d7f3e2eb0ec --chmod=644 https://github.com/microsoft/ApplicationInsights-Java/releases/download/3.7.10/applicationinsights-agent-3.7.10.jar /app/ai-agent.jar
USER app

EXPOSE 8080
# Use up to 75% of the container's memory limit for the heap
ENV JAVA_OPTS="-XX:MaxRAMPercentage=75"
ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar app.jar"]
