#!/usr/bin/env bash
set -euo pipefail

# Linux 集群提交示例：
# 1. 先执行 mvn -DskipTests package
# 2. 根据实际路径修改 MYSQL_JAR、INPUT_PATH、OUTPUT_PATH

MYSQL_JAR="${MYSQL_JAR:-/opt/jars/mysql-connector-j-8.4.0.jar}"
INPUT_PATH="${INPUT_PATH:-hdfs:///data/ecommerce}"
OUTPUT_PATH="${OUTPUT_PATH:-hdfs:///output/ecommerce}"
MYSQL_URL="${MYSQL_URL:-jdbc:mysql://localhost:3306/ecommerce_analytics?useSSL=false&serverTimezone=Asia/Shanghai}"
MYSQL_USER="${MYSQL_USER:-root}"
MYSQL_PASSWORD="${MYSQL_PASSWORD:-root}"

spark-submit \
  --master yarn \
  --deploy-mode client \
  --jars "$MYSQL_JAR" \
  --class com.suyuanbo.behavior.BehaviorAnalysisJob \
  target/ecommerce-behavior-analysis-1.0.0.jar \
  --input "$INPUT_PATH" \
  --output "$OUTPUT_PATH" \
  --mysql-url "$MYSQL_URL" \
  --mysql-user "$MYSQL_USER" \
  --mysql-password "$MYSQL_PASSWORD"
