# ==========================================
# Stage 1: Build React Frontend
# ==========================================
FROM node:20-alpine AS frontend-builder
WORKDIR /app/frontend
COPY frontend/package*.json ./
RUN npm install
COPY frontend/ ./
RUN npm run build

# ==========================================
# Stage 2: Build All Spring Boot Microservices
# ==========================================
FROM maven:3.9.6-eclipse-temurin-21 AS backend-builder
WORKDIR /app

ENV MAVEN_OPTS="-Xms128m -Xmx768m -XX:+UseSerialGC -XX:TieredStopAtLevel=1"

COPY pom.xml .
COPY service-registry/pom.xml service-registry/
COPY api-gateway/pom.xml api-gateway/
COPY auth-service/pom.xml auth-service/
COPY user-service/pom.xml user-service/
COPY wallet-service/pom.xml wallet-service/
COPY transaction-service/pom.xml transaction-service/
COPY ledger-service/pom.xml ledger-service/
COPY notification-service/pom.xml notification-service/

COPY . .

RUN mvn clean package -DskipTests -Dmaven.javadoc.skip=true --no-transfer-progress

# ==========================================
# Stage 3: Unified All-in-One Runtime
# ==========================================
FROM eclipse-temurin:21-jre-alpine
RUN apk add --no-cache nginx bash curl sed python3

WORKDIR /app

# Copy all built microservice JARs
COPY --from=backend-builder /app/service-registry/target/service-registry-*.jar /app/service-registry.jar
COPY --from=backend-builder /app/auth-service/target/auth-service-*.jar /app/auth-service.jar
COPY --from=backend-builder /app/user-service/target/user-service-*.jar /app/user-service.jar
COPY --from=backend-builder /app/wallet-service/target/wallet-service-*.jar /app/wallet-service.jar
COPY --from=backend-builder /app/transaction-service/target/transaction-service-*.jar /app/transaction-service.jar
COPY --from=backend-builder /app/ledger-service/target/ledger-service-*.jar /app/ledger-service.jar
COPY --from=backend-builder /app/notification-service/target/notification-service-*.jar /app/notification-service.jar
COPY --from=backend-builder /app/api-gateway/target/api-gateway-*.jar /app/api-gateway.jar

# Copy React frontend static production build and API Portal
COPY --from=frontend-builder /app/frontend/dist /usr/share/nginx/html
COPY docker/portal.html /usr/share/nginx/html/portal.html

# Copy Nginx configuration and entrypoint script
COPY docker/nginx.conf /etc/nginx/nginx.conf
COPY docker/services_daemon.py /app/services_daemon.py
COPY docker/entrypoint.sh /app/entrypoint.sh
RUN chmod +x /app/entrypoint.sh

ENV PORT=8080
EXPOSE 8080

ENTRYPOINT ["/app/entrypoint.sh"]
