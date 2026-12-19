// 看板演示数据。运行 Spark 作业并查询 MySQL 后，可用真实结果替换本文件。
window.DASHBOARD_DATA = {
  dailyGmv: [
    { date: "2026-12-05", gmv: 18650.5, orders: 96, users: 81, avg: 194.28 },
    { date: "2026-12-06", gmv: 21480.0, orders: 112, users: 94, avg: 191.79 },
    { date: "2026-12-07", gmv: 17230.9, orders: 88, users: 75, avg: 195.81 },
    { date: "2026-12-08", gmv: 19870.2, orders: 101, users: 89, avg: 196.73 },
    { date: "2026-12-09", gmv: 23610.8, orders: 121, users: 103, avg: 195.13 },
    { date: "2026-12-10", gmv: 25980.6, orders: 134, users: 112, avg: 193.89 },
    { date: "2026-12-11", gmv: 28420.1, orders: 148, users: 126, avg: 192.03 },
    { date: "2026-12-12", gmv: 35680.4, orders: 189, users: 158, avg: 188.79 },
    { date: "2026-12-13", gmv: 31240.7, orders: 162, users: 139, avg: 192.84 },
    { date: "2026-12-14", gmv: 22890.3, orders: 117, users: 98, avg: 195.64 },
    { date: "2026-12-15", gmv: 20560.9, orders: 105, users: 91, avg: 195.82 },
    { date: "2026-12-16", gmv: 22140.6, orders: 114, users: 97, avg: 194.22 },
    { date: "2026-12-17", gmv: 24980.2, orders: 128, users: 109, avg: 195.16 },
    { date: "2026-12-18", gmv: 27860.5, orders: 143, users: 121, avg: 194.83 }
  ],
  funnel: [
    { name: "浏览 PV", value: 18230 },
    { name: "收藏", value: 2140 },
    { name: "加购", value: 2980 },
    { name: "购买", value: 980 }
  ],
  hotItems: [
    { itemId: 12, pv: 1280, buy: 86, gmv: 18920.5 },
    { itemId: 35, pv: 1160, buy: 74, gmv: 15680.0 },
    { itemId: 8, pv: 1042, buy: 69, gmv: 12460.8 },
    { itemId: 51, pv: 980, buy: 58, gmv: 10980.2 },
    { itemId: 23, pv: 875, buy: 52, gmv: 9870.6 },
    { itemId: 66, pv: 812, buy: 47, gmv: 8650.3 },
    { itemId: 44, pv: 760, buy: 41, gmv: 7240.9 },
    { itemId: 19, pv: 690, buy: 38, gmv: 6510.4 }
  ],
  retention: [
    { date: "2026-12-05", d1: 0.42, d7: 0.18 },
    { date: "2026-12-06", d1: 0.45, d7: 0.21 },
    { date: "2026-12-07", d1: 0.39, d7: 0.16 },
    { date: "2026-12-08", d1: 0.47, d7: 0.22 },
    { date: "2026-12-09", d1: 0.44, d7: 0.19 },
    { date: "2026-12-10", d1: 0.48, d7: 0.23 },
    { date: "2026-12-11", d1: 0.51, d7: 0.25 },
    { date: "2026-12-12", d1: 0.56, d7: 0.28 }
  ]
};
