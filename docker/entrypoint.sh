#!/bin/sh
set -e

PORT="${PORT:-8080}"
echo "=========================================================="
echo " Starting Digital Wallet SOA System on Port $PORT"
echo "=========================================================="

mkdir -p /run/nginx /var/log/nginx /var/log/wallet

# Configure Nginx port dynamically in the main nginx.conf
sed -i "s/__PORT__/$PORT/g" /etc/nginx/nginx.conf

# Start Nginx in background
echo "[1/4] Starting Nginx Reverse Proxy on port $PORT..."
nginx

JVM_OPTS="-Xms32m -Xmx110m -XX:+UseSerialGC -XX:TieredStopAtLevel=1 -Xss228k -Djava.net.preferIPv4Stack=true"

# Start Eureka Service Registry first and wait for it to be ready
echo "[2/4] Starting Eureka Service Registry on port 8761..."
java $JVM_OPTS -Dserver.port=8761 -jar /app/service-registry.jar > /var/log/wallet/eureka.log 2>&1 &
sleep 10

# Start Auth Service for login/JWT
echo "[3/4] Starting Auth Service on port 8081..."
java $JVM_OPTS -Dserver.port=8081 -jar /app/auth-service.jar > /var/log/wallet/auth.log 2>&1 &

# Start User Service
java $JVM_OPTS -Dserver.port=8082 -jar /app/user-service.jar > /var/log/wallet/user.log 2>&1 &

sleep 6

# Start API Gateway on internal port 8080
echo "[4/4] Starting API Gateway on port 8080..."
exec java -Xms48m -Xmx130m -XX:+UseSerialGC -XX:TieredStopAtLevel=1 -Xss228k -Djava.net.preferIPv4Stack=true \
  -Dserver.port=8080 \
  -jar /app/api-gateway.jar
