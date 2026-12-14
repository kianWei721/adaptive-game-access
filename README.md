# Adaptive Game Access (AGA)

## Introduction / 项目简介
**中文**：Adaptive Game Access（AGA）是一个面向残障 FPS 玩家的无障碍输入适配训练平台。项目通过自研的 Canvas 训练场采集用户输入行为，分析震颤、过冲、点击稳定性、反应时间与疲劳等指标，并提供能力画像与辅助配置建议。第一阶段仅聚焦于独立训练场，不接入任何第三方游戏，也不提供任何作弊相关能力。

**English**: Adaptive Game Access (AGA) is an accessibility input adaptation training platform for disabled FPS gamers. It uses a self-developed Canvas training ground to capture player input patterns, analyze tremor, overshoot, click stability, reaction time, and fatigue, and provide ability profiling with assist-configuration recommendations. Phase 1 is strictly limited to a standalone training environment with no third-party game integration and no cheating-related functionality.

## Tech Stack / 技术栈
- Backend: Java 17, Spring Boot 3, MyBatis-Plus, MySQL
- Frontend: Vue 3, TypeScript, Vite, Element Plus, Canvas

## Project Structure / 项目结构
```text
adaptive-game-access/
├── backend/          # Spring Boot backend
├── frontend/         # Vue 3 frontend
├── docs/             # Documentation
│   ├── product-requirement.md
│   ├── api-design.md
│   ├── database-design.md
│   └── accessibility-boundary.md
└── README.md
```

## Quick Start / 快速开始

### Prerequisites / 环境要求
- JDK 17+
- Node.js 18+
- MySQL 8.0+
- Maven 3.8+

### Database Setup / 数据库初始化
```bash
mysql -u root -p < backend/src/main/resources/db/init.sql
```

### Backend / 后端启动
```bash
cd backend
mvn clean package -DskipTests
java -jar target/adaptive-game-access-1.0.0.jar
# Or for development:
mvn spring-boot:run
```
Backend runs on http://localhost:8080
Swagger UI: http://localhost:8080/doc.html

### Frontend / 前端启动
```bash
cd frontend
npm install
npm run dev
```
Frontend runs on http://localhost:5173

## API Documentation / 接口文档
See `docs/api-design.md` or visit Swagger UI at http://localhost:8080/doc.html

## Accessibility Boundary / 无障碍边界
**中文**：本项目是无障碍训练与研究工具，所有训练和分析均在自研 Canvas 训练场内完成；不读取游戏内存、不进行进程 Hook、不绕过反作弊，也不与第三方游戏直接集成。

**English**: This project is an accessibility training and research tool. All training and analysis happen inside a self-developed Canvas training ground; it does not read game memory, hook processes, bypass anti-cheat, or directly integrate with third-party games.

## License
MIT

## Local credentials

Set `DB_USERNAME` and `DB_PASSWORD` in the process environment before starting the backend. `DB_URL` optionally overrides the local JDBC URL. Build with Maven rather than running old committed target output. Do not commit actual credentials or local configuration. Previously committed credentials must be rotated if they were ever used outside disposable development environments.
