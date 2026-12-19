#!/usr/bin/env python3
"""生成电商用户行为和订单样例 CSV，仅使用 Python 标准库。"""

import csv
import random
from datetime import datetime, timedelta
from pathlib import Path

random.seed(20261219)

USER_COUNT = 200
ITEM_COUNT = 80
CATEGORY_COUNT = 10
DAYS = 14
OUTPUT_DIR = Path(__file__).resolve().parent.parent / "data"


def main():
    OUTPUT_DIR.mkdir(parents=True, exist_ok=True)
    end_date = datetime(2026, 12, 18, 23, 59, 59)
    start_date = end_date - timedelta(days=DAYS - 1)

    behavior_rows = []
    order_rows = []
    order_id = 100000

    for day_offset in range(DAYS):
        day = start_date + timedelta(days=day_offset)
        for user_id in range(1, USER_COUNT + 1):
            # 部分用户当天不活跃，制造留存变化
            if random.random() < 0.28:
                continue

            session_events = random.randint(2, 12)
            base_seconds = random.randint(8 * 3600, 22 * 3600)

            for event_index in range(session_events):
                item_id = random.randint(1, ITEM_COUNT)
                category_id = (item_id - 1) % CATEGORY_COUNT + 1
                timestamp = int((day + timedelta(seconds=base_seconds + event_index * random.randint(20, 300))).timestamp())

                roll = random.random()
                if roll < 0.68:
                    behavior = "pv"
                elif roll < 0.80:
                    behavior = "fav"
                elif roll < 0.92:
                    behavior = "cart"
                else:
                    behavior = "buy"

                behavior_rows.append([
                    user_id, item_id, category_id, behavior, timestamp
                ])

                if behavior == "buy" and random.random() < 0.82:
                    order_id += 1
                    amount = round(random.uniform(19.9, 599.0), 2)
                    pay_time = datetime.fromtimestamp(timestamp).strftime("%Y-%m-%d %H:%M:%S")
                    pay_status = "paid" if random.random() > 0.06 else "refund"
                    order_rows.append([
                        f"O{order_id}", user_id, item_id, amount, pay_status, pay_time
                    ])

    random.shuffle(behavior_rows)

    behavior_path = OUTPUT_DIR / "user_behavior.csv"
    with behavior_path.open("w", newline="", encoding="utf-8") as f:
        writer = csv.writer(f)
        writer.writerow(["user_id", "item_id", "category_id", "behavior_type", "timestamp"])
        writer.writerows(behavior_rows)

    orders_path = OUTPUT_DIR / "orders.csv"
    with orders_path.open("w", newline="", encoding="utf-8") as f:
        writer = csv.writer(f)
        writer.writerow(["order_id", "user_id", "item_id", "amount", "pay_status", "pay_time"])
        writer.writerows(order_rows)

    print(f"generated {len(behavior_rows)} behavior rows -> {behavior_path}")
    print(f"generated {len(order_rows)} paid/refund orders -> {orders_path}")


if __name__ == "__main__":
    main()
