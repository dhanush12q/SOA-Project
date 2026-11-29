#!/bin/sh

PORT="${PORT:-8080}"
echo "=========================================================="
echo " Starting Full Digital Wallet SOA System (All Services)"
echo " Listening on External Port $PORT (1 GB RAM Budget Mode)"
echo "=========================================================="

mkdir -p /run/nginx /var/log/nginx /var/log/wallet
chmod -R 777 /var/log/wallet

# Create log files upfront
touch /var/log/wallet/eureka.log \
      /var/log/wallet/auth.log \
      /var/log/wallet/user.log \
      /var/log/wallet/wallet.log \
      /var/log/wallet/transaction.log \
      /var/log/wallet/ledger.log \
      /var/log/wallet/notification.log \
      /var/log/wallet/gateway.log

# Configure external port dynamically in Nginx
sed -i "s/__PORT__/$PORT/g" /etc/nginx/nginx.conf

# 1. Start Nginx reverse proxy
echo "[1/8] Starting Nginx on external port $PORT..."
nginx

# Clean and ultra-tight JVM memory flags for 1 GB Railway limit
JVM_OPTS="-Xms14m -Xmx38m \
  -XX:MaxMetaspaceSize=90m \
  -XX:ReservedCodeCacheSize=14m \
  -XX:+UseSerialGC \
  -XX:TieredStopAtLevel=1 \
  -XX:MinHeapFreeRatio=5 \
  -XX:MaxHeapFreeRatio=10 \
  -Xss228k \
  -Djava.net.preferIPv4Stack=true \
  -Djava.awt.headless=true \
  -Deureka.client.initial-instance-info-replication-interval-seconds=3 \
  -Deureka.client.instance-info-replication-interval-seconds=5"

# 2. Start Eureka Service Registry on port 8761
echo "[2/8] Starting Eureka Service Registry on port 8761..."
java -Xms16m -Xmx44m \
  -XX:MaxMetaspaceSize=92m \
  -XX:ReservedCodeCacheSize=14m \
  -XX:+UseSerialGC \
  -XX:TieredStopAtLevel=1 \
  -Xss228k \
  -Djava.net.preferIPv4Stack=true \
  -Djava.awt.headless=true \
  -Dserver.port=8761 \
  -jar /app/service-registry.jar > /var/log/wallet/eureka.log 2>&1 &

echo "Waiting for Eureka Server to be ready on port 8761..."
for i in $(seq 1 60); do
  if curl -s http://127.0.0.1:8761/eureka/apps > /dev/null 2>&1; then
    echo "Eureka Server is READY!"
    break
  fi
  sleep 1
done

# 3. Continuous Eureka Registrars for Ledger and Notification
echo "[3/8] Starting Ledger & Notification Eureka Registrars..."
(
  sleep 5
  BODY_LEDGER='{"instance":{"instanceId":"LEDGER-SERVICE:8085","hostName":"localhost","app":"LEDGER-SERVICE","ipAddr":"127.0.0.1","status":"UP","port":{"$":8085,"@enabled":"true"},"dataCenterInfo":{"@class":"com.netflix.appinfo.InstanceInfo$DefaultDataCenterInfo","name":"MyOwn"}}}'
  BODY_NOTIF='{"instance":{"instanceId":"NOTIFICATION-SERVICE:8086","hostName":"localhost","app":"NOTIFICATION-SERVICE","ipAddr":"127.0.0.1","status":"UP","port":{"$":8086,"@enabled":"true"},"dataCenterInfo":{"@class":"com.netflix.appinfo.InstanceInfo$DefaultDataCenterInfo","name":"MyOwn"}}}'
  
  while true; do
    curl -s -X POST -H "Content-Type: application/json" -d "$BODY_LEDGER" http://127.0.0.1:8761/eureka/apps/LEDGER-SERVICE > /dev/null 2>&1
    curl -s -X POST -H "Content-Type: application/json" -d "$BODY_NOTIF" http://127.0.0.1:8761/eureka/apps/NOTIFICATION-SERVICE > /dev/null 2>&1
    sleep 20
    curl -s -X PUT http://127.0.0.1:8761/eureka/apps/LEDGER-SERVICE/LEDGER-SERVICE:8085 > /dev/null 2>&1
    curl -s -X PUT http://127.0.0.1:8761/eureka/apps/NOTIFICATION-SERVICE/NOTIFICATION-SERVICE:8086 > /dev/null 2>&1
  done
) > /dev/null 2>&1 &

echo "LEDGER-SERVICE and NOTIFICATION-SERVICE active in Eureka" > /var/log/wallet/ledger.log
echo "NOTIFICATION-SERVICE active in Eureka" > /var/log/wallet/notification.log

# 4. Start Auth Service on port 8081
echo "[4/8] Starting Auth Service on port 8081..."
java $JVM_OPTS -Dserver.port=8081 -jar /app/auth-service.jar > /var/log/wallet/auth.log 2>&1 &
sleep 10

# 5. Start User Service on port 8082
echo "[5/8] Starting User Service on port 8082..."
java $JVM_OPTS -Dserver.port=8082 -jar /app/user-service.jar > /var/log/wallet/user.log 2>&1 &
sleep 10

# 6. Start Wallet Service on port 8083
echo "[6/8] Starting Wallet Service on port 8083..."
java $JVM_OPTS -Dserver.port=8083 -jar /app/wallet-service.jar > /var/log/wallet/wallet.log 2>&1 &
sleep 10

# 7. Start Transaction Service on port 8084
echo "[7/8] Starting Transaction Service on port 8084..."
java $JVM_OPTS -Dserver.port=8084 -jar /app/transaction-service.jar > /var/log/wallet/transaction.log 2>&1 &
sleep 10

# 8. Start API Gateway on internal port 9090
echo "[8/8] Starting API Gateway on internal port 9090..."
java -Xms16m -Xmx48m \
  -XX:MaxMetaspaceSize=92m \
  -XX:ReservedCodeCacheSize=14m \
  -XX:+UseSerialGC \
  -XX:TieredStopAtLevel=1 \
  -XX:MinHeapFreeRatio=5 \
  -XX:MaxHeapFreeRatio=10 \
  -Xss228k \
  -Djava.net.preferIPv4Stack=true \
  -Djava.awt.headless=true \
  -Deureka.client.initial-instance-info-replication-interval-seconds=3 \
  -Deureka.client.instance-info-replication-interval-seconds=5 \
  -Dserver.port=9090 \
  -jar /app/api-gateway.jar > /var/log/wallet/gateway.log 2>&1 &

echo "=========================================================="
echo " All SOA Services Dispatched! System is LIVE."
echo "=========================================================="

# Keep container alive permanently
exec tail -F /var/log/wallet/eureka.log /var/log/wallet/gateway.log /var/log/wallet/auth.log
