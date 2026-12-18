# 毕业证存证与校验系统

> **GradCert Chain · 基于区块链的学历证书存证与验真平台**
>
> 毕业生在线提交存证 → 教务处审核 → 三节点共识上链 → 用人单位四种方式秒级验真

![JDK 21](docs/badges/jdk.svg) ![Spring Boot 3.3.5](docs/badges/spring-boot.svg) ![MySQL 8.0](docs/badges/mysql.svg) ![Vue 3.5](docs/badges/vue.svg) ![Element Plus 2.9](docs/badges/element-plus.svg) ![ECharts 5.5](docs/badges/echarts.svg) ![Vite 5.4](docs/badges/vite.svg)

---

## 📖 项目简介

毕业证是学历证明的核心凭证，传统纸质证书与集中式电子证书存在**易伪造、难核验、数据可被单方篡改**等问题。本系统把毕业证的关键业务字段与扫描件指纹写入区块链，形成"存证—审核—校验—追溯"的完整闭环：

- **存证**：毕业生填写证书信息并上传扫描件，浏览器本地计算文件 `SHA-256` 指纹，服务端复核后生成链上记录；
- **审核**：教务处审核通过后存证生效，驳回必须填写原因并通知毕业生；
- **共识**：写入前由三个模拟节点（教务处 / 校级联盟 / 学信节点）依次验证哈希，达到 **2/3** 阈值才允许上链；
- **校验**：用人单位通过 **证书编号 / 二维码 / 链上哈希 / 文件上传** 四种方式验真，并查看完整链上证据；
- **演示**：一键校验整链完整性，模拟篡改后提示"第 N 条断裂"，恢复数据后链重新完整，直观呈现区块链防篡改原理。

界面采用 **macOS 液态玻璃（Liquid Glass）** 设计语言：毛玻璃层叠、渐变光斑极光背景、高光描边、弹性过渡动画，亮色主题，非模板化"AI 风"。

---

## 📸 界面预览

### 登录页

登录页 · 液态玻璃卡片 + 动态极光背景 + 演示账号一键填充

![登录页](docs/screenshots/01-login.jpg)

### 毕业生端

| 我的存证 | 存证申请 |
| --- | --- |
| ![我的存证](docs/screenshots/02-my-certs.jpg) | ![存证申请](docs/screenshots/03-apply.jpg) |
| 状态筛选、链上哈希、二维码 / PDF / 更正入口 | 表单 + 拖拽上传 + 浏览器本地 SHA-256 预计算 |

| 提交成功 · 三节点共识结果 | 存证详情 · 链上五字段证据 |
| --- | --- |
| ![提交成功](docs/screenshots/03c-apply-success.jpg) | ![存证详情](docs/screenshots/17-cert-detail.jpg) |
| 区块高度、记录编号、哈希与 2/3 共识投票 | index / prevHash / timestamp / data / hash 完整展示 |

| 证书二维码 | 消息中心 |
| --- | --- |
| ![证书二维码](docs/screenshots/16-qrcode.jpg) | ![消息中心](docs/screenshots/19-messages.jpg) |
| 二维码直达公开校验页 | 审核结果实时推送，未读红点提醒 |

### 校验通道（无需登录）

| 公开校验页 | 校验结果 · 真伪结论 + 链上证据 |
| --- | --- |
| ![公开校验](docs/screenshots/04c-verify-public.jpg) | ![校验结果](docs/screenshots/04b-verify-result.jpg) |
| 四种校验方式切换，支持演示数据一键校验 | 哈希重算比对、文件指纹比对、节点投票、链完整性 |

### 教务处端

统计看板 · 存证趋势 / 状态分布 / 校验方式分布 / 到期提醒 / 链运行状态（ECharts）

![统计看板](docs/screenshots/08-dashboard.jpg)

| 链信息 · 区块浏览器 | 链完整性校验通过 |
| --- | --- |
| ![链信息](docs/screenshots/05-chain.jpg) | ![链完整性校验](docs/screenshots/12-chain-integrity.jpg) |
| prevHash 与前一条 hash 的衔接关系一目了然 | 逐块重算哈希，结果显示"链完整" |

| 模拟篡改 · 第 1 条断裂 | 三节点共识演练 |
| --- | --- |
| ![模拟篡改](docs/screenshots/12b-chain-tampered.jpg) | ![三节点共识](docs/screenshots/11-consensus.jpg) |
| 数据被改但哈希未同步，红色高亮标记断裂点 | 三个节点依次验证、进度条推进、2/3 通过后允许写入 |

