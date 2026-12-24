-- =====================================================================
-- 康复治疗计划与居家训练打卡系统  数据库设计 (MySQL 8.0)
-- 字符集: utf8mb4  引擎: InnoDB
-- 命名规范: 表名小写下划线, 主键 id BIGINT 自增, 时间 created_at/updated_at
-- =====================================================================
CREATE DATABASE IF NOT EXISTS `rehab` DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;
USE `rehab`;

SET FOREIGN_KEY_CHECKS = 0;
DROP TABLE IF EXISTS `message`;
DROP TABLE IF EXISTS `alert`;
DROP TABLE IF EXISTS `plan_adjustment`;
DROP TABLE IF EXISTS `plan_goal`;
DROP TABLE IF EXISTS `reassessment_record`;
DROP TABLE IF EXISTS `pain_feedback`;
DROP TABLE IF EXISTS `training_check_in`;
DROP TABLE IF EXISTS `training_schedule`;
DROP TABLE IF EXISTS `plan_detail`;
DROP TABLE IF EXISTS `treatment_plan`;
DROP TABLE IF EXISTS `plan_template`;
DROP TABLE IF EXISTS `assessment_record`;
DROP TABLE IF EXISTS `assessment_item`;
DROP TABLE IF EXISTS `assessment_scale`;
DROP TABLE IF EXISTS `video`;
DROP TABLE IF EXISTS `exercise_action`;
DROP TABLE IF EXISTS `equipment`;
DROP TABLE IF EXISTS `patient`;
DROP TABLE IF EXISTS `sys_user`;
SET FOREIGN_KEY_CHECKS = 1;

