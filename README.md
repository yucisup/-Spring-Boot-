# 基于 Spring Boot 的康复治疗计划与居家训练打卡系统

康复训练依从性差、居家训练无指导、疗程效果难以评估是本课题要解决的核心痛点。本系统围绕 **评估 → 计划 → 训练打卡 → 复评调整** 的完整康复闭环，实现康复评估量表录入与功能评分、治疗计划制定与排期、居家训练视频跟练与打卡及疼痛反馈、阶段复评与计划调整及预警，以及训练依从率、功能改善幅度与治疗师工作量等统计分析。

## 技术栈

| 层 | 技术 |
| --- | --- |
| 后端 | Spring Boot 3.2 / JDK 17 / MyBatis-Plus / MySQL 8.0 / JWT / Spring Security(密码) / Lombok |
| 前端 | Vue 3 + Vite + Pinia + Vue Router + Element Plus + ECharts + Axios |
| 移动端 | 微信小程序（原生） |
| 存储 | 本地文件系统（视频）+ 签名 URL 鉴权（可扩展 MinIO/OSS） |

## 功能清单

1. **康复评估量表录入与功能评分**：量表动态配置（Barthel / FMA / Berg / MMT / VAS），服务端依据条目选项自动计算总分。
2. **治疗计划制定与排期**：计划模板一键套用，动作 + 器械 + 频次/组次/时长明细，按频次自动生成每日排期。
3. **居家训练视频跟练、打卡与疼痛反馈**：视频上传存储与播放鉴权，小程序视频跟练 + 打卡 + VAS 疼痛反馈。
4. **跟练动作患者自助维护 + 治疗师双端维护计划**：患者在小程序「计划详情」页可从动作库自选跟练动作、调整组次/时长/备注、删除自己添加的动作；治疗师（管理员）在管理端与小程序内均可修改计划的名称/阶段/频次/起止日期/状态、重新生成排期与增删改任意跟练动作。小程序内治疗师可通过顶部「当前患者」切换名下患者；明细以「治疗师制定 / 患者自选」标签区分来源，患者对治疗师制定的内容只读，全部操作写入计划调整记录留痕。
5. **阶段复评、计划调整与预警**：复评自动计算功能改善幅度，支持计划调整，疼痛/依从/退步/逾期多维预警。
6. **统计分析**：训练依从率、功能改善幅度、治疗师工作量、疼痛趋势。
7. **医患在线咨询**：患者与责任治疗师（及管理员）一对一会话，管理端与小程序双端聊天，支持未读提示与已读回执，服务端按角色做数据权限隔离。
8. **训练日历**：小程序按月展示训练打卡日历，标记每日完成/部分完成/待训练/逾期状态，叠加疼痛反馈标记与月度完成小结。
9. **微信订阅消息训练提醒**：小程序 `wx.login` 绑定 openid + `wx.requestSubscribeMessage` 申请授权，后端定时扫描今日待训练任务并推送提醒；未配置小程序 appid/secret/模板ID 时退化为日志演示模式，不影响其他功能。
10. **阶段康复目标**：治疗师在计划详情填写目标内容和目标日期，患者在计划详情查看。治疗师提交复评时可记录达成结果，每条目标保留创建时的计划阶段。

## 目录结构

```
健身治疗/
├── backend/            Spring Boot 后端
│   ├── src/main/java/com/rehab/
│   ├── src/main/resources/db/   01_schema.sql + 02_data.sql
│   └── src/test/java/           测试用例
├── frontend/           Vue 3 前端（管理端 + 患者端）
├── miniprogram/        微信小程序（患者端打卡）
└── docs/               需求/设计/接口/测试/部署文档
```

## 快速启动

### 1. 数据库（二选一）

**方式 A：本机 MySQL 8.0**

```bash
mysql -uroot -p < backend/src/main/resources/db/01_schema.sql
mysql -uroot -p < backend/src/main/resources/db/02_data.sql
```

> **已有旧库升级**：若数据库是按旧版 `01_schema.sql` 建好的（`plan_detail` 尚无 `source` 字段），需再执行一次升级脚本，无需清库：
>
> ```bash
> mysql -uroot -p < backend/src/main/resources/db/03_upgrade_plan_detail_self.sql
> ```
>
> 脚本可重复执行，自动为 `plan_detail` 补充 `source`/`created_by`/`created_at` 字段并把存量明细归为「治疗师制定」。
>
> **新增医患消息表升级**：若已按旧版建库，还需执行一次新增消息表脚本：
>
> ```bash
> mysql -uroot -p < backend/src/main/resources/db/04_upgrade_message.sql
> ```
>
> **新增微信订阅消息字段升级**：若已按旧版建库，执行一次给 `sys_user` 加 `openid` 的脚本：
>
> ```bash
> mysql -uroot -p < backend/src/main/resources/db/05_upgrade_wechat_remind.sql
> ```
>
> **新增阶段康复目标**：已有数据库可执行以下脚本新增目标表。
>
> ```bash
> mysql -uroot -p < backend/src/main/resources/db/06_upgrade_plan_goal.sql
> ```

**方式 B：Docker 启动 MySQL（推荐，免安装）**

```bash
docker compose up -d
# 首次启动会自动建库建表 + 导入数据（见根目录 docker-compose.yml）
```

### 2. 后端

```bash
cd backend
# 修改 src/main/resources/application.yml 中数据源账号密码
mvn spring-boot:run
# 默认 http://localhost:8080
```

### 3. 前端

```bash
cd frontend
npm install
npm run dev
# http://localhost:5173
```

### 4. 小程序

用微信开发者工具导入 `miniprogram/` 目录，修改 `utils/config.js` 中 `BASE_URL` 为后端地址。

> **订阅消息提醒配置**（可选，不配置则仅日志演示）：
> 1. 后端 `application.yml` 的 `rehab.wechat` 填入真实 `app-id` / `secret` / `template-id` 并置 `enabled: true`；
> 2. 小程序 `utils/config.js` 的 `REMIND_TEMPLATE_ID` 填同一模板 ID；
> 3. 模板字段需与 `WechatService.sendReminder` 中的 `thing1/time2/thing3` 一致。

## 默认账号

| 账号 | 密码 | 角色 |
| --- | --- | --- |
| admin | 123456 | 管理员 |
| therapist01 / therapist02 | 123456 | 治疗师 |
| patient01 / patient02 | 123456 | 患者 |

## 文档

- [需求与系统设计](docs/系统设计文档.md)
- [API 接口文档](docs/API接口文档.md)
- [测试用例](docs/测试用例.md)
- [部署文档](docs/部署文档.md)
