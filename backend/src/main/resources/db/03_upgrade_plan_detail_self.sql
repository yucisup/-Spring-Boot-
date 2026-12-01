-- =====================================================================
-- 升级脚本: 计划明细支持「患者自助添加跟练动作」
-- 适用场景: 已按 01_schema.sql 建过库, 需要在不丢数据的前提下升级
-- 执行方式: mysql -uroot -p < backend/src/main/resources/db/03_upgrade_plan_detail_self.sql
-- 说明: 脚本可重复执行, 已存在的字段会被跳过
-- =====================================================================
USE `rehab`;

-- 1. source 来源字段 (THERAPIST 治疗师制定 / PATIENT 患者自助添加)
SET @exists := (SELECT COUNT(*) FROM information_schema.COLUMNS
                WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'plan_detail' AND COLUMN_NAME = 'source');
SET @sql := IF(@exists = 0,
  'ALTER TABLE `plan_detail` ADD COLUMN `source` VARCHAR(20) DEFAULT ''THERAPIST'' COMMENT ''来源 THERAPIST治疗师制定/PATIENT患者自助添加'' AFTER `remark`',
  'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 2. created_by 添加人
SET @exists := (SELECT COUNT(*) FROM information_schema.COLUMNS
                WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'plan_detail' AND COLUMN_NAME = 'created_by');
SET @sql := IF(@exists = 0,
  'ALTER TABLE `plan_detail` ADD COLUMN `created_by` BIGINT DEFAULT NULL COMMENT ''添加人 sys_user.id'' AFTER `source`',
  'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 3. created_at 添加时间
SET @exists := (SELECT COUNT(*) FROM information_schema.COLUMNS
                WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'plan_detail' AND COLUMN_NAME = 'created_at');
SET @sql := IF(@exists = 0,
  'ALTER TABLE `plan_detail` ADD COLUMN `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP AFTER `created_by`',
  'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 4. source 普通索引 (便于管理端按来源筛选)
SET @exists := (SELECT COUNT(*) FROM information_schema.STATISTICS
                WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'plan_detail' AND INDEX_NAME = 'idx_source');
SET @sql := IF(@exists = 0,
  'ALTER TABLE `plan_detail` ADD KEY `idx_source` (`source`)',
  'SELECT 1');
PREPARE stmt FROM @sql; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 5. 历史数据归位: 存量明细一律视为治疗师制定
UPDATE `plan_detail` SET `source` = 'THERAPIST' WHERE `source` IS NULL OR `source` = '';
