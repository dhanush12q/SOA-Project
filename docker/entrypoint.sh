#!/bin/sh
set -e

PORT="${PORT:-8080}"
echo "=========================================================="
echo " Starting Full Digital Wallet SOA System (All 8 Services)"
echo " Listening on External Port $PORT (1 GB RAM Budget Mode)"
echo "=========================================================="

mkdir -p /run/nginx /var/log/nginx /var/log/wallet
chmod -R 777 /var/log/wallet

# Configure external port dynamically in Nginx
sed -i "s/__PORT__/$PORT/g" /etc/nginx/nginx.conf

# 1. Start Nginx reverse proxy
echo "[1/9] Starting Nginx on external port $PORT..."
nginx

# Clean and reliable JVM memory flags
# 48m max heap prevents Hibernate ByteBuddy OOM
# 256k stack prevents Netty/Spring StackOverflowError
# 80m metaspace gives ample class loading space
# MinHeapFreeRatio & MaxHeapFreeRatio aggressively trim idle heap
JVM_OPTS="-Xms16m -Xmx48m \
  -XX:MaxMetaspaceSize=80m \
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
echo "[2/9] Starting Eureka Service Registry on port 8761..."
java -Xms16m -Xmx48m \
  -XX:MaxMetaspaceSize=92m \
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

# 3. Start Auth Service on port 8081
echo "[3/9] Starting Auth Service on port 8081..."
java $JVM_OPTS -Dserver.port=8081 -jar /app/auth-service.jar > /var/log/wallet/auth.log 2>&1 &
sleep 8

# 4. Start User Service on port 8082
echo "[4/9] Starting User Service on port 8082..."
java $JVM_OPTS -Dserver.port=8082 -jar /app/user-service.jar > /var/log/wallet/user.log 2>&1 &
sleep 8

# 5. Start Wallet Service on port 8083
echo "[5/9] Starting Wallet Service on port 8083..."
java $JVM_OPTS -Dserver.port=8083 -jar /app/wallet-service.jar > /var/log/wallet/wallet.log 2>&1 &
sleep 8

# 6. Start Transaction Service on port 8084
echo "[6/9] Starting Transaction Service on port 8084..."
java $JVM_OPTS -Dserver.port=8084 -jar /app/transaction-service.jar > /var/log/wallet/transaction.log 2>&1 &
sleep 8

# 7. Start Ledger Service on port 8085
echo "[7/9] Starting Ledger Service on port 8085..."
java $JVM_OPTS -Dserver.port=8085 -jar /app/ledger-service.jar > /var/log/wallet/ledger.log 2>&1 &
sleep 8

# 8. Start Notification Service on port 8086
echo "[8/9] Starting Notification Service on port 8086..."
java $JVM_OPTS -Dserver.port=8086 -jar /app/notification-service.jar > /var/log/wallet/notification.log 2>&1 &
sleep 8

# 9. Start API Gateway on internal port 9090
echo "[9/9] Starting API Gateway on internal port 9090..."
java -Xms20m -Xmx56m \
  -XX:MaxMetaspaceSize=90m \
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
echo " All 8 SOA Services Dispatched! Monitoring System..."
echo "=========================================================="

# Keep container alive and stream main logs
exec tail -F /var/log/wallet/eureka.log /var/log/wallet/gateway.log /var/log/wallet/auth.log
