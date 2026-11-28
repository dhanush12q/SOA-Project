#!/usr/bin/env bash
set -e

PORT="${PORT:-8080}"
echo "============================================="
echo " Starting FinLedger API Gateway on port ${PORT}..."
echo "============================================="

# Ensure target/app.jar exists for default platform glob matching
mkdir -p target
if [ -f "api-gateway/target/api-gateway-1.0.0-SNAPSHOT.jar" ]; then
    cp api-gateway/target/api-gateway-1.0.0-SNAPSHOT.jar target/app.jar
fi

JAR_FILE="target/app.jar"

if [ ! -f "$JAR_FILE" ]; then
    echo "target/app.jar not found, searching for built jars..."
    JAR_FILE=$(find . -name "*.jar" ! -name "*original*" | grep -E "gateway|registry|service" | head -n 1)
fi

echo "Executing: java -Dserver.port=${PORT} -jar ${JAR_FILE}"
exec java -Dserver.port="${PORT}" -jar "${JAR_FILE}"