| 审核中心 | 驳回原因填写 |
| --- | --- |
| ![审核中心](docs/screenshots/09-review.jpg) | ![驳回原因](docs/screenshots/09b-review-reject.jpg) |
| 卡片式审核，缩略图 / 哈希 / 区块号一屏可见 | 常用原因标签一键填入，驳回必填原因 |

| 存证管理 · 表格 | Excel 批量导入 |
| --- | --- |
| ![存证管理](docs/screenshots/10-manage.jpg) | ![Excel 批量导入](docs/screenshots/10b-import-dialog.jpg) |
| 状态 / 关键字查询，详情 / PDF / 二维码 / 撤销 | 逐行校验并返回成功明细与失败原因 |

| 哈希演示 · 雪崩效应 | 校验历史 |
| --- | --- |
| ![哈希演示](docs/screenshots/06-hash-demo.jpg) | ![校验历史](docs/screenshots/18-verify-history.jpg) |
| 改动 1 个字符，高亮显示变化的哈希字符数 | 每次校验均留痕，可按角色查看全部记录 |

### 超级管理员端

| 用户管理 | 日志审计 |
| --- | --- |
| ![用户管理](docs/screenshots/13-users.jpg) | ![日志审计](docs/screenshots/14-logs.jpg) |
| 新增 / 分配角色 / 冻结解冻 / 重置密码 | 全量操作留痕，含操作人、对象、详情与 IP |

### 安全与账号

| 越权访问拦截 | 个人中心 |
| --- | --- |
| ![越权拦截](docs/screenshots/15-forbidden.jpg) | ![个人中心](docs/screenshots/07-profile.jpg) |
| 路由守卫 + 后端双重角色校验（HTTP 403） | 账号信息、角色权限清单、密码强度提示 |

---

## ✨ 功能特性

### 👨‍🎓 毕业生

- **存证申请**：证书信息表单 + 拖拽上传扫描件，浏览器 Web Crypto 本地计算 `SHA-256`，提交后展示区块高度、哈希与三节点共识投票结果
- **我的存证**：卡片列表，按状态（待审核 / 已生效 / 已驳回 / 已撤销）筛选与关键字搜索
- **链上证据**：查看区块五字段完整值、重算哈希、共识投票与版本历史时间线
- **二维码 / PDF 凭证**：A4 版式存证凭证（OpenPDF 生成，中文字体嵌入），带二维码直达校验页
- **证书更正**：生成新版本 `Vn+1` 并重新上链，旧版本数据与哈希仍保留可查
- **消息中心**：审核通过 / 驳回 / 撤销实时通知

### 🏫 教务处管理员

- **审核中心**：卡片式审核，缩略图、文件哈希、链上哈希、区块号一屏可见，支持通过 / 驳回（必填原因）
- **存证管理**：全量表格，状态与关键字查询，详情 / PDF / 二维码 / 撤销
- **Excel 批量导入**：下载模板 → 上传 xlsx → 逐行校验，返回成功条数（含区块高度）与失败原因（含行号）
- **统计看板**：存证趋势折线、状态饼图、校验方式柱状图、角色环图、30 天到期提醒、链运行状态
- **链信息浏览**：区块时间线，可展开查看五字段与重算哈希
- **校验链完整性**：逐块扫描动画 + "链完整 / 第 N 条断裂"结论
- **模拟篡改与恢复**：修改 `data` 保留原 `hash`，立即定位断裂点，一键恢复
- **三节点共识演示**：节点依次验证、进度条推进、2/3 阈值判定
- **哈希演示**：区块哈希计算器 + 雪崩效应可视化 + 从链上载入真实区块

### 🏢 用人单位

- **公开校验**：无需登录即可使用，支持编号 / 扫码 / 链哈希 / 文件四种方式
- **校验结论**：真伪判定横幅 + 具体原因（待审核 / 已驳回 / 已撤销 / 已过期 / 哈希不一致 / 文件被替换）
- **校验留痕**：每次校验记录方式、结果、操作人与来源 IP，可在"校验历史"查看

### 🛡 超级管理员

- **用户管理**：新增、删除、分配角色、冻结 / 解冻、重置密码（保护当前账号与最后一个超管）
- **日志审计**：登录、存证、审核、撤销、更正、导入、用户管理与链演示操作全量留痕
- **全部业务页面**：统计看板、存证管理、链信息、共识演示