-- ---------------------------------------------------------------------
-- 1. 用户表 (患者 / 治疗师 / 管理员 统一认证)
-- ---------------------------------------------------------------------
CREATE TABLE `sys_user` (
  `id`         BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
  `username`   VARCHAR(50)  NOT NULL COMMENT '登录名',
  `password`   VARCHAR(100) NOT NULL COMMENT 'BCrypt 加密密码',
  `real_name`  VARCHAR(50)  DEFAULT NULL COMMENT '真实姓名',
  `phone`      VARCHAR(20)  DEFAULT NULL COMMENT '手机号',
  `role`       VARCHAR(20)  NOT NULL DEFAULT 'PATIENT' COMMENT 'PATIENT/THERAPIST/ADMIN',
  `gender`     TINYINT      DEFAULT 0 COMMENT '0女 1男',
  `avatar`     VARCHAR(255) DEFAULT NULL COMMENT '头像地址',
  `openid`     VARCHAR(64)  DEFAULT NULL COMMENT '微信 openid(订阅消息用)',
  `status`     TINYINT      DEFAULT 1 COMMENT '1启用 0禁用',
  `created_at` DATETIME     DEFAULT CURRENT_TIMESTAMP,
  `updated_at` DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_username` (`username`),
  KEY `idx_role` (`role`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统用户';

-- ---------------------------------------------------------------------
-- 2. 患者档案 (1:1 关联用户, 归属治疗师)
-- ---------------------------------------------------------------------
CREATE TABLE `patient` (
  `id`                BIGINT       NOT NULL AUTO_INCREMENT,
  `user_id`           BIGINT       NOT NULL COMMENT '关联 sys_user.id',
  `therapist_id`      BIGINT       DEFAULT NULL COMMENT '责任治疗师 sys_user.id',
  `age`               INT          DEFAULT NULL COMMENT '年龄',
  `diagnosis`         VARCHAR(500) DEFAULT NULL COMMENT '临床诊断',
  `medical_history`   VARCHAR(1000) DEFAULT NULL COMMENT '既往病史/手术史',
  `emergency_contact` VARCHAR(100) DEFAULT NULL COMMENT '紧急联系人',
  `created_at`        DATETIME     DEFAULT CURRENT_TIMESTAMP,
  `updated_at`        DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_user` (`user_id`),
  KEY `idx_therapist` (`therapist_id`),
  CONSTRAINT `fk_patient_user` FOREIGN KEY (`user_id`) REFERENCES `sys_user` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='患者档案';

-- ---------------------------------------------------------------------
-- 3. 器械
-- ---------------------------------------------------------------------
CREATE TABLE `equipment` (
  `id`          BIGINT       NOT NULL AUTO_INCREMENT,
  `name`        VARCHAR(100) NOT NULL COMMENT '器械名称',
  `type`        VARCHAR(50)  DEFAULT NULL COMMENT '类型(弹力带/哑铃/平衡垫/固定单车等)',
  `description` VARCHAR(500) DEFAULT NULL,
  `status`      TINYINT      DEFAULT 1,
  `created_at`  DATETIME     DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='训练器械';

-- ---------------------------------------------------------------------
-- 4. 视频
-- ---------------------------------------------------------------------
CREATE TABLE `video` (
  `id`          BIGINT       NOT NULL AUTO_INCREMENT,
  `title`       VARCHAR(200) NOT NULL COMMENT '视频标题',
  `url`         VARCHAR(500) NOT NULL COMMENT '存储相对路径',
  `cover_url`   VARCHAR(500) DEFAULT NULL COMMENT '封面图',
  `duration`    INT          DEFAULT 0 COMMENT '时长(秒)',
  `size`        BIGINT       DEFAULT 0 COMMENT '大小(字节)',
  `mime_type`   VARCHAR(100) DEFAULT NULL,
  `uploader_id` BIGINT       DEFAULT NULL COMMENT '上传者',
  `auth_type`   VARCHAR(20)  DEFAULT 'PRIVATE' COMMENT 'PUBLIC公开/PRIVATE需鉴权',
  `status`      TINYINT      DEFAULT 1,
  `created_at`  DATETIME     DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_auth` (`auth_type`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='训练视频';

-- ---------------------------------------------------------------------
-- 5. 训练动作
-- ---------------------------------------------------------------------
CREATE TABLE `exercise_action` (
  `id`           BIGINT       NOT NULL AUTO_INCREMENT,
  `name`         VARCHAR(100) NOT NULL COMMENT '动作名称',
  `description`  VARCHAR(500) DEFAULT NULL COMMENT '动作要领',
  `body_part`    VARCHAR(50)  DEFAULT NULL COMMENT '训练部位',
  `difficulty`   INT          DEFAULT 1 COMMENT '难度 1-5',
  `duration_min` INT          DEFAULT 0 COMMENT '建议时长(分钟)',
  `equipment_id` BIGINT       DEFAULT NULL COMMENT '所需器械',
  `video_id`     BIGINT       DEFAULT NULL COMMENT '演示视频',
  `cover_url`    VARCHAR(500) DEFAULT NULL,
  `status`       TINYINT      DEFAULT 1,
  `created_at`   DATETIME     DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_equipment` (`equipment_id`),
  KEY `idx_video` (`video_id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='训练动作库';

-- ---------------------------------------------------------------------
-- 6. 评估量表
-- ---------------------------------------------------------------------
CREATE TABLE `assessment_scale` (
  `id`          BIGINT       NOT NULL AUTO_INCREMENT,
  `code`        VARCHAR(50)  NOT NULL COMMENT '量表编码(如 BARTHEL)',
  `name`        VARCHAR(100) NOT NULL COMMENT '量表名称',
  `category`    VARCHAR(50)  DEFAULT NULL COMMENT '分类(ADL/运动功能/疼痛/平衡/肌力)',
  `description` VARCHAR(500) DEFAULT NULL,
  `max_score`   INT          DEFAULT 100 COMMENT '满分',
  `status`      TINYINT      DEFAULT 1,
  `created_at`  DATETIME     DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_code` (`code`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='评估量表定义';

-- ---------------------------------------------------------------------
-- 7. 量表条目 (评分规则)
--    options 为 JSON 文本: [{"label":"完全独立","score":15}, ...]
--    item_type: SINGLE 单选计分 / MULTI 多选计分 / TEXT 主观描述(不计分)
-- ---------------------------------------------------------------------
CREATE TABLE `assessment_item` (
  `id`           BIGINT       NOT NULL AUTO_INCREMENT,
  `scale_id`     BIGINT       NOT NULL COMMENT '所属量表',
  `item_name`    VARCHAR(200) NOT NULL COMMENT '条目名称',
  `item_type`    VARCHAR(20)  DEFAULT 'SINGLE' COMMENT 'SINGLE/MULTI/TEXT',
  `options`      TEXT         DEFAULT NULL COMMENT '选项 JSON',
  `score_weight` DECIMAL(6,2) DEFAULT 1.00 COMMENT '计分权重',
  `sort_order`   INT          DEFAULT 0,
  `required`     TINYINT      DEFAULT 1,
  PRIMARY KEY (`id`),
  KEY `idx_scale` (`scale_id`),
  CONSTRAINT `fk_item_scale` FOREIGN KEY (`scale_id`) REFERENCES `assessment_scale` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='量表条目';

-- ---------------------------------------------------------------------
-- 8. 评估记录 (患者历次评估, score_detail 为 JSON)
-- ---------------------------------------------------------------------
CREATE TABLE `assessment_record` (
  `id`           BIGINT       NOT NULL AUTO_INCREMENT,
  `patient_id`   BIGINT       NOT NULL,
  `scale_id`     BIGINT       NOT NULL,
  `therapist_id` BIGINT       DEFAULT NULL,
  `total_score`  DECIMAL(8,2) DEFAULT 0 COMMENT '总分',
  `score_detail` TEXT         DEFAULT NULL COMMENT '逐条得分 JSON',
  `note`         VARCHAR(500) DEFAULT NULL,
  `stage`        VARCHAR(20)  DEFAULT 'INITIAL' COMMENT 'INITIAL初评/REASSESS复评',
  `assess_date`  DATETIME     DEFAULT CURRENT_TIMESTAMP,
  `created_at`   DATETIME     DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_patient` (`patient_id`),
  KEY `idx_scale` (`scale_id`),
  CONSTRAINT `fk_record_patient` FOREIGN KEY (`patient_id`) REFERENCES `patient` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_record_scale` FOREIGN KEY (`scale_id`) REFERENCES `assessment_scale` (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='评估记录';

-- ---------------------------------------------------------------------
-- 9. 计划模板 (content 为 JSON 动作清单)
-- ---------------------------------------------------------------------
CREATE TABLE `plan_template` (
  `id`          BIGINT       NOT NULL AUTO_INCREMENT,
  `name`        VARCHAR(100) NOT NULL COMMENT '模板名称',
  `category`    VARCHAR(50)  DEFAULT NULL COMMENT '适用病种/部位',
  `description` VARCHAR(500) DEFAULT NULL,
  `content`     TEXT         DEFAULT NULL COMMENT '动作明细 JSON',
  `status`      TINYINT      DEFAULT 1,
  `created_by`  BIGINT       DEFAULT NULL,
  `created_at`  DATETIME     DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='计划模板';

-- ---------------------------------------------------------------------
-- 10. 治疗计划
-- ---------------------------------------------------------------------
CREATE TABLE `treatment_plan` (
  `id`                BIGINT       NOT NULL AUTO_INCREMENT,
  `patient_id`        BIGINT       NOT NULL,
  `therapist_id`      BIGINT       DEFAULT NULL,
  `template_id`       BIGINT       DEFAULT NULL COMMENT '来源模板',
  `name`              VARCHAR(100) NOT NULL COMMENT '计划名称',
  `stage`             INT          DEFAULT 1 COMMENT '治疗阶段 1..N',
  `start_date`        DATE         DEFAULT NULL,
  `end_date`          DATE         DEFAULT NULL,
  `frequency_per_week` INT         DEFAULT 5 COMMENT '每周训练频次',
  `remark`            VARCHAR(500) DEFAULT NULL,
  `status`            VARCHAR(20)  DEFAULT 'ACTIVE' COMMENT 'ACTIVE/COMPLETED/ADJUSTED/CANCELED',
  `created_at`        DATETIME     DEFAULT CURRENT_TIMESTAMP,
  `updated_at`        DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_patient` (`patient_id`),
  KEY `idx_therapist` (`therapist_id`),
  KEY `idx_status` (`status`),
  CONSTRAINT `fk_plan_patient` FOREIGN KEY (`patient_id`) REFERENCES `patient` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='治疗计划';

-- ---------------------------------------------------------------------
-- 11. 计划明细 (动作 + 器械 + 频次/组次)
-- ---------------------------------------------------------------------
CREATE TABLE `plan_detail` (
  `id`            BIGINT       NOT NULL AUTO_INCREMENT,
  `plan_id`       BIGINT       NOT NULL,
  `action_id`     BIGINT       NOT NULL COMMENT '训练动作',
  `equipment_id`  BIGINT       DEFAULT NULL COMMENT '使用器械',
  `sets`          INT          DEFAULT 1 COMMENT '组数',
  `reps`          INT          DEFAULT 1 COMMENT '每组次数',
  `duration_min`  INT          DEFAULT 0 COMMENT '持续时长(分钟)',
  `hold_seconds`  INT          DEFAULT 0 COMMENT '保持秒数(等长训练)',
  `sort_order`    INT          DEFAULT 0,
  `remark`        VARCHAR(200) DEFAULT NULL,
  `source`        VARCHAR(20)  DEFAULT 'THERAPIST' COMMENT '来源 THERAPIST治疗师制定/PATIENT患者自助添加',
  `created_by`    BIGINT       DEFAULT NULL COMMENT '添加人 sys_user.id',
  `created_at`    DATETIME     DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_plan` (`plan_id`),
  KEY `idx_source` (`source`),
  CONSTRAINT `fk_detail_plan` FOREIGN KEY (`plan_id`) REFERENCES `treatment_plan` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='计划明细(含患者自助跟练动作)';

-- ---------------------------------------------------------------------
-- 12. 训练排期 (按计划生成每日任务)
-- ---------------------------------------------------------------------
CREATE TABLE `training_schedule` (
  `id`            BIGINT      NOT NULL AUTO_INCREMENT,
  `plan_id`       BIGINT      NOT NULL,
  `plan_detail_id` BIGINT     DEFAULT NULL COMMENT '对应动作明细',
  `patient_id`    BIGINT      NOT NULL,
  `schedule_date` DATE        NOT NULL COMMENT '训练日期',
  `week_day`      INT         DEFAULT NULL COMMENT '星期 1-7',
  `remind_time`   VARCHAR(10) DEFAULT '08:00' COMMENT '提醒时间',
  `status`        VARCHAR(20) DEFAULT 'PENDING' COMMENT 'PENDING/DONE/SKIPPED/OVERDUE',
  `created_at`    DATETIME    DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_patient_date` (`patient_id`, `schedule_date`),
  KEY `idx_plan` (`plan_id`),
  CONSTRAINT `fk_schedule_plan` FOREIGN KEY (`plan_id`) REFERENCES `treatment_plan` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='训练排期';

-- ---------------------------------------------------------------------
-- 13. 训练打卡 (完成 + 疼痛反馈)
-- ---------------------------------------------------------------------
CREATE TABLE `training_check_in` (
  `id`             BIGINT       NOT NULL AUTO_INCREMENT,
  `schedule_id`    BIGINT       DEFAULT NULL COMMENT '对应排期',
  `plan_detail_id` BIGINT       DEFAULT NULL,
  `patient_id`     BIGINT       NOT NULL,
  `action_id`      BIGINT       DEFAULT NULL,
  `check_in_time`  DATETIME     DEFAULT CURRENT_TIMESTAMP,
  `duration_min`   INT          DEFAULT 0 COMMENT '实际训练时长',
  `completion`     INT          DEFAULT 100 COMMENT '完成度 0-100',
  `pain_level`     INT          DEFAULT 0 COMMENT '疼痛评分 0-10',
  `pain_location`  VARCHAR(100) DEFAULT NULL,
  `pain_type`      VARCHAR(50)  DEFAULT NULL COMMENT '酸痛/刺痛/牵拉痛/无',
  `note`           VARCHAR(500) DEFAULT NULL,
  `created_at`     DATETIME     DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_patient` (`patient_id`),
  KEY `idx_schedule` (`schedule_id`),
  CONSTRAINT `fk_checkin_patient` FOREIGN KEY (`patient_id`) REFERENCES `patient` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='训练打卡';

-- ---------------------------------------------------------------------
-- 14. 疼痛反馈 (独立记录, 便于趋势分析)
-- ---------------------------------------------------------------------
CREATE TABLE `pain_feedback` (
  `id`            BIGINT       NOT NULL AUTO_INCREMENT,
  `check_in_id`   BIGINT       DEFAULT NULL,
  `patient_id`    BIGINT       NOT NULL,
  `pain_level`    INT          NOT NULL DEFAULT 0 COMMENT 'VAS 0-10',
  `pain_location` VARCHAR(100) DEFAULT NULL,
  `pain_type`     VARCHAR(50)  DEFAULT NULL,
  `note`          VARCHAR(500) DEFAULT NULL,
  `feedback_time` DATETIME     DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_patient` (`patient_id`),
  CONSTRAINT `fk_pain_patient` FOREIGN KEY (`patient_id`) REFERENCES `patient` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='疼痛反馈';

-- ---------------------------------------------------------------------
-- 15. 阶段复评
-- ---------------------------------------------------------------------
CREATE TABLE `reassessment_record` (
  `id`           BIGINT       NOT NULL AUTO_INCREMENT,
  `patient_id`   BIGINT       NOT NULL,
  `plan_id`      BIGINT       DEFAULT NULL,
  `scale_id`     BIGINT       NOT NULL,
  `therapist_id` BIGINT       DEFAULT NULL,
  `total_score`  DECIMAL(8,2) DEFAULT 0,
  `score_detail` TEXT         DEFAULT NULL,
  `conclusion`   VARCHAR(500) DEFAULT NULL COMMENT '结论(进展/维持/退步)',
  `assess_date`  DATETIME     DEFAULT CURRENT_TIMESTAMP,
  `created_at`   DATETIME     DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_patient` (`patient_id`),
  KEY `idx_plan` (`plan_id`),
  CONSTRAINT `fk_reassess_patient` FOREIGN KEY (`patient_id`) REFERENCES `patient` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='阶段复评';

CREATE TABLE `plan_goal` (
  `id`              BIGINT       NOT NULL AUTO_INCREMENT,
  `plan_id`         BIGINT       NOT NULL,
  `stage`           INT          NOT NULL,
  `description`     VARCHAR(300) NOT NULL,
  `target_date`     DATE         NOT NULL,
  `status`          VARCHAR(20)  NOT NULL DEFAULT 'PENDING',
  `reassessment_id` BIGINT       DEFAULT NULL,
  PRIMARY KEY (`id`),
  KEY `idx_plan_goal_order` (`plan_id`, `stage`, `target_date`),
  CONSTRAINT `fk_goal_plan` FOREIGN KEY (`plan_id`) REFERENCES `treatment_plan` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_goal_reassessment` FOREIGN KEY (`reassessment_id`) REFERENCES `reassessment_record` (`id`) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='阶段康复目标';

-- ---------------------------------------------------------------------
-- 16. 计划调整
-- ---------------------------------------------------------------------
CREATE TABLE `plan_adjustment` (
  `id`             BIGINT       NOT NULL AUTO_INCREMENT,
  `plan_id`        BIGINT       NOT NULL,
  `patient_id`     BIGINT       NOT NULL,
  `therapist_id`   BIGINT       DEFAULT NULL,
  `reason`         VARCHAR(500) DEFAULT NULL COMMENT '调整原因',
  `adjust_content` TEXT         DEFAULT NULL COMMENT '调整内容 JSON',
  `adjust_date`    DATETIME     DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_plan` (`plan_id`),
  CONSTRAINT `fk_adjust_plan` FOREIGN KEY (`plan_id`) REFERENCES `treatment_plan` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='计划调整';

-- ---------------------------------------------------------------------
-- 17. 预警
-- ---------------------------------------------------------------------
CREATE TABLE `alert` (
  `id`         BIGINT       NOT NULL AUTO_INCREMENT,
  `patient_id` BIGINT       NOT NULL,
  `alert_type` VARCHAR(30)  NOT NULL COMMENT 'PAIN疼痛/COMPLIANCE依从/SCORE_DECLINE功能退步/OVERDUE逾期',
  `level`      VARCHAR(10)  DEFAULT 'LOW' COMMENT 'LOW/MEDIUM/HIGH',
  `content`    VARCHAR(500) NOT NULL,
  `is_read`    TINYINT      DEFAULT 0,
  `created_at` DATETIME     DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_patient` (`patient_id`),
  KEY `idx_type` (`alert_type`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='预警';

-- ---------------------------------------------------------------------
-- 18. 医患消息 (患者与责任治疗师/管理员之间的会话)
-- ---------------------------------------------------------------------
CREATE TABLE `message` (
  `id`          BIGINT        NOT NULL AUTO_INCREMENT,
  `patient_id`  BIGINT        NOT NULL COMMENT '患者',
  `sender_id`   BIGINT        NOT NULL COMMENT '发送人 sys_user.id',
  `sender_role` VARCHAR(20)   NOT NULL COMMENT '发送人角色 PATIENT/THERAPIST/ADMIN',
  `content`     VARCHAR(1000) NOT NULL COMMENT '消息内容',
  `is_read`     TINYINT       DEFAULT 0 COMMENT '对方是否已读 1已读 0未读',
  `created_at`  DATETIME      DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  KEY `idx_patient` (`patient_id`),
  CONSTRAINT `fk_msg_patient` FOREIGN KEY (`patient_id`) REFERENCES `patient` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='医患消息';
