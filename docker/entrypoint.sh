#!/bin/sh
set -e

PORT="${PORT:-8080}"
echo "=========================================================="
echo " Digital Wallet SOA — 1 GB Budget Mode — Port $PORT"
echo "=========================================================="

mkdir -p /run/nginx /var/log/nginx /var/log/wallet
chmod -R 777 /var/log/wallet

sed -i "s/__PORT__/$PORT/g" /etc/nginx/nginx.conf

echo "[1/9] Starting Nginx on port $PORT..."
nginx

# ==========================================================
# 1 GB HARD BUDGET (1024 MB total)
#   OS + Nginx:          ~60 MB
#   Eureka:             ~160 MB  (-Xmx40m meta=92m)
#   API Gateway:        ~140 MB  (-Xmx40m meta=72m)
#   6x microservices:   ~110 MB each × 6 = 660 MB
#   TOTAL:              ~1020 MB  ← fits in 1024 MB
#
# Key: -XX:TieredStopAtLevel=1 skips C2 JIT, cutting
#      Metaspace growth drastically after startup.
# ==========================================================

# Ultra-lean flags for client microservices
# Spring Boot 3 + JPA + H2 + Eureka client
# Target RSS: ~105-115 MB each
JVM_OPTS="-Xms8m -Xmx28m \
  -XX:MaxMetaspaceSize=64m \
  -XX:ReservedCodeCacheSize=16m \
  -XX:+UseSerialGC \
  -XX:TieredStopAtLevel=1 \
  -Xss160k \
  -Djava.net.preferIPv4Stack=true \
  -Deureka.client.initial-instance-info-replication-interval-seconds=5 \
  -Deureka.client.instance-info-replication-interval-seconds=10 \
  -Djava.awt.headless=true"

# 1. Start Eureka — needs more Metaspace for Jersey + Spring Cloud Eureka Server
# Target RSS: ~155-165 MB
echo "[2/9] Starting Eureka Service Registry on port 8761..."
java -Xms12m -Xmx40m \
  -XX:MaxMetaspaceSize=92m \
  -XX:ReservedCodeCacheSize=8m \
  -XX:+UseSerialGC -XX:TieredStopAtLevel=1 -Xss160k \
  -Djava.net.preferIPv4Stack=true \
  -Djava.awt.headless=true \
  -Dserver.port=8761 \
  -jar /app/service-registry.jar > /var/log/wallet/eureka.log 2>&1 &

echo "Waiting for Eureka to become healthy (up to 90s)..."
TRIES=0
until curl -sf http://127.0.0.1:8761/actuator/health > /dev/null 2>&1 || [ $TRIES -ge 90 ]; do
  sleep 1
  TRIES=$((TRIES + 1))
done
echo "Eureka ready after ${TRIES}s"

# 2. Auth Service
echo "[3/9] Starting Auth Service on port 8081..."
java $JVM_OPTS -Dserver.port=8081 -jar /app/auth-service.jar > /var/log/wallet/auth.log 2>&1 &
sleep 4

# 3. User Service
echo "[4/9] Starting User Service on port 8082..."
java $JVM_OPTS -Dserver.port=8082 -jar /app/user-service.jar > /var/log/wallet/user.log 2>&1 &
sleep 4

# 4. Wallet Service
echo "[5/9] Starting Wallet Service on port 8083..."
java $JVM_OPTS -Dserver.port=8083 -jar /app/wallet-service.jar > /var/log/wallet/wallet.log 2>&1 &
sleep 4

# 5. Transaction Service
echo "[6/9] Starting Transaction Service on port 8084..."
java $JVM_OPTS -Dserver.port=8084 -jar /app/transaction-service.jar > /var/log/wallet/transaction.log 2>&1 &
sleep 4

# 6. Ledger Service
echo "[7/9] Starting Ledger Service on port 8085..."
java $JVM_OPTS -Dserver.port=8085 -jar /app/ledger-service.jar > /var/log/wallet/ledger.log 2>&1 &
sleep 4

# 7. Notification Service
echo "[8/9] Starting Notification Service on port 8086..."
java $JVM_OPTS -Dserver.port=8086 -jar /app/notification-service.jar > /var/log/wallet/notification.log 2>&1 &
sleep 4

# 8. API Gateway on internal port 9090 (Nginx proxies external $PORT → 9090)
# Spring Cloud Gateway (reactive/Netty) — slightly more Metaspace than plain MVC
# Target RSS: ~130-145 MB
echo "[9/9] Starting API Gateway on INTERNAL port 9090..."
java -Xms12m -Xmx40m \
  -XX:MaxMetaspaceSize=72m \
  -XX:ReservedCodeCacheSize=8m \
  -XX:+UseSerialGC -XX:TieredStopAtLevel=1 -Xss160k \
  -Djava.net.preferIPv4Stack=true \
  -Djava.awt.headless=true \
  -Deureka.client.initial-instance-info-replication-interval-seconds=5 \
  -Deureka.client.instance-info-replication-interval-seconds=10 \
  -Dserver.port=9090 \
  -jar /app/api-gateway.jar > /var/log/wallet/gateway.log 2>&1 &

echo "=========================================================="
echo " All 8 SOA Services launched within 1 GB budget."
echo "=========================================================="

# PID 1: stream logs to keep container alive
exec tail -F /var/log/wallet/eureka.log /var/log/wallet/gateway.log /var/log/wallet/auth.log
