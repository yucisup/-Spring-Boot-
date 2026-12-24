-- =====================================================================
-- 初始化数据
-- 密码均为 BCrypt("123456") 的散列, 统一测试密码 123456
-- =====================================================================
USE `rehab`;

-- 用户 (管理员 / 治疗师 / 患者)
INSERT INTO `sys_user` (`id`,`username`,`password`,`real_name`,`phone`,`role`,`gender`,`status`) VALUES
(1,'admin','$2a$10$sYE3Gw8CrzODnGeDcL/hHOAfPseYS71YHLLooeVpXMhU1j8rJMime','系统管理员','13800000001','ADMIN',1,1),
(2,'therapist01','$2a$10$sYE3Gw8CrzODnGeDcL/hHOAfPseYS71YHLLooeVpXMhU1j8rJMime','王康复','13800000002','THERAPIST',1,1),
(3,'therapist02','$2a$10$sYE3Gw8CrzODnGeDcL/hHOAfPseYS71YHLLooeVpXMhU1j8rJMime','李治疗','13800000003','THERAPIST',0,1),
(4,'patient01','$2a$10$sYE3Gw8CrzODnGeDcL/hHOAfPseYS71YHLLooeVpXMhU1j8rJMime','张患者','13800000004','PATIENT',1,1),
(5,'patient02','$2a$10$sYE3Gw8CrzODnGeDcL/hHOAfPseYS71YHLLooeVpXMhU1j8rJMime','赵患者','13800000005','PATIENT',0,1);

-- 患者档案
INSERT INTO `patient` (`id`,`user_id`,`therapist_id`,`age`,`diagnosis`,`medical_history`,`emergency_contact`) VALUES
(1,4,2,62,'脑卒中后右侧偏瘫恢复期','高血压病史10年, 2月前行脑出血手术','家属 13800000006'),
(2,5,3,45,'膝关节前交叉韧带重建术后','无','家属 13800000007');

-- 器械
INSERT INTO `equipment` (`id`,`name`,`type`,`description`) VALUES
(1,'弹力带','阻力带','不同阻力级别, 用于渐进抗阻训练'),
(2,'哑铃','自由重量','1kg-5kg 可调'),
(3,'平衡垫','平衡训练','软质不稳定平面'),
(4,'固定单车','有氧器械','下肢关节活动度与耐力训练'),
(5,'沙袋','负重','踝部/腕部负重');

-- 视频 (相对路径, 实际文件部署于 uploads/video/)
INSERT INTO `video` (`id`,`title`,`url`,`cover_url`,`duration`,`size`,`mime_type`,`uploader_id`,`auth_type`) VALUES
(1,'肩关节前屈训练','uploads/video/shoulder_flexion.mp4','uploads/video/covers/shoulder_flexion.jpg',180,15728640,'video/mp4',2,'PRIVATE'),
(2,'膝关节伸直训练','uploads/video/knee_extension.mp4','uploads/video/covers/knee_extension.jpg',150,12582912,'video/mp4',3,'PRIVATE'),
(3,'平衡垫单腿站立','uploads/video/balance_single_leg.mp4','uploads/video/covers/balance_single_leg.jpg',120,10485760,'video/mp4',2,'PRIVATE'),
(4,'弹力带抗阻训练','uploads/video/band_resistance.mp4','uploads/video/covers/band_resistance.jpg',200,16777216,'video/mp4',3,'PUBLIC');

-- 训练动作
INSERT INTO `exercise_action` (`id`,`name`,`description`,`body_part`,`difficulty`,`duration_min`,`equipment_id`,`video_id`) VALUES
(1,'肩关节前屈','坐位或仰卧位, 患侧上肢缓慢上举至最大范围并保持','肩部',1,10,NULL,1),
(2,'膝关节伸直','坐位, 患侧膝关节缓慢伸直并保持5秒','下肢',1,10,NULL,2),
(3,'单腿站立','手扶固定物, 患侧单腿站立保持平衡','平衡',2,10,3,3),
(4,'弹力带划船','弹力带固定, 肩胛后缩发力','背部',2,15,1,4),
(5,'踝泵训练','踝关节背屈跖屈交替, 促进循环','踝部',1,5,NULL,NULL),
(6,'股四头肌等长收缩','仰卧, 大腿肌肉绷紧保持5秒放松','下肢',1,8,NULL,NULL);

