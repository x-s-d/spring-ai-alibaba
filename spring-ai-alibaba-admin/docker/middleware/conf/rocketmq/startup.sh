#!/bin/sh
set -e

# ==============================================
# RocketMQ Single Container Startup Script (Simplified)
# ==============================================
# Uses official Local mode: mqnamesrv + mqbroker --enable-proxy
# Reference: https://rocketmq.apache.org/docs/deploymentOperations/02Dashboard
# ==============================================

CONF_DIR="/home/rocketmq/rocketmq-5.3.2/conf"

log_info()  { echo "[INFO]  $(date '+%Y-%m-%d %H:%M:%S') $1"; }
log_error() { echo "[ERROR] $(date '+%Y-%m-%d %H:%M:%S') $1" >&2; }

# ==============================================
# 1. Start NameServer
# ==============================================
log_info "Starting RocketMQ NameServer..."
sh mqnamesrv > /tmp/namesrv.log 2>&1 &

until sh mqadmin clusterList -n localhost:9876 > /dev/null 2>&1; do
    log_info "Waiting for NameServer..."
    sleep 3
done
log_info "NameServer is ready."

# ==============================================
# 2. Start Broker + Proxy (official Local mode)
# mqbroker --enable-proxy will auto-discover rmq-proxy.json from classpath
# ==============================================
log_info "Starting RocketMQ Broker with Proxy..."
sh mqbroker -c "$CONF_DIR/broker.conf" -n localhost:9876 --enable-proxy > /tmp/broker.log 2>&1 &

log_info "Waiting for Broker to register..."
MAX_RETRIES=30
count=0
while ! sh mqadmin clusterList -n localhost:9876 2>/dev/null | grep -q "DefaultCluster"; do
    count=$((count + 1))
    if [ $count -ge $MAX_RETRIES ]; then
        log_error "Broker failed to register after ${MAX_RETRIES} retries. Last 50 lines:"
        tail -50 /tmp/broker.log
        exit 1
    fi
    log_info "Waiting for broker registration... ($count/$MAX_RETRIES)"
    sleep 5
done
log_info "Broker registered successfully."

# ==============================================
# 3. Initialize Topics
# ==============================================
log_info "Initializing topics..."
sh mqadmin updateTopic -n localhost:9876 -b localhost:21009 \
    -t topic_saa_studio_document_index -a +message.type=NORMAL
sh mqadmin updateSubGroup -n localhost:9876 -b localhost:21009 \
    -g group_saa_studio_document_index
log_info "Topics initialized."

# ==============================================
# 4. Keep container running
# ==============================================
log_info "=========================================="
log_info "RocketMQ started successfully!"
log_info "  NameServer : localhost:9876"
log_info "  Broker     : localhost:21009"
log_info "  Proxy Remoting : localhost:21011"
log_info "  Proxy gRPC : localhost:21013"
log_info "=========================================="

tail -f /dev/null