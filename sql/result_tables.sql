CREATE DATABASE IF NOT EXISTS ecommerce_analytics DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE ecommerce_analytics;

-- Spark JDBC Overwrite 会自动建表；以下 DDL 供需要手动建表或加索引时参考。

CREATE TABLE IF NOT EXISTS daily_gmv (
    order_date DATE PRIMARY KEY COMMENT '订单日期',
    gmv DECIMAL(14,2) COMMENT 'GMV',
    order_count BIGINT COMMENT '支付订单数',
    pay_user_count BIGINT COMMENT '支付用户数',
    avg_order_value DECIMAL(12,2) COMMENT '客单价'
) COMMENT='每日 GMV 汇总';

CREATE TABLE IF NOT EXISTS funnel_summary (
    behavior_type VARCHAR(16) PRIMARY KEY COMMENT '行为类型',
    event_count BIGINT COMMENT '事件次数',
    uv BIGINT COMMENT '独立用户数',
    behavior_order INT COMMENT '漏斗顺序'
) COMMENT='行为漏斗汇总';

CREATE TABLE IF NOT EXISTS funnel_daily (
    event_date DATE PRIMARY KEY,
    pv BIGINT,
    fav BIGINT,
    cart BIGINT,
    buy BIGINT,
    pv_to_buy_rate DECIMAL(8,4),
    cart_to_buy_rate DECIMAL(8,4)
) COMMENT='每日转化漏斗';

CREATE TABLE IF NOT EXISTS item_hot (
    item_id BIGINT PRIMARY KEY,
    pv_count BIGINT,
    fav_count BIGINT,
    cart_count BIGINT,
    buy_count BIGINT,
    uv BIGINT,
    pv_buy_rate DECIMAL(8,4),
    gmv DECIMAL(14,2),
    order_count BIGINT
) COMMENT='热门商品指标';

CREATE TABLE IF NOT EXISTS user_retention (
    first_date DATE PRIMARY KEY COMMENT '新增日期',
    new_users BIGINT COMMENT '新增用户数',
    retained_d1 BIGINT COMMENT '次日留存用户数',
    retained_d7 BIGINT COMMENT '7日留存用户数',
    retention_d1 DECIMAL(8,4),
    retention_d7 DECIMAL(8,4)
) COMMENT='新增用户留存';
