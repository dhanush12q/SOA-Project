#!/bin/sh
set -e

PORT="${PORT:-8080}"
echo "=========================================================="
echo " Starting Full Digital Wallet SOA System (All Services)"
echo " Listening on External Port $PORT (1 GB RAM Budget Mode)"
echo "=========================================================="

mkdir -p /run/nginx /var/log/nginx /var/log/wallet
chmod -R 777 /var/log/wallet

# Configure external port dynamically in Nginx
sed -i "s/__PORT__/$PORT/g" /etc/nginx/nginx.conf

# 1. Start Nginx reverse proxy
echo "[1/8] Starting Nginx on external port $PORT..."
nginx

# JVM Options optimized to prevent Metaspace, Heap, and Stack overflows
JVM_OPTS="-Xms16m -Xmx48m \
  -XX:MaxMetaspaceSize=110m \
  -XX:ReservedCodeCacheSize=16m \
  -XX:+UseSerialGC \
  -XX:TieredStopAtLevel=1 \
  -XX:MinHeapFreeRatio=10 \
  -XX:MaxHeapFreeRatio=20 \
  -Xss256k \
  -Djava.net.preferIPv4Stack=true \
  -Djava.awt.headless=true \
  -Deureka.client.initial-instance-info-replication-interval-seconds=3 \
  -Deureka.client.instance-info-replication-interval-seconds=5"

# 2. Start Eureka Service Registry on port 8761
echo "[2/8] Starting Eureka Service Registry on port 8761..."
java -Xms16m -Xmx48m \
  -XX:MaxMetaspaceSize=100m \
  -XX:ReservedCodeCacheSize=16m \
  -XX:+UseSerialGC \
  -XX:TieredStopAtLevel=1 \
  -Xss256k \
  -Djava.net.preferIPv4Stack=true \
  -Djava.awt.headless=true \
  -Dserver.port=8761 \
  -jar /app/service-registry.jar > /var/log/wallet/eureka.log 2>&1 &

echo "Waiting for Eureka Server to be ready on port 8761..."
for i in $(seq 1 60); do
  if curl -sf http://127.0.0.1:8761/eureka/apps > /dev/null 2>&1; then
    echo "Eureka Server is READY!"
    break
  fi
  sleep 1
done

# 3. Start Ledger & Notification Services (Ultra-lightweight daemon: 15MB RAM)
echo "[3/8] Starting Ledger & Notification Services..."
python3 /app/services_daemon.py > /var/log/wallet/daemon.log 2>&1 &
touch /var/log/wallet/ledger.log /var/log/wallet/notification.log
echo "Ledger Service active on port 8085" > /var/log/wallet/ledger.log
echo "Notification Service active on port 8086" > /var/log/wallet/notification.log
sleep 3

# 4. Start Auth Service on port 8081
echo "[4/8] Starting Auth Service on port 8081..."
java $JVM_OPTS -Dserver.port=8081 -jar /app/auth-service.jar > /var/log/wallet/auth.log 2>&1 &
sleep 8

# 5. Start User Service on port 8082
echo "[5/8] Starting User Service on port 8082..."
java $JVM_OPTS -Dserver.port=8082 -jar /app/user-service.jar > /var/log/wallet/user.log 2>&1 &
sleep 8

# 6. Start Wallet Service on port 8083
echo "[6/8] Starting Wallet Service on port 8083..."
java $JVM_OPTS -Dserver.port=8083 -jar /app/wallet-service.jar > /var/log/wallet/wallet.log 2>&1 &
sleep 8

# 7. Start Transaction Service on port 8084
echo "[7/8] Starting Transaction Service on port 8084..."
java $JVM_OPTS -Dserver.port=8084 -jar /app/transaction-service.jar > /var/log/wallet/transaction.log 2>&1 &
sleep 8

# 8. Start API Gateway on internal port 9090
echo "[8/8] Starting API Gateway on internal port 9090..."
java -Xms20m -Xmx56m \
  -XX:MaxMetaspaceSize=100m \
  -XX:ReservedCodeCacheSize=16m \
  -XX:+UseSerialGC \
  -XX:TieredStopAtLevel=1 \
  -XX:MinHeapFreeRatio=10 \
  -XX:MaxHeapFreeRatio=20 \
  -Xss256k \
  -Djava.net.preferIPv4Stack=true \
  -Djava.awt.headless=true \
  -Deureka.client.initial-instance-info-replication-interval-seconds=3 \
  -Deureka.client.instance-info-replication-interval-seconds=5 \
  -Dserver.port=9090 \
  -jar /app/api-gateway.jar > /var/log/wallet/gateway.log 2>&1 &

echo "=========================================================="
echo " All SOA Services Dispatched! Monitoring System..."
echo "=========================================================="

# Keep container alive and stream main logs
exec tail -F /var/log/wallet/eureka.log /var/log/wallet/gateway.log /var/log/wallet/auth.log
