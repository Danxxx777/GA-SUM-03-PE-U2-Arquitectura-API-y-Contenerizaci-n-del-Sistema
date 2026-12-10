# Etapa 1: compila con Maven y JDK 25.
FROM maven:3-eclipse-temurin-25 AS build
WORKDIR /app
COPY pom.xml .
COPY src ./src
RUN mvn -q -B package -DskipTests

# Etapa 2: solo el JRE, con un usuario sin privilegios.
FROM eclipse-temurin:25-jre-alpine
ENV PORT=8000
RUN addgroup -S app && adduser -S app -G app
WORKDIR /app
COPY --from=build /app/target/app.jar app.jar
USER app
HEALTHCHECK --interval=10s --timeout=3s --retries=5 --start-period=30s \
  CMD wget -q -O /dev/null http://localhost:${PORT}/health || exit 1
ENTRYPOINT ["java", "-jar", "app.jar"]
