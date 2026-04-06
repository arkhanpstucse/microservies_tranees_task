# ── Build stage ──────────────────────────────────────────────────────────────
FROM eclipse-temurin:21-jdk-alpine AS build
WORKDIR /workspace

# Copy Gradle wrapper + root build files
COPY gradlew .
COPY gradle gradle
COPY settings.gradle .
COPY build.gradle .

# Copy each module's build file
COPY lpco-module/build.gradle lpco-module/build.gradle
COPY lpco-module/settings.gradle lpco-module/settings.gradle
COPY payment-module/build.gradle payment-module/build.gradle
COPY payment-module/settings.gradle payment-module/settings.gradle
COPY oga-module/build.gradle oga-module/build.gradle
COPY oga-module/settings.gradle oga-module/settings.gradle

# Copy source for all modules (dependency jars needed for lpco compile)
COPY lpco-module/src lpco-module/src
COPY payment-module/src payment-module/src
COPY oga-module/src oga-module/src

# Make gradlew executable and build only the lpco fat jar
RUN chmod +x gradlew && ./gradlew :lpco-module:bootJar --no-daemon -q

# ── Run stage ─────────────────────────────────────────────────────────────────
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY --from=build /workspace/lpco-module/build/libs/*-1.0.0.jar app.jar
EXPOSE 8081
ENTRYPOINT ["java", "-jar", "app.jar", "--spring.config.name=lpco"]
