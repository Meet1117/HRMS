# syntax=docker/dockerfile:1

# ---------- Build stage ----------
FROM maven:3.9.11-eclipse-temurin-21-alpine AS build
WORKDIR /workspace
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src ./src
# Tests run in CI (they need Docker for Testcontainers); the image build only packages.
RUN mvn -B -q package -DskipTests && cp target/hrms-*.jar app.jar

# ---------- Runtime stage ----------
FROM eclipse-temurin:21-jre-alpine
RUN addgroup -S hrms && adduser -S hrms -G hrms
WORKDIR /app
COPY --from=build --chown=hrms:hrms /workspace/app.jar app.jar
USER hrms

# JVM in UTC; the business time zone (IST) is applied in code (AppConstants.IST).
ENV TZ=UTC \
    JAVA_OPTS="-XX:MaxRAMPercentage=75 -Duser.timezone=UTC"

EXPOSE 8080
HEALTHCHECK --interval=30s --timeout=5s --start-period=60s --retries=3 \
  CMD wget -qO- http://localhost:8080/actuator/health | grep -q '"UP"' || exit 1

ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]