-- 评估量表
INSERT INTO `assessment_scale` (`id`,`code`,`name`,`category`,`description`,`max_score`) VALUES
(1,'VAS','视觉模拟疼痛评分','疼痛','0-10 主观疼痛程度',10),
(2,'BARTHEL','Barthel 指数','ADL','日常生活活动能力评定',100),
(3,'FMA','Fugl-Meyer 运动功能评定(下肢)','运动功能','下肢运动功能评定',34),
(4,'BERG','Berg 平衡量表','平衡','平衡功能评定',56),
(5,'MMT','徒手肌力评定','肌力','Lovett 肌力分级',5);

-- 量表条目
-- VAS: 单一疼痛条目
INSERT INTO `assessment_item` (`id`,`scale_id`,`item_name`,`item_type`,`options`,`score_weight`,`sort_order`,`required`) VALUES
(1,1,'当前疼痛程度(0无痛-10剧痛)','SINGLE','[{"label":"0 无痛","score":0},{"label":"1","score":1},{"label":"2","score":2},{"label":"3","score":3},{"label":"4","score":4},{"label":"5","score":5},{"label":"6","score":6},{"label":"7","score":7},{"label":"8","score":8},{"label":"9","score":9},{"label":"10 剧痛","score":10}]',1,1,1);

-- Barthel 指数 (10 项)
INSERT INTO `assessment_item` (`id`,`scale_id`,`item_name`,`item_type`,`options`,`score_weight`,`sort_order`,`required`) VALUES
(2,2,'进食','SINGLE','[{"label":"完全独立","score":10},{"label":"需部分帮助","score":5},{"label":"完全依赖","score":0}]',1,1,1),
(3,2,'洗澡','SINGLE','[{"label":"独立完成","score":5},{"label":"依赖","score":0}]',1,2,1),
(4,2,'修饰(洗脸/刷牙/梳头)','SINGLE','[{"label":"独立完成","score":5},{"label":"依赖","score":0}]',1,3,1),
(5,2,'穿衣','SINGLE','[{"label":"完全独立","score":10},{"label":"需部分帮助","score":5},{"label":"完全依赖","score":0}]',1,4,1),
(6,2,'大便控制','SINGLE','[{"label":"能控制","score":10},{"label":"偶尔失禁","score":5},{"label":"失禁","score":0}]',1,5,1),
(7,2,'小便控制','SINGLE','[{"label":"能控制","score":10},{"label":"偶尔失禁","score":5},{"label":"失禁","score":0}]',1,6,1),
(8,2,'如厕','SINGLE','[{"label":"完全独立","score":10},{"label":"需部分帮助","score":5},{"label":"完全依赖","score":0}]',1,7,1),
(9,2,'床椅转移','SINGLE','[{"label":"完全独立","score":15},{"label":"需部分帮助","score":10},{"label":"需大量帮助","score":5},{"label":"完全依赖","score":0}]',1,8,1),
(10,2,'平地行走','SINGLE','[{"label":"独立行走45m","score":15},{"label":"需部分帮助行走45m","score":10},{"label":"需轮椅帮助","score":5},{"label":"完全依赖","score":0}]',1,9,1),
(11,2,'上下楼梯','SINGLE','[{"label":"完全独立","score":10},{"label":"需部分帮助","score":5},{"label":"完全依赖","score":0}]',1,10,1);

-- Berg 平衡量表 (示例 4 项, 实际共 14 项)
INSERT INTO `assessment_item` (`id`,`scale_id`,`item_name`,`item_type`,`options`,`score_weight`,`sort_order`,`required`) VALUES
(12,4,'从坐到站','SINGLE','[{"label":"能独立站起且稳定","score":4},{"label":"用手帮助能站起","score":3},{"label":"需帮助多次尝试后站起","score":2},{"label":"需少量帮助","score":1},{"label":"完全不能","score":0}]',1,1,1),
(13,4,'无支持站立','SINGLE','[{"label":"能安全站立2分钟","score":4},{"label":"在监护下站立2分钟","score":3},{"label":"无支持站立30秒","score":2},{"label":"需尝试数次站立30秒","score":1},{"label":"不能站立30秒","score":0}]',1,2,1),
(14,4,'闭眼站立','SINGLE','[{"label":"能安全站立10秒","score":4},{"label":"监护下站立10秒","score":3},{"label":"站立3秒","score":2},{"label":"闭眼不能站立3秒但站得稳","score":1},{"label":"需帮助以防跌倒","score":0}]',1,3,1),
(15,4,'单腿站立','SINGLE','[{"label":"能独立抬腿保持10秒以上","score":4},{"label":"能抬腿保持5-10秒","score":3},{"label":"能抬腿保持3秒","score":2},{"label":"尝试抬腿不能保持3秒但站立稳","score":1},{"label":"不能尝试","score":0}]',1,4,1);

