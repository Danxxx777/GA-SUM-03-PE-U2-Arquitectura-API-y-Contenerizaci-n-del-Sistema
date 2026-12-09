ARG BUILD_IMAGE=maven:3.10.2-eclipse-temurin-25-noble
ARG RUNTIME_IMAGE=eclipse-temurin:25.0.5_8-jre-alpine-3.24

FROM ${BUILD_IMAGE} AS build
WORKDIR /app
COPY pom.xml ./
RUN mvn -B dependency:go-offline
COPY src/ ./src/
RUN mvn -B package

FROM ${RUNTIME_IMAGE} AS runtime
RUN apk add --no-cache curl \
    && addgroup -S app \
    && adduser -S -G app app

WORKDIR /app
COPY --from=build /app/target/app.jar ./app.jar

USER app
HEALTHCHECK --interval=10s --timeout=3s --start-period=30s --retries=5 \
  CMD curl --fail --silent --max-time 2 "http://127.0.0.1:${PORT:-8004}/health" > /dev/null || exit 1
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
