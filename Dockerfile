# ---- Build Stage ----
FROM maven:3.9.6-eclipse-temurin-21 AS builder

WORKDIR /app

# Copy parent pom first for layer caching
COPY pom.xml .

# Copy all submodule poms
COPY api-gateway/pom.xml api-gateway/
COPY auth-service/pom.xml auth-service/
COPY user-service/pom.xml user-service/
COPY service-registry/pom.xml service-registry/
COPY wallet-service/pom.xml wallet-service/
COPY transaction-service/pom.xml transaction-service/
COPY ledger-service/pom.xml ledger-service/
COPY notification-service/pom.xml notification-service/

# Download dependencies (cached layer)
RUN mvn dependency:go-offline -pl api-gateway -am -DskipTests --no-transfer-progress

# Copy source code
COPY . .

# Build only api-gateway and its dependencies
RUN mvn clean package -pl api-gateway -am -DskipTests --no-transfer-progress

# ---- Runtime Stage ----
FROM eclipse-temurin:21-jre-alpine

WORKDIR /app

# Copy the fat jar from builder
COPY --from=builder /app/api-gateway/target/api-gateway-*.jar app.jar

EXPOSE 8080

ENTRYPOINT ["java", "-Dserver.port=${PORT:-8080}", "-jar", "app.jar"]