-- FMA 下肢 (示例 3 项)
INSERT INTO `assessment_item` (`id`,`scale_id`,`item_name`,`item_type`,`options`,`score_weight`,`sort_order`,`required`) VALUES
(16,3,'仰卧位髋屈曲','SINGLE','[{"label":"完成充分","score":2},{"label":"部分完成","score":1},{"label":"不能完成","score":0}]',1,1,1),
(17,3,'坐位膝伸直','SINGLE','[{"label":"完成充分","score":2},{"label":"部分完成","score":1},{"label":"不能完成","score":0}]',1,2,1),
(18,3,'踝背屈','SINGLE','[{"label":"完成充分","score":2},{"label":"部分完成","score":1},{"label":"不能完成","score":0}]',1,3,1);

-- MMT 肌力
INSERT INTO `assessment_item` (`id`,`scale_id`,`item_name`,`item_type`,`options`,`score_weight`,`sort_order`,`required`) VALUES
(19,5,'股四头肌肌力','SINGLE','[{"label":"5级 正常","score":5},{"label":"4级 能抗部分阻力","score":4},{"label":"3级 抗重力","score":3},{"label":"2级 消除重力","score":2},{"label":"1级 肌肉收缩","score":1},{"label":"0级 无收缩","score":0}]',1,1,1);

-- 计划模板
INSERT INTO `plan_template` (`id`,`name`,`category`,`description`,`content`,`created_by`) VALUES
(1,'脑卒中下肢康复基础模板','脑卒中','适用于偏瘫恢复期下肢功能训练', '[{"actionId":2,"sets":3,"reps":10,"durationMin":0,"holdSeconds":5},{"actionId":5,"sets":3,"reps":20,"durationMin":0,"holdSeconds":0},{"actionId":1,"sets":3,"reps":10,"durationMin":0,"holdSeconds":5}]',2),
(2,'ACL术后膝关节康复模板','运动损伤','前交叉韧带重建术后恢复', '[{"actionId":2,"sets":4,"reps":15,"durationMin":0,"holdSeconds":5},{"actionId":6,"sets":3,"reps":10,"durationMin":0,"holdSeconds":5},{"actionId":3,"sets":3,"reps":5,"durationMin":0,"holdSeconds":10}]',3);

-- 治疗计划
INSERT INTO `treatment_plan` (`id`,`patient_id`,`therapist_id`,`template_id`,`name`,`stage`,`start_date`,`end_date`,`frequency_per_week`,`remark`,`status`) VALUES
(1,1,2,1,'张患者-脑卒中下肢康复-第一阶段',1,'2025-01-06','2025-02-06',5,'初期以床上及坐位训练为主, 注意肩关节保护','ACTIVE'),
(2,2,3,2,'赵患者-ACL术后康复-第一阶段',1,'2025-01-06','2025-02-06',4,'避免膝关节过伸, 疼痛控制在3分以下','ACTIVE');

-- 计划明细
INSERT INTO `plan_detail` (`id`,`plan_id`,`action_id`,`equipment_id`,`sets`,`reps`,`duration_min`,`hold_seconds`,`sort_order`) VALUES
(1,1,2,NULL,3,10,0,5,1),
(2,1,5,NULL,3,20,0,0,2),
(3,1,1,NULL,3,10,0,5,3),
(4,2,2,NULL,4,15,0,5,1),
(5,2,6,NULL,3,10,0,5,2),
(6,2,3,3,3,5,0,10,3);

-- 训练排期 (示例: 未来一周)
INSERT INTO `training_schedule` (`id`,`plan_id`,`plan_detail_id`,`patient_id`,`schedule_date`,`week_day`,`remind_time`,`status`) VALUES
(1,1,1,1,'2025-01-06',1,'08:00','DONE'),
(2,1,2,1,'2025-01-07',2,'08:00','DONE'),
(3,1,3,1,'2025-01-08',3,'08:00','PENDING'),
(4,2,4,2,'2025-01-06',1,'09:00','DONE'),
(5,2,5,2,'2025-01-07',2,'09:00','PENDING'),
(6,2,6,2,'2025-01-08',3,'09:00','PENDING');

