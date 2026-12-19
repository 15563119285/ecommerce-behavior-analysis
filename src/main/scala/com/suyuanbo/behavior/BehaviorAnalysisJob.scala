package com.suyuanbo.behavior

import org.apache.spark.sql.functions._
import org.apache.spark.sql.types._
import org.apache.spark.sql.{DataFrame, SaveMode, SparkSession}

import java.nio.file.{Files, Paths}
import java.util.Properties

/**
 * 电商用户行为离线分析作业。
 *
 * 输入目录：
 *   user_behavior.csv：user_id,item_id,category_id,behavior_type,timestamp
 *   orders.csv（可选）：order_id,user_id,item_id,amount,pay_status,pay_time
 *
 * 输出：
 *   1. MySQL 结果表，供可视化后端或报表查询；
 *   2. JSON 文件，便于调试和导出看板数据。
 */
object BehaviorAnalysisJob {

  def main(args: Array[String]): Unit = {
    val input = argOr(args, "--input", sys.env.getOrElse("INPUT_PATH", "data"))
    val output = argOr(args, "--output", sys.env.getOrElse("OUTPUT_PATH", "output"))
    val mysqlEnabled = argOr(args, "--mysql-enabled", sys.env.getOrElse("MYSQL_ENABLED", "true")).toBoolean
    val mysqlUrl = argOr(args, "--mysql-url",
      sys.env.getOrElse("MYSQL_URL",
        "jdbc:mysql://localhost:3306/ecommerce_analytics?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai&useSSL=false&allowPublicKeyRetrieval=true"))
    val mysqlUser = argOr(args, "--mysql-user", sys.env.getOrElse("MYSQL_USER", "root"))
    val mysqlPassword = argOr(args, "--mysql-password", sys.env.getOrElse("MYSQL_PASSWORD", "root"))

    val builder = SparkSession.builder().appName("ecommerce-behavior-analysis")
    sys.env.get("SPARK_MASTER").foreach(builder.master)
    val spark = builder.getOrCreate()
    spark.sparkContext.setLogLevel("WARN")

    try {
      import spark.implicits._

      val behavior = loadBehavior(spark, input)
      val orders = loadOrders(spark, input)

      behavior.cache()

      val dailyGmv = buildDailyGmv(orders)
      val funnelSummary = buildFunnelSummary(behavior)
      val funnelDaily = buildDailyFunnel(behavior)
      val itemHot = buildHotItems(behavior, orders)
      val retention = buildRetention(behavior)

      println("===== GMV 趋势 =====")
      dailyGmv.show(false)
      println("===== 转化漏斗 =====")
      funnelSummary.show(false)
      println("===== 热门商品 TOP10 =====")
      itemHot.show(10, false)
      println("===== 用户留存 =====")
      retention.show(false)

      writeJson(dailyGmv, s"$output/json/daily_gmv")
      writeJson(funnelSummary, s"$output/json/funnel_summary")
      writeJson(funnelDaily, s"$output/json/funnel_daily")
      writeJson(itemHot, s"$output/json/item_hot")
      writeJson(retention, s"$output/json/user_retention")

      if (mysqlEnabled) {
        writeMysql(dailyGmv, "daily_gmv", mysqlUrl, mysqlUser, mysqlPassword)
        writeMysql(funnelSummary, "funnel_summary", mysqlUrl, mysqlUser, mysqlPassword)
        writeMysql(funnelDaily, "funnel_daily", mysqlUrl, mysqlUser, mysqlPassword)
        writeMysql(itemHot, "item_hot", mysqlUrl, mysqlUser, mysqlPassword)
        writeMysql(retention, "user_retention", mysqlUrl, mysqlUser, mysqlPassword)
      }
    } finally {
      spark.stop()
    }
  }

  private def loadBehavior(spark: SparkSession, input: String): DataFrame = {
    val schema = StructType(Seq(
      StructField("user_id", LongType, nullable = true),
      StructField("item_id", LongType, nullable = true),
      StructField("category_id", LongType, nullable = true),
      StructField("behavior_type", StringType, nullable = true),
      StructField("timestamp", LongType, nullable = true)
    ))

    spark.read
      .option("header", "true")
      .schema(schema)
      .csv(s"$input/user_behavior.csv")
      .na.drop(Seq("user_id", "item_id", "behavior_type", "timestamp"))
      .filter(col("behavior_type").isin("pv", "cart", "fav", "buy"))
      .filter(col("timestamp") > 0)
      .withColumn("event_time", from_unixtime(col("timestamp")).cast(TimestampType))
      .withColumn("event_date", to_date(col("event_time")))
      .dropDuplicates("user_id", "item_id", "behavior_type", "timestamp")
  }