---

## 🧱 技术栈

| 层次 | 技术选型 | 说明 |
| --- | --- | --- |
| 后端框架 | Spring Boot 3.3.5 | Spring MVC + Spring Data JPA |
| 运行时 | JDK 21（兼容 17） | `java.version=21` |
| 数据库 | MySQL 8.0 | `utf8mb4`，启动自动建库建表 + 演示数据 |
| 鉴权 | JWT（HS256）+ BCrypt | 无状态令牌，12 小时有效期 |
| 权限 | 自定义 `@RequireRole` + 拦截器 | 越权返回 **403**，未登录返回 **401** |
| 文件与凭证 | Apache POI / ZXing / OpenPDF | Excel 导入、二维码、PDF 凭证 |
| 前端框架 | Vue 3.5 + Vite 5 | `<script setup>` 组合式 API |
| 路由与状态 | Vue Router 4 + Pinia | 路由守卫按角色拦截 |
| UI 组件 | Element Plus 2.9 | 深度定制为液态玻璃风格 |
| 图表 | ECharts 5.5 | 折线 / 饼图 / 环形图 / 条形图 |
| HTTP | Axios | 统一拦截 401 / 403 与错误提示 |

---

## 🏗 系统架构

```mermaid
flowchart LR
    subgraph Client["浏览器端 Vue 3"]
        A["毕业生端<br/>存证申请 / 我的存证"]
        B["教务处端<br/>审核 / 管理 / 看板"]
        C["用人单位端<br/>公开校验 / 校验历史"]
        D["超管端<br/>用户 / 日志"]
    end

    subgraph Server["Spring Boot 3"]
        E["AuthInterceptor<br/>JWT + 角色校验"]
        F["CertService<br/>存证 / 审核 / 校验"]
        G["ChainService<br/>哈希 / 共识 / 完整性"]
        H["ImportService<br/>Excel 批量导入"]
        I["PdfQrService<br/>PDF / 二维码"]
    end

    DB[("MySQL 8<br/>cert_record / chain_block<br/>sys_user / verify_log / audit_log")]
    FS[["uploads/<br/>毕业证扫描件"]]

    A --> E
    B --> E
    C --> E
    D --> E
    E --> F
    E --> G
    E --> H
    E --> I
    F --> DB
    G --> DB
    H --> DB
    I --> FS
    F --> FS
    C -.无需登录.-> F
```

**请求链路**：浏览器 → Vite 代理（`/api`、`/uploads`）→ Spring Boot → `AuthInterceptor` 解析 JWT 并校验 `@RequireRole` → Controller → Service → JPA → MySQL。

---

## 🔗 区块链核心设计

### 1. 区块结构（五字段）

每条链上记录只包含五个字段，结构简单、可现场讲解：

| 字段 | 类型 | 说明 |
| --- | --- | --- |
| `index` | long | 区块高度，创世区块为 0 |
| `prevHash` | string(64) | 前一条区块的哈希，创世区块为 64 个 `0` |
| `timestamp` | long | 毫秒时间戳 |
| `data` | text | 业务数据 JSON（证书编号、姓名、学号、专业、学位、毕业时间、文件哈希、版本号、签发机构） |
| `hash` | string(64) | 当前区块哈希 |

### 2. 哈希规则

```
hash = SHA-256(index + prevHash + timestamp + data)
```

- 后一条的 `prevHash` **严格等于**前一条的 `hash`，形成链式结构；
- 任何字段改动都会导致重算哈希与存储哈希不一致，且后续所有区块的链接全部断裂。

### 3. 三节点共识（2/3 阈值）

存证写入前，三个模拟节点依次重算哈希并投票：

| 节点 | 角色 |
| --- | --- |
| 节点 A · 教务处 | 主节点，教务处存证服务器 |
| 节点 B · 校级联盟 | 共识节点，校级联盟链 |
| 节点 C · 学信节点 | 观察节点，学信网校验 |

- 至少 **2 票**通过才写入区块链，未达阈值直接拒绝写入并提示"三节点共识未达成"；
- 单节点故障不影响系统可用性，体现联盟链容错思想；
- 每次写入的投票明细（节点名、是否通过、耗时、消息）都会随区块持久化，可在详情与结果页回看。

### 4. 篡改检测与恢复