-- 训练打卡
INSERT INTO `training_check_in` (`id`,`schedule_id`,`plan_detail_id`,`patient_id`,`action_id`,`check_in_time`,`duration_min`,`completion`,`pain_level`,`pain_location`,`pain_type`,`note`) VALUES
(1,1,1,1,2,'2025-01-06 09:30:00',10,100,1,'膝关节','酸痛','完成良好'),
(2,2,2,1,5,'2025-01-07 09:10:00',6,100,0,NULL,NULL,'无不适'),
(3,4,4,2,2,'2025-01-06 10:00:00',12,90,2,'膝关节','牵拉痛','末端有轻微牵拉感');

-- 疼痛反馈
INSERT INTO `pain_feedback` (`id`,`check_in_id`,`patient_id`,`pain_level`,`pain_location`,`pain_type`,`note`) VALUES
(1,1,1,1,'膝关节','酸痛','训练后轻微酸痛'),
(2,3,2,2,'膝关节','牵拉痛','伸膝末端牵拉感, 可耐受');

-- 评估记录 (初评)
INSERT INTO `assessment_record` (`id`,`patient_id`,`scale_id`,`therapist_id`,`total_score`,`score_detail`,`note`,`stage`,`assess_date`) VALUES
(1,1,1,2,4,'[{"itemId":1,"itemName":"当前疼痛程度","score":4}]','初评疼痛','INITIAL','2025-01-05 10:00:00'),
(2,1,2,2,55,'[{"itemId":2,"score":5},{"itemId":3,"score":5},{"itemId":4,"score":0},{"itemId":5,"score":5},{"itemId":6,"score":10},{"itemId":7,"score":10},{"itemId":8,"score":5},{"itemId":9,"score":10},{"itemId":10,"score":5},{"itemId":11,"score":0}]','ADL 初评','INITIAL','2025-01-05 10:30:00'),
(3,2,1,3,3,'[{"itemId":1,"itemName":"当前疼痛程度","score":3}]','初评疼痛','INITIAL','2025-01-05 11:00:00');

-- 阶段复评 (示例, 改善幅度计算依赖)
INSERT INTO `reassessment_record` (`id`,`patient_id`,`plan_id`,`scale_id`,`therapist_id`,`total_score`,`score_detail`,`conclusion`,`assess_date`) VALUES
(1,1,1,2,2,65,'[{"itemId":2,"score":10},{"itemId":3,"score":5},{"itemId":4,"score":5},{"itemId":5,"score":5},{"itemId":6,"score":10},{"itemId":7,"score":10},{"itemId":8,"score":5},{"itemId":9,"score":10},{"itemId":10,"score":5},{"itemId":11,"score":0}]','ADL 明显改善','2025-01-20 10:00:00'),
(2,1,1,1,2,2,'[{"itemId":1,"score":2}]','疼痛缓解','2025-01-20 10:10:00');

-- 计划调整
INSERT INTO `plan_adjustment` (`id`,`plan_id`,`patient_id`,`therapist_id`,`reason`,`adjust_content`,`adjust_date`) VALUES
(1,1,1,2,'患者疼痛缓解, ADL 改善, 增加训练强度', '[{"actionId":2,"sets":3,"reps":12,"durationMin":0,"holdSeconds":5}]','2025-01-20 10:20:00');

-- 预警
INSERT INTO `alert` (`id`,`patient_id`,`alert_type`,`level`,`content`,`is_read`) VALUES
(1,1,'PAIN','MEDIUM','患者张患者 2025-01-06 训练后疼痛评分达到 1 分, 请关注','0'),
(2,2,'PAIN','MEDIUM','患者赵患者 2025-01-06 训练后疼痛评分达到 2 分, 请关注','0'),
(3,1,'COMPLIANCE','LOW','患者张患者 本周依从率为 66.7%, 低于 80% 阈值','0');

-- 医患消息
INSERT INTO `message` (`id`,`patient_id`,`sender_id`,`sender_role`,`content`,`is_read`) VALUES
(1,1,4,'PATIENT','王医生您好, 昨天训练后膝关节有点酸, 这样正常吗?',1),
(2,1,2,'THERAPIST','张先生您好, 轻度酸痛是正常的, 训练前充分热身, 若疼痛超过3分请暂停并反馈。',1),
(3,1,4,'PATIENT','好的, 谢谢王医生!',0),
(4,2,5,'PATIENT','李医生, 弹力带划船这个动作感觉肩部代偿了。',0);
