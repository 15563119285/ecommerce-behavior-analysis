#!/usr/bin/env python3
"""从 MySQL 聚合结果导出 ECharts 看板使用的 data.js。

依赖：pip install pymysql
示例：
  python scripts/export_dashboard.py --port 3307 --password root
"""

import argparse
import json
from datetime import date, datetime
from decimal import Decimal
from pathlib import Path

import pymysql


def json_default(value):
    if isinstance(value, (Decimal, date, datetime)):
        return str(value)
    raise TypeError(f"不支持的类型: {type(value)}")


def query(conn, sql):
    with conn.cursor(pymysql.cursors.DictCursor) as cursor:
        cursor.execute(sql)
        return cursor.fetchall()


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--host", default="localhost")
    parser.add_argument("--port", type=int, default=3307)
    parser.add_argument("--user", default="root")
    parser.add_argument("--password", default="root")
    parser.add_argument("--database", default="ecommerce_analytics")
    args = parser.parse_args()

    conn = pymysql.connect(
        host=args.host,
        port=args.port,
        user=args.user,
        password=args.password,
        database=args.database,
        charset="utf8mb4",
    )

    try:
        gmv_rows = query(conn, """
            SELECT order_date AS date, gmv, order_count AS orders,
                   pay_user_count AS users, avg_order_value AS avg
            FROM daily_gmv ORDER BY order_date
        """)
        funnel_rows = query(conn, """
            SELECT behavior_type, event_count, uv
            FROM funnel_summary ORDER BY behavior_order
        """)
        hot_rows = query(conn, """
            SELECT item_id AS itemId, pv_count AS pv, buy_count AS buy, gmv
            FROM item_hot ORDER BY pv_count DESC LIMIT 8
        """)
        retention_rows = query(conn, """
            SELECT first_date AS date, retention_d1 AS d1, retention_d7 AS d7
            FROM user_retention ORDER BY first_date
        """)
    finally:
        conn.close()

    behavior_names = {
        "pv": "浏览 PV",
        "fav": "收藏",
        "cart": "加购",
        "buy": "购买",
    }
    data = {
        "dailyGmv": gmv_rows,
        "funnel": [
            {"name": behavior_names.get(r["behavior_type"], r["behavior_type"]),
             "value": int(r["event_count"])}
            for r in funnel_rows
        ],
        "hotItems": hot_rows,
        "retention": retention_rows,
    }

    output = Path(__file__).resolve().parent.parent / "dashboard" / "data.js"
    output.write_text(
        "window.DASHBOARD_DATA = " + json.dumps(data, ensure_ascii=False, default=json_default, indent=2) + ";\n",
        encoding="utf-8",
    )
    print(f"dashboard data exported: {output}")


if __name__ == "__main__":
    main()