- **模拟篡改**：把指定区块 `data` 中的姓名改为"被篡改者"、学位追加"（伪造）"，但**不修改原 `hash`**，同时把原始数据备份到 `originalData` 字段；
- **校验完整性**：逐块重算哈希并与存储哈希比对，再校验 `prevHash` 链接关系，遇到第一个不一致立即返回断裂位置；
- **恢复**：将 `originalData` 还原回 `data` 并清空备份，链重新完整。

### 5. 校验判定逻辑

| 存证状态 / 情况 | 校验结论 |
| --- | --- |
| `approved` 且哈希一致、文件指纹一致、未过期 | ✅ 证书真实有效 |
| `pending` | ⚠️ 仍处于待审核，暂不能作为有效证明 |
| `rejected` | ❌ 已被教务处驳回（附原因） |
| `revoked` | ❌ 已被撤销（附原因） |
| 超过 `validUntil` | ⚠️ 已超过有效期，请以最新版本为准 |
| 重算哈希 ≠ 存储哈希 | ❌ 链上数据校验失败，记录可能已被篡改 |
| 上传文件哈希 ≠ 链上文件哈希 | ❌ 文件疑似被替换 |
| 查询不到记录 | ❓ 未找到存证记录 |

---

## 🚀 快速开始

### 1. 环境要求

| 组件 | 版本 |
| --- | --- |
| JDK | 17 或 21（本项目使用 21） |
| Maven | 3.8+ |
| MySQL | 8.0+ |
| Node.js | 18+（本项目使用 24） |

### 2. 数据库准备

系统启动时自动创建数据库与数据表并写入演示数据，只需保证 MySQL 已启动。如手动建库：

```sql
CREATE DATABASE IF NOT EXISTS gradcert_chain
  DEFAULT CHARACTER SET utf8mb4
  COLLATE utf8mb4_unicode_ci;
```

连接配置位于 `backend/src/main/resources/application.yml`，默认 `root / root / 3306`：

```yaml
spring:
  datasource:
    url: jdbc:mysql://localhost:3306/gradcert_chain?useUnicode=true&characterEncoding=utf8&serverTimezone=Asia/Shanghai&allowPublicKeyRetrieval=true&useSSL=false&createDatabaseIfNotExist=true
    username: root
    password: root
```

修改密码后无需额外操作，`ddl-auto=update` 会自动补齐表结构。

### 3. 启动后端（8080）

```bash
cd backend
mvn spring-boot:run
```

或打包后运行：

```bash
mvn clean package -DskipTests
java -jar target/gradcert-chain-1.0.0.jar
```

启动成功日志会打印初始化完成提示与全部演示账号。

### 4. 启动前端（5173）

```bash
cd frontend
npm install
npm run dev
```

浏览器访问 http://localhost:5173 。开发服务器已配置代理，`/api` 与 `/uploads` 自动转发到 `http://localhost:8080`。

生产构建：

```bash
npm run build      # 产物在 frontend/dist
```

将 `dist` 部署到 Nginx / Cloudflare Pages 等静态服务器，并把 `/api` 与 `/uploads` 反向代理到后端即可。

### 5. 演示账号（密码均为 `123456`）

| 角色 | 账号 | 姓名 / 说明 |
| --- | --- | --- |
| 毕业生 | `graduate` | 张明，2024010101 |
| 毕业生 | `graduate2` | 李思，2024010102 |
| 教务处管理员 | `admin` | 王雅文 |
| 用人单位 | `employer` | 刘洋（石家庄软通动力） |
| 超级管理员 | `superadmin` | 系统管理员 |

登录页提供"演示账号 · 一键填充"，点击角色卡片自动填入账号密码。

---

## 🗺 页面路由与接口对照

