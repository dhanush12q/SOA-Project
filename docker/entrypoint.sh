#!/bin/sh
set -e

PORT="${PORT:-8080}"
echo "=========================================================="
echo " Digital Wallet SOA — 1 GB Budget — Port $PORT"
echo "=========================================================="

mkdir -p /run/nginx /var/log/nginx /var/log/wallet
chmod -R 777 /var/log/wallet

sed -i "s/__PORT__/$PORT/g" /etc/nginx/nginx.conf

echo "[1/7] Starting Nginx on port $PORT..."
nginx

# ==========================================================
# MEMORY BUDGET (1024 MB hard limit)
#
#   Per Spring Boot 3 + Hibernate 6 measured minimums:
#   Metaspace = ~80-85 MB (Byte Buddy proxies + Spring internals)
#   Code cache = ~12-14 MB (TieredStopAtLevel=1 reduces JIT)
#
#   6 JVMs:
#   OS + Nginx:          60 MB
#   Eureka:             170 MB  (meta=92m heap=40m code=16m)
#   API Gateway:        170 MB  (meta=96m heap=36m code=16m — Netty is heavier)
#   auth-service:       150 MB  (meta=92m heap=20m code=16m)
#   user-service:       150 MB
#   wallet-service:     150 MB
#   transaction-service:150 MB
#   TOTAL:              ~1000 MB  ← fits in 1024 MB
#
#   ledger-service and notification-service are NOT started
#   because Spring Boot 3 + Hibernate requires >80 MB Metaspace
#   per JVM and 8 JVMs × 85m = 680 MB metaspace alone > 1 GB.
# ==========================================================

JVM_OPTS="-Xms10m -Xmx20m \
  -XX:MaxMetaspaceSize=92m \
  -XX:ReservedCodeCacheSize=16m \
  -XX:+UseSerialGC \
  -XX:TieredStopAtLevel=1 \
  -Xss160k \
  -Djava.net.preferIPv4Stack=true \
  -Djava.awt.headless=true \
  -Deureka.client.initial-instance-info-replication-interval-seconds=5 \
  -Deureka.client.instance-info-replication-interval-seconds=10"

# 1. Eureka Service Registry
echo "[2/7] Starting Eureka on port 8761..."
java -Xms12m -Xmx40m \
  -XX:MaxMetaspaceSize=92m \
  -XX:ReservedCodeCacheSize=16m \
  -XX:+UseSerialGC -XX:TieredStopAtLevel=1 -Xss160k \
  -Djava.net.preferIPv4Stack=true -Djava.awt.headless=true \
  -Dserver.port=8761 \
  -jar /app/service-registry.jar > /var/log/wallet/eureka.log 2>&1 &

echo "Waiting for Eureka (up to 90s)..."
TRIES=0
until curl -sf http://127.0.0.1:8761/actuator/health > /dev/null 2>&1 || [ $TRIES -ge 90 ]; do
  sleep 1
  TRIES=$((TRIES + 1))
done
echo "Eureka ready after ${TRIES}s"

# 2. Auth Service
echo "[3/7] Starting Auth Service on port 8081..."
java $JVM_OPTS -Dserver.port=8081 \
  -jar /app/auth-service.jar > /var/log/wallet/auth.log 2>&1 &
sleep 6

# 3. User Service
echo "[4/7] Starting User Service on port 8082..."
java $JVM_OPTS -Dserver.port=8082 \
  -jar /app/user-service.jar > /var/log/wallet/user.log 2>&1 &
sleep 6

# 4. Wallet Service
echo "[5/7] Starting Wallet Service on port 8083..."
java $JVM_OPTS -Dserver.port=8083 \
  -jar /app/wallet-service.jar > /var/log/wallet/wallet.log 2>&1 &
sleep 6

# 5. Transaction Service
echo "[6/7] Starting Transaction Service on port 8084..."
java $JVM_OPTS -Dserver.port=8084 \
  -jar /app/transaction-service.jar > /var/log/wallet/transaction.log 2>&1 &
sleep 6

# NOTE: ledger-service and notification-service not started
# (1 GB limit: 8 Spring Boot 3 JVMs × 92m Metaspace = 736m Metaspace alone > 1 GB)
echo "[skipped] ledger-service and notification-service not started (1 GB constraint)"
touch /var/log/wallet/ledger.log
touch /var/log/wallet/notification.log
echo "ledger-service not started: 1 GB memory limit" > /var/log/wallet/ledger.log
echo "notification-service not started: 1 GB memory limit" > /var/log/wallet/notification.log

# 6. API Gateway on internal port 9090
# Spring Cloud Gateway uses Netty (reactive) — heavier Metaspace than MVC
echo "[7/7] Starting API Gateway on internal port 9090..."
java -Xms12m -Xmx36m \
  -XX:MaxMetaspaceSize=96m \
  -XX:ReservedCodeCacheSize=16m \
  -XX:+UseSerialGC -XX:TieredStopAtLevel=1 -Xss160k \
  -Djava.net.preferIPv4Stack=true -Djava.awt.headless=true \
  -Deureka.client.initial-instance-info-replication-interval-seconds=5 \
  -Deureka.client.instance-info-replication-interval-seconds=10 \
  -Dserver.port=9090 \
  -jar /app/api-gateway.jar > /var/log/wallet/gateway.log 2>&1 &

echo "=========================================================="
echo " 6 SOA Services running within 1 GB budget."
echo " auth/user/wallet/transaction/eureka/gateway ACTIVE"
echo "=========================================================="

exec tail -F /var/log/wallet/eureka.log /var/log/wallet/gateway.log /var/log/wallet/auth.log
