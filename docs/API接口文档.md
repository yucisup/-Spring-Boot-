# API 接口文档

> 前端 Vue 3 与小程序均以此文档为准对接后端。基础路径 `/api`。
> 统一响应结构 `Result<T>`：`{ "code": 200, "message": "ok", "data": ... }`
> 分页结构 `PageResult<T>`：`{ "total": 100, "records": [...] }`

## 认证约定

- 登录后返回 `token`（JWT），后续请求在请求头携带：`Authorization: Bearer <token>`。
- 角色：`PATIENT` / `THERAPIST` / `ADMIN`。
- 患者默认只能访问本人数据；治疗师访问名下患者；管理员全部。

## 1. 认证模块

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| POST | `/api/auth/login` | 登录，body `{username, password}` |
| POST | `/api/auth/register` | 患者自助注册，body `{username, password, realName, phone, gender}` |
| GET | `/api/auth/me` | 当前登录用户信息 |

登录成功 data：`{ "token": "...", "user": { id, username, realName, phone, role, gender, avatar } }`

## 2. 用户与患者

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/api/users?role=&keyword=&page=&size=` | 用户分页 |
| GET | `/api/users/{id}` | 用户详情 |
| POST | `/api/users` | 新增用户（管理员） |
| PUT | `/api/users/{id}` | 修改用户 |
| GET | `/api/patients` | 患者列表（治疗师返回名下） |
| GET | `/api/patients/{id}` | 患者档案详情（含用户信息、责任治疗师） |
| POST | `/api/patients` | 建档 body `{userId, therapistId, age, diagnosis, medicalHistory, emergencyContact}` |
| PUT | `/api/patients/{id}` | 更新档案 |

## 3. 量表与评估（核心：评分计算）

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/api/scales` | 量表列表 |
| GET | `/api/scales/{id}` | 量表详情（含 items，含 options JSON） |
| POST | `/api/scales` | 新增量表（管理员） |
| PUT | `/api/scales/{id}` | 修改量表 |
| DELETE | `/api/scales/{id}` | 删除量表 |
| POST | `/api/assessments/calculate` | 试算/预览评分，body `{scaleId, answers:[{itemId, selectedScore}]}` → data `{totalScore, itemScores:[...]}` |
| POST | `/api/assessments` | 提交评估，body `{patientId, scaleId, therapistId, stage, note, answers:[{itemId, selectedScore}]}`，服务端计算 totalScore |
| GET | `/api/assessments?patientId=&scaleId=` | 评估记录列表 |
| GET | `/api/assessments/{id}` | 评估详情 |

评分规则：`totalScore = Σ(item.selectedScore × weight)`，服务端按 `assessment_item.options` 校验取值并累加。

