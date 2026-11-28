#!/bin/sh
set -e

PORT="${PORT:-8080}"
echo "=========================================================="
echo " Starting All-in-One Digital Wallet SOA System on Port $PORT"
echo "=========================================================="

mkdir -p /run/nginx /var/log/nginx /var/log/wallet

# Configure Nginx port dynamically in the main nginx.conf
sed -i "s/__PORT__/$PORT/g" /etc/nginx/nginx.conf

# Start Nginx in background
echo "[1/9] Starting Nginx Reverse Proxy & Frontend on port $PORT..."
nginx

JVM_OPTS="-Xms48m -Xmx160m -XX:+UseSerialGC -XX:TieredStopAtLevel=1 -Xss256k -Djava.net.preferIPv4Stack=true"

echo "[2/9] Starting Service Registry (Eureka on 8761)..."
java $JVM_OPTS -Dserver.port=8761 -jar /app/service-registry.jar > /var/log/wallet/eureka.log 2>&1 &

echo "[3/9] Starting Auth Service (8081)..."
java $JVM_OPTS -Dserver.port=8081 -jar /app/auth-service.jar > /var/log/wallet/auth.log 2>&1 &

echo "[4/9] Starting User Service (8082)..."
java $JVM_OPTS -Dserver.port=8082 -jar /app/user-service.jar > /var/log/wallet/user.log 2>&1 &

echo "[5/9] Starting Wallet Service (8083)..."
java $JVM_OPTS -Dserver.port=8083 -jar /app/wallet-service.jar > /var/log/wallet/wallet.log 2>&1 &

echo "[6/9] Starting Transaction Service (8084)..."
java $JVM_OPTS -Dserver.port=8084 -jar /app/transaction-service.jar > /var/log/wallet/transaction.log 2>&1 &

echo "[7/9] Starting Ledger Service (8085)..."
java $JVM_OPTS -Dserver.port=8085 -jar /app/ledger-service.jar > /var/log/wallet/ledger.log 2>&1 &

echo "[8/9] Starting Notification Service (8086)..."
java $JVM_OPTS -Dserver.port=8086 -jar /app/notification-service.jar > /var/log/wallet/notification.log 2>&1 &

sleep 6

echo "[9/9] Starting API Gateway on internal port 8080..."
exec java -Xms64m -Xmx180m -XX:+UseSerialGC -XX:TieredStopAtLevel=1 -Xss256k -Djava.net.preferIPv4Stack=true \
  -Dserver.port=8080 \
  -jar /app/api-gateway.jar
