# 电商用户行为分析与可视化平台

基于 **Spark / Scala / MySQL / ECharts** 的离线用户行为分析项目，覆盖数据清洗、去重、指标聚合、MySQL 落地和可视化看板。

## 数据链路

```text
CSV 行为/订单数据
    → Spark 清洗、空值过滤、行为类型校验、时间转换、去重
    → GMV、转化漏斗、热门商品、用户留存聚合
    → MySQL 结果表 / JSON 输出
    → ECharts 看板
```

## 目录说明

```text
02-ecommerce-behavior/
├── data/                         # 样例 CSV（运行生成脚本后出现）
├── dashboard/
│   ├── index.html                # ECharts 看板
│   └── data.js                   # 看板数据，可由脚本从 MySQL 导出
├── scripts/
│   ├── generate_sample_data.py   # 生成模拟数据
│   ├── export_dashboard.py       # MySQL → dashboard/data.js
│   └── submit.sh                 # Linux/YARN 提交示例
├── sql/result_tables.sql         # 结果库表结构
├── docker-compose.yml            # MySQL 结果库，映射 3307
└── src/main/scala/.../BehaviorAnalysisJob.scala
```

## 指标口径

- **GMV**：只统计 `pay_status = paid` 且金额大于 0 的订单，汇总支付金额、订单数、支付用户数和客单价。
- **转化漏斗**：按 `pv / fav / cart / buy` 统计事件次数、UV，以及浏览到购买、加购到购买转化率。
- **热门商品**：统计每个商品的浏览、收藏、加购、购买次数、UV、购买转化率和 GMV，按浏览量排序取 TOP100。
- **用户留存**：以用户首次活跃日期为新增日期，计算次日和第 7 日留存率。
- **去重规则**：行为数据按 `user_id + item_id + behavior_type + timestamp` 去重。

## 本地运行

### 1. 生成样例数据

```bash
python scripts/generate_sample_data.py
```

生成：

- `data/user_behavior.csv`
- `data/orders.csv`

### 2. 启动 MySQL

```bash
docker compose up -d
```

MySQL 映射到本机 `3307`，数据库为 `ecommerce_analytics`，首次启动自动执行结果表 SQL。

### 3. 打包

要求 JDK 8/11/17、Maven、Spark 3.5.x。

```bash
mvn -DskipTests package
```

### 4. 提交 Spark 本地任务

```bash
spark-submit \
  --master local[*] \
  --class com.suyuanbo.behavior.BehaviorAnalysisJob \
  target/ecommerce-behavior-analysis-1.0.0.jar \
  --input data \
  --output output \
  --mysql-url "jdbc:mysql://localhost:3307/ecommerce_analytics?useSSL=false&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true" \
  --mysql-user root \
  --mysql-password root
```

如果暂时没有 MySQL，只输出 JSON：

```bash
spark-submit \
  --master local[*] \
  --class com.suyuanbo.behavior.BehaviorAnalysisJob \
  target/ecommerce-behavior-analysis-1.0.0.jar \
  --input data \
  --output output \
  --mysql-enabled false
```

### 5. 导出看板数据并打开

```bash
pip install pymysql
python scripts/export_dashboard.py --port 3307 --password root
```

直接用浏览器打开 `dashboard/index.html`。当前仓库自带一份演示 `data.js`，运行导出脚本后会替换为 MySQL 真实聚合结果。

## Hadoop 集群运行

1. 将 CSV 上传到 HDFS，例如 `/data/ecommerce`。
2. 将任务包和 MySQL 驱动上传到集群。
3. 参考 `scripts/submit.sh` 修改路径后执行：

```bash
bash scripts/submit.sh
```

## 可写进简历的表达

- 使用 Spark SQL 对电商行为与订单数据进行空值过滤、异常行为过滤、时间格式转换和重复行为去重。
- 实现每日 GMV、客单价、转化漏斗、热门商品和新增用户次日/7 日留存等指标统计，并通过 JDBC 写入 MySQL。
- 使用 ECharts 搭建 GMV 趋势、转化漏斗、商品排行和留存趋势看板，支持从 MySQL 导出聚合结果。
- 了解 HDFS 数据上传、spark-submit 提交和 YARN 运行模式，可扩展为 Oozie/Airflow 定时调度任务。

## 后续扩展

- 接入 Kafka/Flink 做实时 GMV 和实时热门商品。
- 增加分区表、Parquet/ORC 存储和数据质量校验。
- 增加 Elasticsearch 商品搜索或 Redis 热点商品缓存。
- 使用 Airflow/DolphinScheduler 调度每日离线任务。