## 4. 计划模板

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/api/templates` | 模板列表 |
| GET | `/api/templates/{id}` | 模板详情 |
| POST | `/api/templates` | 新增模板 body `{name, category, description, content}` |
| PUT | `/api/templates/{id}` | 修改模板 |
| DELETE | `/api/templates/{id}` | 删除模板 |

## 5. 治疗计划与排期

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| POST | `/api/plans` | 创建计划 body `{patientId, therapistId, templateId?, name, stage, startDate, endDate, frequencyPerWeek, remark, details:[{actionId, equipmentId, sets, reps, durationMin, holdSeconds, sortOrder}]}`（templateId 传入时自动复制模板明细）；**仅 ADMIN / THERAPIST 可调用**，治疗师未传 `therapistId` 时自动挂到本人名下 |
| GET | `/api/plans?patientId=&therapistId=` | 计划列表；治疗师未传 `therapistId` 时默认只返回本人负责的计划。返回体含 `patientName`、`therapistName` |
| GET | `/api/plans/{id}` | 计划详情（含 details、关联动作/器械、患者/治疗师姓名、每项明细的 `editable`） |
| PUT | `/api/plans/{id}` | 修改计划本体 `{name?, stage?, startDate?, endDate?, frequencyPerWeek?, remark?, details?}`（字段为 null 表示保持原值）；**仅 ADMIN / 责任治疗师** |
| PUT | `/api/plans/{id}/status` | 变更状态 body `{status}`；**仅 ADMIN / 责任治疗师** |
| POST | `/api/plans/{id}/schedule` | 按频次生成排期 body `{startDate, endDate}`；**仅 ADMIN / 责任治疗师** |
| GET | `/api/plans/{id}/details` | 计划跟练动作列表（含 `source` 来源、`editable` 当前用户是否可维护） |
| POST | `/api/plans/{id}/details` | 新增跟练动作 body `{actionId, equipmentId?, sets, reps, durationMin, holdSeconds, sortOrder?, remark?, syncSchedule?}`；患者角色调用时 `source` 自动记为 `PATIENT` |
| PUT | `/api/plans/{id}/details/{detailId}` | 修改跟练动作（字段为 null 表示保持原值） |
| DELETE | `/api/plans/{id}/details/{detailId}` | 删除跟练动作，同时清理该动作尚未完成的排期 |
| GET | `/api/schedules?patientId=&date=&status=` | 排期列表（小程序今日任务用） |
| GET | `/api/schedules/calendar?patientId=&year=&month=` | 训练日历：聚合某患者某月每日排期状态与疼痛评分，data `[{date:"YYYY-MM-DD", total, done, pending, overdue, skipped, painMax?}]` |
| PUT | `/api/schedules/{id}/status` | 排期状态 body `{status}` |

### 5.1 计划维护权限矩阵

「计划本体」指名称、阶段、每周频次、起止日期、备注、状态与排期；「跟练动作」指 `plan_detail` 明细。

| 角色 | 查看计划 | 新建计划 | 改计划本体 / 状态 / 排期 | 增删改跟练动作 |
| --- | --- | --- | --- | --- |
| ADMIN | 全部 | ✅ | ✅ | ✅ 全部动作 |
| THERAPIST | 本人负责的计划、本人名下患者的计划 | ✅ | ✅ 仅本人负责的计划 | ✅ 全部动作 |
| PATIENT | 本人计划 | ❌ `403 患者账号无法新建计划, 请联系治疗师` | ❌ `403 计划内容由治疗师维护, 如需调整请联系治疗师` | 仅本人 `ACTIVE`/`ADJUSTED` 计划，且仅 `source=PATIENT`（自己添加）的动作 |

> 治疗师改动计划后，排期与打卡按 `plan_detail_id` / 计划频次动态读取，管理端与小程序刷新即同步；改动频次或起止日期后需重新调用「生成排期」按新日期重排。

### 5.2 跟练动作（计划明细）自助维护说明

- **权限矩阵**

  | 角色 | 查看 | 新增 | 修改 / 删除 |
  | --- | --- | --- | --- |
  | ADMIN | 全部计划 | 全部计划 | 全部动作 |
  | THERAPIST | 本人负责的计划、本人名下患者的计划 | 同上 | 同上 |
  | PATIENT | 本人计划 | 本人 `ACTIVE`/`ADJUSTED` 计划 | 仅 `source=PATIENT`（自己添加）的动作 |

  患者对治疗师制定的动作执行修改/删除时返回 `403 该动作由治疗师制定, 请联系治疗师调整`。

- **数据来源标记**：`plan_detail.source` 取值 `THERAPIST`（治疗师制定）/ `PATIENT`（患者自助添加），`created_by` 记录添加人。

- **排期联动**：修改动作的组次/时长后，排期与打卡展示的数值实时同步（排期按 `plan_detail_id` 动态读取明细）；新增动作时若计划已生成过排期，会按计划频次自动补齐今天之后剩余训练日的排期；删除动作时同步清理该动作尚未完成的排期，历史打卡记录保留。

- **留痕**：以上三类操作都会写入 `plan_adjustment`（原因形如「患者自助添加跟练动作：肩关节前屈」），管理端计划详情页的「调整记录」可同步查看。


## 6. 动作与器械

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/api/actions` | 动作列表 |
| POST | `/api/actions` | 新增动作 |
| PUT | `/api/actions/{id}` | 修改动作 |
| DELETE | `/api/actions/{id}` | 删除动作 |
| GET | `/api/equipment` | 器械列表 |
| POST | `/api/equipment` | 新增器械 |
| PUT | `/api/equipment/{id}` | 修改器械 |
| DELETE | `/api/equipment/{id}` | 删除器械 |