| 页面 | 路由 | 允许角色 | 主要后端接口 |
| --- | --- | --- | --- |
| 登录页 | `/login` | 公开 | `POST /api/auth/login` |
| 存证申请 | `/apply` | 毕业生 | `POST /api/certs/submit` |
| 我的存证 | `/my-certs` | 毕业生 | `GET /api/certs/mine`、`GET /api/certs/{id}` |
| 证书校验 | `/verify` | 公开 | `GET /api/public/verify`、`/verify/hash`、`POST /verify/file` |
| 校验结果 | `/verify/result` | 公开 | `GET /api/public/verify` |
| 链信息 | `/chain` | 全部登录角色 | `GET /api/chain/blocks`、`POST /api/chain/integrity`、`/tamper`、`/restore` |
| 哈希演示 | `/hash-demo` | 全部登录角色 | 浏览器 Web Crypto（无后端） |
| 审核中心 | `/review` | 教务处 | `GET /api/certs`、`POST /api/certs/{id}/review` |
| 存证管理 | `/manage` | 教务处 / 超管 | `GET /api/certs`、`POST /api/certs/import`、`/certs/{id}/revoke` |
| 统计看板 | `/dashboard` | 教务处 / 超管 | `GET /api/stats/dashboard` |
| 共识演示 | `/consensus` | 教务处 / 超管 | `POST /api/chain/consensus`、`GET /api/chain/consensus/latest` |
| 用户管理 | `/users` | 超管 | `GET/POST /api/users`、`/users/{id}/role`、`/freeze`、`/reset` |
| 日志审计 | `/logs` | 超管 | `GET /api/stats/logs` |
| 校验历史 | `/verify-history` | 全部登录角色 | `GET /api/certs/verify-logs` |
| 个人中心 | `/profile` | 全部登录角色 | `POST /api/auth/password` |
| 越权拦截 | `/403` | 公开 | — |

其余接口：`GET /api/certs/{id}/qrcode`（二维码 PNG）、`GET /api/certs/{id}/pdf`（PDF 凭证）、`GET /api/certs/import/template`（导入模板）、`GET /api/messages`、`POST /api/messages/{id}/read`。

---

## 🗄 数据表设计

| 表名 | 说明 | 关键字段 |
| --- | --- | --- |
| `sys_user` | 系统用户 | `username`、`password`(BCrypt)、`role`、`frozen`、`lastLoginAt` |
| `cert_record` | 存证记录 | `certNo`、`studentName`、`fileHash`、`status`、`version`、`prevVersionId`、`validUntil`、`blockIndex`、`chainHash` |
| `chain_block` | 区块 | `block_index`、`prevHash`、`block_timestamp`、`data`、`hash`、`originalData`、`consensus`、`certNo` |
| `verify_log` | 校验日志 | `certNo`、`method`、`result`、`verifier`、`ip`、`summary` |
| `audit_log` | 操作审计 | `username`、`role`、`action`、`target`、`detail`、`ip` |
| `sys_message` | 站内消息 | `userId`、`title`、`content`、`type`、`isRead`、`certId` |

`cert_record.status` 状态机：

```
pending（待审核） ──通过──> approved（已生效） ──撤销──> revoked（已撤销）
       └──驳回──> rejected（已驳回）
更正：任意状态 ──> 生成新记录 Vn+1（pending），旧版本保留
```

---

## 🔐 权限与安全设计

| 层面 | 措施 |
| --- | --- |
| 密码存储 | BCrypt 加盐哈希，数据库不存明文 |
| 身份认证 | JWT（HS256，12 小时过期），请求头 `Authorization: Bearer <token>` |
| 接口鉴权 | `AuthInterceptor` 解析令牌 + `@RequireRole` 角色白名单；越权 **403**、未登录 **401** |
| 前端守卫 | 路由 `meta.roles` 校验，地址栏越权跳转 `/403` 并展示被拦截的地址 |
| 数据越权 | 存证详情接口校验"本人或教务处/超管"，他人记录返回 403 |
| 文件安全 | 上传文件 UUID 重命名、类型与大小限制（20MB）、仅静态目录可读 |
| 操作留痕 | 登录、存证、审核、撤销、更正、导入、用户管理、链演示全部写入 `audit_log` |
| 校验留痕 | 每一次校验（含匿名）写入 `verify_log`，记录方式、结果、操作人与 IP |

---

## 🎬 现场演示脚本

按以下 8 步即可完整覆盖考核演示要求：

1. **角色差异与越权拦截**：依次用毕业生 / 教务处 / 用人单位登录展示菜单差异；毕业生在地址栏访问 `/users`，演示 403 拦截页。
2. **提交存证**：毕业生进入"存证申请"，填写信息并上传扫描件，提交后展示区块高度、记录编号与文件哈希。
3. **审核与通知**：切到教务处"审核中心"点击通过；回到毕业生"我的存证"查看状态变为"已生效"，打开消息中心查看通知。
4. **四种校验**：公开校验页按编号校验；再用"文件校验"上传同一文件，展示真伪结论与链上证据。
5. **链与防篡改**：进入"链信息"展示 `prevHash` 与 `hash` 衔接 → 点击"校验链完整性"显示"链完整" → 选择区块 #1"模拟篡改" → 再次校验显示"第 1 条断裂" → 点击"恢复数据"后重新校验通过。
6. **共识演示**：进入"共识演示"点击开始，展示三个节点依次验证、2/3 通过后达成共识。
7. **扩展功能**：展示二维码与 PDF 凭证、Excel 批量导入（成功与失败原因）、证书更正（版本升级且旧版本保留）、统计看板到期提醒。
8. **超级管理员**：展示用户管理（新增 / 分配角色 / 冻结）、日志审计与统计看板。

