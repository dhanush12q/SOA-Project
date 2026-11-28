# ---- Build Stage ----
FROM maven:3.9.6-eclipse-temurin-21 AS builder

WORKDIR /app

# Copy everything at once (avoids COPY failures for missing individual files)
COPY . .

# Build only api-gateway and its transitive dependencies, skip tests
RUN mvn clean package -pl api-gateway -am -DskipTests --no-transfer-progress -q

# ---- Runtime Stage ----
FROM eclipse-temurin:21-jre-alpine

WORKDIR /app

COPY --from=builder /app/api-gateway/target/api-gateway-*.jar app.jar

EXPOSE 8080

ENTRYPOINT ["sh", "-c", "java -Dserver.port=${PORT:-8080} -Dspring.profiles.active=${SPRING_PROFILES_ACTIVE:-cloud} -jar app.jar"]