  private def loadOrders(spark: SparkSession, input: String): DataFrame = {
    val orderPath = s"$input/orders.csv"
    val schema = StructType(Seq(
      StructField("order_id", StringType, nullable = true),
      StructField("user_id", LongType, nullable = true),
      StructField("item_id", LongType, nullable = true),
      StructField("amount", DecimalType(12, 2), nullable = true),
      StructField("pay_status", StringType, nullable = true),
      StructField("pay_time", StringType, nullable = true)
    ))

    val raw = if (Files.exists(Paths.get(orderPath))) {
      spark.read.option("header", "true").schema(schema).csv(orderPath)
    } else {
      spark.createDataFrame(spark.sparkContext.emptyRDD[org.apache.spark.sql.Row], schema)
    }

    raw.na.drop(Seq("order_id", "user_id", "item_id", "amount"))
      .filter(col("pay_status") === "paid")
      .filter(col("amount") > 0)
      .withColumn("order_time", to_timestamp(col("pay_time")))
      .withColumn("order_date", to_date(col("order_time")))
      .dropDuplicates("order_id")
  }

  private def buildDailyGmv(orders: DataFrame): DataFrame = {
    orders.groupBy("order_date")
      .agg(
        sum("amount").as("gmv"),
        countDistinct("order_id").as("order_count"),
        countDistinct("user_id").as("pay_user_count"),
        round(avg("amount"), 2).as("avg_order_value")
      )
      .orderBy("order_date")
  }

  private def buildFunnelSummary(behavior: DataFrame): DataFrame = {
    behavior.groupBy("behavior_type")
      .agg(
        count("*").as("event_count"),
        countDistinct("user_id").as("uv")
      )
      .withColumn("behavior_order",
        when(col("behavior_type") === "pv", 1)
          .when(col("behavior_type") === "fav", 2)
          .when(col("behavior_type") === "cart", 3)
          .when(col("behavior_type") === "buy", 4)
          .otherwise(9))
      .orderBy("behavior_order")
  }

  private def buildDailyFunnel(behavior: DataFrame): DataFrame = {
    val pivoted = behavior.groupBy("event_date")
      .pivot("behavior_type", Seq("pv", "fav", "cart", "buy"))
      .count()
      .na.fill(0)

    pivoted
      .withColumn("pv_to_buy_rate", rate(col("buy"), col("pv")))
      .withColumn("cart_to_buy_rate", rate(col("buy"), col("cart")))
      .orderBy("event_date")
  }

  private def buildHotItems(behavior: DataFrame, orders: DataFrame): DataFrame = {
    val itemBehavior = behavior.groupBy("item_id")
      .agg(
        sum(when(col("behavior_type") === "pv", 1).otherwise(0)).as("pv_count"),
        sum(when(col("behavior_type") === "fav", 1).otherwise(0)).as("fav_count"),
        sum(when(col("behavior_type") === "cart", 1).otherwise(0)).as("cart_count"),
        sum(when(col("behavior_type") === "buy", 1).otherwise(0)).as("buy_count"),
        countDistinct("user_id").as("uv")
      )
      .withColumn("pv_buy_rate", rate(col("buy_count"), col("pv_count")))

    val itemGmv = orders.groupBy("item_id")
      .agg(
        sum("amount").as("gmv"),
        countDistinct("order_id").as("order_count")
      )

    itemBehavior.join(itemGmv, Seq("item_id"), "left")
      .na.fill(0, Seq("gmv", "order_count"))
      .orderBy(desc("pv_count"), desc("buy_count"))
      .limit(100)
  }

  private def buildRetention(behavior: DataFrame): DataFrame = {
    val firstDate = behavior.groupBy("user_id")
      .agg(min("event_date").as("first_date"))

    val userActiveDate = behavior.select("user_id", "event_date").distinct()

    val joined = firstDate.join(userActiveDate, "user_id")
      .withColumn("day_diff", datediff(col("event_date"), col("first_date")))

    joined.groupBy("first_date")
      .agg(
        countDistinct("user_id").as("new_users"),
        countDistinct(when(col("day_diff") === 1, col("user_id"))).as("retained_d1"),
        countDistinct(when(col("day_diff") === 7, col("user_id"))).as("retained_d7")
      )
      .withColumn("retention_d1", rate(col("retained_d1"), col("new_users")))
      .withColumn("retention_d7", rate(col("retained_d7"), col("new_users")))
      .orderBy("first_date")
  }

  private def rate(numerator: org.apache.spark.sql.Column,
                   denominator: org.apache.spark.sql.Column): org.apache.spark.sql.Column = {
    round(numerator / when(denominator === 0, lit(null)).otherwise(denominator), 4)
  }

  private def writeJson(df: DataFrame, path: String): Unit = {
    df.coalesce(1).write.mode(SaveMode.Overwrite).json(path)
  }

  private def writeMysql(df: DataFrame,
                         table: String,
                         url: String,
                         user: String,
                         password: String): Unit = {
    val properties = new Properties()
    properties.setProperty("user", user)
    properties.setProperty("password", password)
    properties.setProperty("driver", "com.mysql.cj.jdbc.Driver")
    properties.setProperty("rewriteBatchedStatements", "true")

    df.write
      .mode(SaveMode.Overwrite)
      .option("truncate", "true")
      .jdbc(url, table, properties)
  }

  private def argOr(args: Array[String], key: String, default: String): String = {
    val index = args.indexOf(key)
    if (index >= 0 && index + 1 < args.length) args(index + 1) else default
  }
}