---

## 📁 目录结构

```
gradcert-chain/
├─ backend/                          # Spring Boot 后端
│  ├─ pom.xml
│  ├─ src/main/resources/application.yml
│  ├─ src/main/java/com/gradcert/
│  │  ├─ GradCertApplication.java
│  │  ├─ config/      WebConfig（CORS / 静态资源 / BCrypt）
│  │  ├─ security/    JwtUtil、AuthInterceptor、@RequireRole、Ctx
│  │  ├─ model/       User、CertRecord、ChainBlock、Message、VerifyLog、AuditLog
│  │  ├─ repo/        6 个 JPA 仓储
│  │  ├─ service/     ChainService、CertService、ImportService、PdfQrService、SeedRunner
│  │  ├─ web/         Auth / Cert / Public / Chain / User / Stats / Message 控制器
│  │  └─ common/      ApiException、GlobalExceptionHandler
│  └─ uploads/                        # 毕业证扫描件（.gitignore 已忽略）
├─ frontend/                          # Vue 3 前端
│  └─ src/
│     ├─ layout/AppLayout.vue         # 侧边栏 + 顶栏 + 消息抽屉
│     ├─ views/                       # 15 个业务页面
│     ├─ components/                  # ChartBox、CertDetailDialog
│     ├─ router/index.js              # 路由与角色守卫
│     ├─ stores/auth.js               # 登录状态（Pinia）
│     ├─ api/http.js · download.js    # Axios 封装与文件下载
│     ├─ utils/format.js              # 格式化、复制、SHA-256、状态映射
│     └─ styles/main.css              # 液态玻璃设计系统
├─ docs/screenshots/                  # README 截图
├─ 使用说明书-毕业证存证与校验系统.docx    # 33 页操作手册（按角色分章）
└─ README.md
```

---

## 📄 相关文档

- 📘 **使用说明书**：`使用说明书-毕业证存证与校验系统.docx`（33 页，按四类角色分章，含 22 张操作截图与现场演示脚本）
- 🖼 **界面截图**：`docs/screenshots/`

---

## ❓ 常见问题

### Q1. 后端启动报 "Access denied for user 'root'@'localhost'"

修改 `backend/src/main/resources/application.yml` 中的 `spring.datasource.password` 为本机 MySQL 密码。

### Q2. 端口 8080 / 5173 被占用

后端改 `application.yml` 的 `server.port`；前端改 `vite.config.js` 的 `server.port`，并同步修改 `vite.config.js` 中 `/api` 代理的 `target`。

### Q3. 上传的图片显示 404

确认后端工作目录为 `backend`（`uploads/` 相对于启动目录）。本项目的 `WebConfig` 已注册 `/uploads/**` 静态映射并自动创建目录。

### Q4. 导出的 PDF 中文显示为方块

`PdfQrService` 会依次尝试 `simhei.ttf`、`Deng.ttf`、`msyh.ttc`、`simsun.ttc`（Windows 系统自带）。Linux 部署请把任意中文字体放到对应路径或修改候选路径。

### Q5. 前端刷新后 404（生产环境）

项目使用 history 路由，Nginx 需配置 `try_files $uri $uri/ /index.html;`。

### Q6. 想重置演示数据

删除数据库 `gradcert_chain` 后重启后端，`SeedRunner` 会重新建表并写入演示账号与示例存证。

---

## 📌 说明

- 本项目为《区块链应用设计与开发》课程期末项目考核作品，区块链为**本地单链模拟实现**（MySQL 持久化 + 自实现哈希链），并非接入真实公链；
- "三节点共识"为**模拟投票**，用于演示 2/3 阈值容错思想，不涉及真实 P2P 网络与共识算法实现；
- 示例毕业证图片由程序自动生成，仅用于演示文件哈希校验，不含任何真实个人信息。
