#!/bin/sh
set -e

PORT="${PORT:-8080}"
echo "=========================================================="
echo " Starting Full Digital Wallet SOA System on external Port $PORT"
echo "=========================================================="

mkdir -p /run/nginx /var/log/nginx /var/log/wallet
chmod -R 777 /var/log/wallet

# Configure Nginx external port dynamically
sed -i "s/__PORT__/$PORT/g" /etc/nginx/nginx.conf

# Start Nginx in background (binds to external $PORT)
echo "[1/9] Starting Nginx Reverse Proxy on port $PORT..."
nginx

# ==========================================================
# NOTE: API Gateway binds to internal port 9090 (NOT $PORT)
# Nginx proxies $PORT -> 9090 for /api/, /actuator/, etc.
# Eureka binds to 8761. Microservices: 8081-8086.
# ==========================================================

# Lean JVM flags for microservices
JVM_OPTS="-Xms24m -Xmx56m -XX:MaxMetaspaceSize=96m -XX:ReservedCodeCacheSize=20m -XX:+UseSerialGC -XX:TieredStopAtLevel=1 -Xss256k -Djava.net.preferIPv4Stack=true -Deureka.client.initial-instance-info-replication-interval-seconds=5 -Deureka.client.instance-info-replication-interval-seconds=10"

# 1. Start Eureka Service Registry first (needs more heap for the registry data structures)
echo "[2/9] Starting Service Registry (Eureka on 8761)..."
java -Xms32m -Xmx96m -XX:MaxMetaspaceSize=128m -XX:ReservedCodeCacheSize=24m \
  -XX:+UseSerialGC -XX:TieredStopAtLevel=1 -Xss256k -Djava.net.preferIPv4Stack=true \
  -Dserver.port=8761 \
  -jar /app/service-registry.jar > /var/log/wallet/eureka.log 2>&1 &

echo "Waiting for Eureka to become healthy (up to 60s)..."
TRIES=0
until curl -sf http://127.0.0.1:8761/actuator/health > /dev/null 2>&1 || [ $TRIES -ge 60 ]; do
  sleep 1
  TRIES=$((TRIES + 1))
done
echo "Eureka ready after ${TRIES}s"

# 2. Start Auth Service
echo "[3/9] Starting Auth Service on port 8081..."
java $JVM_OPTS -Dserver.port=8081 -jar /app/auth-service.jar > /var/log/wallet/auth.log 2>&1 &
sleep 4

# 3. Start User Service
echo "[4/9] Starting User Service on port 8082..."
java $JVM_OPTS -Dserver.port=8082 -jar /app/user-service.jar > /var/log/wallet/user.log 2>&1 &
sleep 4

# 4. Start Wallet Service
echo "[5/9] Starting Wallet Service on port 8083..."
java $JVM_OPTS -Dserver.port=8083 -jar /app/wallet-service.jar > /var/log/wallet/wallet.log 2>&1 &
sleep 4

# 5. Start Transaction Service
echo "[6/9] Starting Transaction Service on port 8084..."
java $JVM_OPTS -Dserver.port=8084 -jar /app/transaction-service.jar > /var/log/wallet/transaction.log 2>&1 &
sleep 4

# 6. Start Ledger Service
echo "[7/9] Starting Ledger Service on port 8085..."
java $JVM_OPTS -Dserver.port=8085 -jar /app/ledger-service.jar > /var/log/wallet/ledger.log 2>&1 &
sleep 4

# 7. Start Notification Service
echo "[8/9] Starting Notification Service on port 8086..."
java $JVM_OPTS -Dserver.port=8086 -jar /app/notification-service.jar > /var/log/wallet/notification.log 2>&1 &
sleep 4

# 8. Start API Gateway on INTERNAL port 9090 (Nginx proxies to it)
echo "[9/9] Starting API Gateway on INTERNAL port 9090..."
java -Xms28m -Xmx80m -XX:MaxMetaspaceSize=96m -XX:ReservedCodeCacheSize=24m \
  -XX:+UseSerialGC -XX:TieredStopAtLevel=1 -Xss256k -Djava.net.preferIPv4Stack=true \
  -Deureka.client.initial-instance-info-replication-interval-seconds=5 \
  -Deureka.client.instance-info-replication-interval-seconds=10 \
  -Dserver.port=9090 \
  -jar /app/api-gateway.jar > /var/log/wallet/gateway.log 2>&1 &

echo "=========================================================="
echo " All 8 SOA Services Dispatched! System is LIVE."
echo "=========================================================="

# Keep container alive by streaming logs (PID 1)
exec tail -F /var/log/wallet/eureka.log /var/log/wallet/gateway.log /var/log/wallet/auth.log
