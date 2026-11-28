#!/bin/sh
set -e

PORT="${PORT:-8080}"
echo "=========================================================="
echo " Starting Full Digital Wallet SOA System (All 8 Services) on Port $PORT"
echo "=========================================================="

mkdir -p /run/nginx /var/log/nginx /var/log/wallet
chmod -R 777 /var/log/wallet

# Configure Nginx port dynamically in the main nginx.conf
sed -i "s/__PORT__/$PORT/g" /etc/nginx/nginx.conf

# Start Nginx in background
echo "[1/9] Starting Nginx Reverse Proxy on port $PORT..."
nginx

JVM_OPTS="-Xms32m -Xmx80m -XX:+UseSerialGC -XX:TieredStopAtLevel=1 -Xss228k -Djava.net.preferIPv4Stack=true"

# 1. Start Eureka Service Registry first
echo "[2/9] Starting Service Registry (Eureka on 8761)..."
java -Xms32m -Xmx96m -XX:+UseSerialGC -XX:TieredStopAtLevel=1 -Xss228k -Djava.net.preferIPv4Stack=true \
  -Dserver.port=8761 \
  -jar /app/service-registry.jar > /var/log/wallet/eureka.log 2>&1 &
sleep 10

# 2. Start Auth Service
echo "[3/9] Starting Auth Service on port 8081..."
java $JVM_OPTS -Dserver.port=8081 -jar /app/auth-service.jar > /var/log/wallet/auth.log 2>&1 &
sleep 5

# 3. Start User Service
echo "[4/9] Starting User Service on port 8082..."
java $JVM_OPTS -Dserver.port=8082 -jar /app/user-service.jar > /var/log/wallet/user.log 2>&1 &
sleep 5

# 4. Start Wallet Service
echo "[5/9] Starting Wallet Service on port 8083..."
java $JVM_OPTS -Dserver.port=8083 -jar /app/wallet-service.jar > /var/log/wallet/wallet.log 2>&1 &
sleep 5

# 5. Start Transaction Service
echo "[6/9] Starting Transaction Service on port 8084..."
java $JVM_OPTS -Dserver.port=8084 -jar /app/transaction-service.jar > /var/log/wallet/transaction.log 2>&1 &
sleep 5

# 6. Start Ledger Service
echo "[7/9] Starting Ledger Service on port 8085..."
java $JVM_OPTS -Dserver.port=8085 -jar /app/ledger-service.jar > /var/log/wallet/ledger.log 2>&1 &
sleep 5

# 7. Start Notification Service
echo "[8/9] Starting Notification Service on port 8086..."
java $JVM_OPTS -Dserver.port=8086 -jar /app/notification-service.jar > /var/log/wallet/notification.log 2>&1 &
sleep 5

# 8. Start API Gateway on internal port 8080 in foreground
echo "[9/9] Starting API Gateway on port 8080..."
exec java -Xms48m -Xmx110m -XX:+UseSerialGC -XX:TieredStopAtLevel=1 -Xss228k -Djava.net.preferIPv4Stack=true \
  -Dserver.port=8080 \
  -jar /app/api-gateway.jar
