# Build stage: compile and package the jar
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
COPY src ./src
# Cache mount keeps the Maven repository between builds
RUN --mount=type=cache,target=/root/.m2 mvn -B package -DskipTests \
    -Daether.connector.connectTimeout=10000 \
    -Daether.connector.requestTimeout=30000 \
    -Daether.transport.http.retryHandler.count=5

# Run stage: small JRE image, non-root user
FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
RUN addgroup -S app && adduser -S app -G app
COPY --from=build /app/target/order-inventory-api-*.jar app.jar
USER app
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