## 7. 训练打卡与疼痛反馈

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| POST | `/api/checkins` | 打卡 body `{scheduleId, planDetailId, patientId, actionId, durationMin, completion, painLevel, painLocation, painType, note}`；painLevel>0 时自动写疼痛反馈并触发预警 |
| GET | `/api/checkins?patientId=&actionId=&start=&end=` | 打卡记录 |
| GET | `/api/checkins/{id}` | 打卡详情 |
| GET | `/api/pain-feedback?patientId=` | 疼痛反馈列表（趋势图用） |

## 8. 视频存储与播放鉴权

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| POST | `/api/videos` | 上传视频（multipart `file` + `title`），存本地 `uploads/video/` |
| GET | `/api/videos` | 视频列表 |
| GET | `/api/videos/{id}` | 视频元信息 |
| GET | `/api/videos/{id}/play` | 获取播放地址；PRIVATE 视频校验 token 后返回带签名时效 URL，PUBLIC 直接返回 |
| DELETE | `/api/videos/{id}` | 删除视频 |

鉴权说明：PRIVATE 视频播放链接带 `expires` 与 `sign` 参数，服务端校验 HMAC 签名与时效，校验通过才放行文件流；过期/篡改返回 403。

## 9. 复评、计划调整与预警

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| POST | `/api/reassessments` | 提交复评 body `{patientId, planId, scaleId, therapistId, answers:[...], conclusion}`，服务端计算总分并对比上次产生改善幅度 |
| GET | `/api/reassessments?patientId=` | 复评记录 |
| POST | `/api/adjustments` | 计划调整 body `{planId, patientId, therapistId, reason, adjustContent}`，可同时更新计划状态为 ADJUSTED |
| GET | `/api/adjustments?planId=` | 调整记录 |
| GET | `/api/alerts?patientId=&isRead=` | 预警列表 |
| PUT | `/api/alerts/{id}/read` | 标记已读 |

预警规则（服务端触发）：单次疼痛 VAS≥4 → HIGH；复评总分较上次下降 → SCORE_DECLINE；周依从率<80% → COMPLIANCE；排期逾期未打卡 → OVERDUE。

## 10. 统计

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/api/stats/overview` | 概览（患者数/治疗师数/本周打卡数/待处理预警数） |
| GET | `/api/stats/compliance?patientId=&start=&end=` | 训练依从率 = 已完成排期数 / 应完成排期数 |
| GET | `/api/stats/improvement?patientId=&scaleId=` | 功能改善幅度 = 最新得分 - 初评得分（按量表） |
| GET | `/api/stats/therapist-workload?therapistId=&start=&end=` | 治疗师工作量 = 名下患者数、计划数、复评数、打卡数 |
| GET | `/api/stats/pain-trend?patientId=` | 疼痛评分趋势（疼痛反馈按时间） |

## 11. 医患在线咨询

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| GET | `/api/messages/summary` | 会话列表，data `[{patientId, patientName, therapistId, therapistName, lastContent, lastTime, unreadCount}]`；患者仅本人一条，治疗师按名下患者，管理员全部 |
| GET | `/api/messages?patientId=` | 某患者会话的完整消息（升序，含 `senderName`/`patientName`） |
| POST | `/api/messages` | 发送消息 body `{patientId, content}`；`senderId`/`senderRole` 由服务端按登录态写入 |
| PUT | `/api/messages/{patientId}/read` | 将该会话中对方发来的消息标记为已读 |

数据权限：患者仅本人、治疗师仅名下患者、管理员全部；越权访问返回 `403 无权访问该患者数据`。

## 12. 微信订阅消息

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| POST | `/api/wechat/bind` | 小程序 `wx.login` 后绑定 openid，body `{code}`，服务端 `jscode2session` 换取 openid 写入当前用户 `sys_user.openid` |

> 训练提醒由后端 `ReminderScheduler` 定时触发（`rehab.wechat.remind-cron`，默认每天 08:00），无需前端调用；`rehab.wechat.enabled=false` 时仅打印日志。
