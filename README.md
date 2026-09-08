# 次元广场 (Dimension Square)

> 面向 ACG 圈层的「线下商业广场 + 活动」聚合 H5 平台，由 AI 辅助开发。
> 将漫展、谷子店、IP 周边、主题餐饮等线下场景整合为手机端可逛的虚拟广场，
> 内置 AI 看板娘「小次」，实现「线上内容触达 → 线下到店消费 / 活动」的业务闭环。

- 体验：http://47.105.44.54:8082/

前端：Vue 3 · Vant 4 · Pinia · Vite  
后端：Spring Boot 3 · MyBatis-Plus · MySQL 8 · Redis 6 · Spring AI

---

## 功能

- **首页聚合**：Banner + 热门活动 + 精选商品 + 推荐店铺 + 资讯 + AI 迎宾
- **活动系统**：筛选 / 排序、预约日期选择（活动期内限 7 天）、签到、图鉴收集
- **商品系统**：多标签筛选（IP / 类型）、同 IP 本店推荐、收藏
- **商家系统**：四层楼 41 个铺位、商家 ↔ 活动 / 商品双向关联、跨楼导购
- **导航寻路**：Dijkstra + 双向邻接表，同层最短路径
- **评论互动**：两层嵌套评论 + 24 个小次表情包 + 点赞防刷 + 梗评统计
- **消息通知**：回复 / 点赞通知、未读计数、分类 Tab
- **AI 导购**：大模型函数调用，多轮对话 + IP 介绍 + 商品 / 活动推荐
- **签到图鉴**：每日签到累计解锁隐藏款卡片

## 业务闭环

- 注册 → 登录 → 兴趣选择 → 个性化推荐
- 浏览活动 → 详情 → 预约 → 取消 / 新增
- 浏览商品 → 详情 → 收藏 → 同 IP 推荐 → 到店购买
- 跨楼导航（Dijkstra 同层引导）
- 每日签到 → 图鉴收集 → 隐藏款解锁
- 评论 → 回复 → 点赞 → 通知
- AI 助手小次（LLM 多轮对话 + 函数调用）

---

## 快速开始

前置：JDK 17+ · MySQL 8+ · Redis 6+。

```sql
-- 1. 初始化数据库
CREATE DATABASE IF NOT EXISTS square_dimension DEFAULT CHARACTER SET utf8mb4;
USE square_dimension;
SOURCE backend/src/main/resources/sql/sql_up/schema_full.sql;  -- 建表（21 张）
SOURCE backend/src/main/resources/sql/sql_up/data_full.sql;     -- 灌数据
```

```bash
# 2. 配置（修改数据库密码与 AI API Key）
#    backend/src/main/resources/application.yml
#    spring.datasource.password / spring.ai.openai.api-key / spring.ai.openai.chat.options.model

# 3. 启动后端（8082 端口，同时提供前端静态资源）
cd backend
java -jar target/square-1.0.0.jar
```

访问 http://localhost:8082/

测试账号：`admin1` / 密码 `123456`

## 部署

```
backend/target/square-1.0.0.jar     # 后端打包产物（含前端 dist 与 AI 人设）
backend/images/                     # 静态图片（须与 jar 同级）
backend/src/main/resources/sql/sql_up/  # 部署用全量脚本
```

## 目录结构

```
├── frontend/    # 前端源码（Vue 3 + Vant）
├── backend/     # 后端源码（Spring Boot 3）
│   └── src/main/resources/
│       ├── xiaoci/        # AI 助手小次人设
│       └── sql/sql_up/    # 数据库全量脚本
```

## API 文档

启动后访问 Knife4j：[http://localhost:8082/doc.html](http://localhost:8082/doc.html)（接口均以 `/api` 前缀，RESTful 设计）。

---

## License

MIT License

## 说明

本项目数据（含图片、文案）均来自创作构思，不存在任何真实消费、交易、获利场景。
