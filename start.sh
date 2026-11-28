#!/usr/bin/env bash
set -e

PORT="${PORT:-8080}"
echo "============================================="
echo " Starting FinLedger API Gateway on port ${PORT}..."
echo "============================================="

JAR_FILE="api-gateway/target/api-gateway-1.0.0-SNAPSHOT.jar"

if [ ! -f "$JAR_FILE" ]; then
    echo "JAR not found at $JAR_FILE, searching for built jars..."
    JAR_FILE=$(find . -name "*.jar" ! -name "*original*" | grep -E "gateway|registry|service" | head -n 1)
fi

echo "Executing: java -Dserver.port=${PORT} -jar ${JAR_FILE}"
exec java -Dserver.port="${PORT}" -jar "${JAR_FILE}"
