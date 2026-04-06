FROM eclipse-temurin:21-jdk-alpine AS build
WORKDIR /workspace

COPY gradlew .
COPY gradle gradle
COPY settings.gradle .
COPY build.gradle .

COPY lpco-module/build.gradle lpco-module/build.gradle
COPY lpco-module/settings.gradle lpco-module/settings.gradle
COPY payment-module/build.gradle payment-module/build.gradle
COPY payment-module/settings.gradle payment-module/settings.gradle
COPY oga-module/build.gradle oga-module/build.gradle
COPY oga-module/settings.gradle oga-module/settings.gradle

COPY lpco-module/src lpco-module/src
COPY payment-module/src payment-module/src
COPY oga-module/src oga-module/src

RUN chmod +x gradlew && ./gradlew :payment-module:bootJar --no-daemon -q

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
COPY --from=build /workspace/payment-module/build/libs/*-1.0.0.jar app.jar
EXPOSE 8082
ENTRYPOINT ["java", "-jar", "app.jar", "--spring.config.name=payment"]
