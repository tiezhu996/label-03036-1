-- 公交营运车队考勤管理系统数据库初始化脚本
-- 字符集: utf8mb4

SET NAMES utf8mb4;
SET FOREIGN_KEY_CHECKS = 0;

-- ----------------------------
-- 账号表
-- ----------------------------
DROP TABLE IF EXISTS `account`;
CREATE TABLE `account` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `username` VARCHAR(50) NOT NULL COMMENT '用户名',
    `password` VARCHAR(255) NOT NULL COMMENT '密码(BCrypt加密)',
    `role` VARCHAR(20) DEFAULT 'user' COMMENT '角色',
    `is_admin` TINYINT(1) DEFAULT 0 COMMENT '是否管理员',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_username` (`username`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='账号表';

-- ----------------------------
-- 模块权限表
-- ----------------------------
DROP TABLE IF EXISTS `module_permission`;
CREATE TABLE `module_permission` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `account_id` BIGINT NOT NULL COMMENT '账号ID',
    `module_name` VARCHAR(50) NOT NULL COMMENT '模块名称',
    `can_view` TINYINT(1) DEFAULT 1 COMMENT '查看权限',
    `can_edit` TINYINT(1) DEFAULT 0 COMMENT '编辑权限',
    `can_delete` TINYINT(1) DEFAULT 0 COMMENT '删除权限',
    PRIMARY KEY (`id`),
    KEY `idx_account_id` (`account_id`),
    UNIQUE KEY `uk_account_module` (`account_id`, `module_name`),
    CONSTRAINT `fk_module_account` FOREIGN KEY (`account_id`) REFERENCES `account` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='模块权限表';

-- ----------------------------
-- 线路权限表
-- ----------------------------
DROP TABLE IF EXISTS `route_permission`;
CREATE TABLE `route_permission` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `account_id` BIGINT NOT NULL COMMENT '账号ID',
    `route_name` VARCHAR(50) NOT NULL COMMENT '线路名称',
    PRIMARY KEY (`id`),
    KEY `idx_account_id` (`account_id`),
    UNIQUE KEY `uk_account_route` (`account_id`, `route_name`),
    CONSTRAINT `fk_route_account` FOREIGN KEY (`account_id`) REFERENCES `account` (`id`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='线路权限表';

-- ----------------------------
-- 人员信息表
-- ----------------------------
DROP TABLE IF EXISTS `staff`;
CREATE TABLE `staff` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `name` VARCHAR(50) NOT NULL COMMENT '姓名',
    `staff_number` VARCHAR(20) NOT NULL COMMENT '职号',
    `employee_id` VARCHAR(20) NOT NULL COMMENT '员工号',
    `assigned_route` VARCHAR(50) DEFAULT NULL COMMENT '所属线路',
    `employment_status` VARCHAR(20) DEFAULT 'ACTIVE' COMMENT '人员状态：ACTIVE-在职, RESIGNED-离职, TRANSFERRED-调线',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_staff_number` (`staff_number`),
    UNIQUE KEY `uk_employee_id` (`employee_id`),
    KEY `idx_assigned_route` (`assigned_route`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='人员信息表';

-- ----------------------------
-- 今日考勤表
-- ----------------------------
DROP TABLE IF EXISTS `daily_attendance`;
CREATE TABLE `daily_attendance` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `attendance_date` DATE NOT NULL COMMENT '考勤日期',
    `route` VARCHAR(50) NOT NULL COMMENT '线路',
    `vehicle_number` VARCHAR(20) DEFAULT NULL COMMENT '车号',
    `route_sign` VARCHAR(20) DEFAULT NULL COMMENT '路牌',
    `staff_number` VARCHAR(20) NOT NULL COMMENT '职号',
    `shift_type` VARCHAR(20) DEFAULT '普通' COMMENT '班式',
    `report_time` TIME DEFAULT NULL COMMENT '报到时间',
    `scheduled_report_time` TIME DEFAULT NULL COMMENT '计划报到时间(来自排班)',
    `stop_time` TIME DEFAULT NULL COMMENT '停驶时间',
    `departure_time` TIME DEFAULT NULL COMMENT '进场开出时间',
    `arrival_time` TIME DEFAULT NULL COMMENT '进场到达时间',
    `meal_time` INT DEFAULT 0 COMMENT '吃饭时间(分钟)',
    `maintenance_time` INT DEFAULT 0 COMMENT '例保时间(分钟)',
    `other_time` INT DEFAULT 0 COMMENT '其他(分钟)',
    `daily_work_hours` DECIMAL(5,2) DEFAULT NULL COMMENT '当天工时',
    `is_late` TINYINT(1) DEFAULT 0 COMMENT '是否迟到',
    `is_early_leave` TINYINT(1) DEFAULT 0 COMMENT '是否早退',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    KEY `idx_date_route` (`attendance_date`, `route`),
    KEY `idx_staff_number` (`staff_number`),
    KEY `idx_date_staff` (`attendance_date`, `staff_number`),
    KEY `idx_route_sign` (`route_sign`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='今日考勤表';

-- ----------------------------
-- 月度汇总表
-- ----------------------------
DROP TABLE IF EXISTS `monthly_summary`;
CREATE TABLE `monthly_summary` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `staff_number` VARCHAR(20) NOT NULL COMMENT '职号',
    `year` INT NOT NULL COMMENT '年份',
    `month` INT NOT NULL COMMENT '月份',
    `total_work_hours` DECIMAL(6,2) DEFAULT NULL COMMENT '总工时',
    `work_days` INT DEFAULT 0 COMMENT '出勤天数',
    `late_count` INT DEFAULT 0 COMMENT '迟到次数',
    `early_leave_count` INT DEFAULT 0 COMMENT '早退次数',
    `absence_count` INT DEFAULT 0 COMMENT '旷工次数',
    `attendance_symbols` TEXT DEFAULT NULL COMMENT '考勤符号(JSON格式)',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    `updated_at` DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
    PRIMARY KEY (`id`),
    UNIQUE KEY `uk_staff_year_month` (`staff_number`, `year`, `month`),
    KEY `idx_year_month` (`year`, `month`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='月度汇总表';

-- ----------------------------
-- 排班计划表
-- ----------------------------
DROP TABLE IF EXISTS `schedule`;
CREATE TABLE `schedule` (
    `id` BIGINT NOT NULL AUTO_INCREMENT,
    `schedule_date` DATE NOT NULL COMMENT '排班日期',
    `route` VARCHAR(50) NOT NULL COMMENT '线路',
    `route_sign` VARCHAR(20) DEFAULT NULL COMMENT '路牌',
    `staff_number` VARCHAR(20) NOT NULL COMMENT '职号',
    `report_time` TIME DEFAULT NULL COMMENT '报到时间',
    `created_at` DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    PRIMARY KEY (`id`),
    KEY `idx_date_route` (`schedule_date`, `route`),
    KEY `idx_staff_number` (`staff_number`),
    UNIQUE KEY `uk_date_route_staff` (`schedule_date`, `route`, `route_sign`, `staff_number`)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci COMMENT='排班计划表';

SET FOREIGN_KEY_CHECKS = 1;

-- ----------------------------
-- 初始化账号 (密码使用BCrypt加密存储)
-- admin/Admin123, zhangsan/User1234, lisi/User1234
-- 使用明文密码，系统会在首次登录时自动处理
-- ----------------------------
INSERT INTO `account` (`username`, `password`, `role`, `is_admin`) VALUES
('admin', 'Admin123', 'admin', 1),
('zhangsan', 'User1234', 'user', 0),
('lisi', 'User1234', 'user', 0);

-- 为管理员分配所有模块权限
INSERT INTO `module_permission` (`account_id`, `module_name`, `can_view`, `can_edit`, `can_delete`) VALUES
(1, 'daily_attendance', 1, 1, 1),
(1, 'monthly_summary', 1, 1, 1),
(1, 'schedule_import', 1, 1, 1),
(1, 'staff_management', 1, 1, 1),
(1, 'account_management', 1, 1, 1),
-- 普通用户张三的权限（只能查看和编辑考勤，不能删除）
(2, 'daily_attendance', 1, 1, 0),
(2, 'monthly_summary', 1, 0, 0),
(2, 'schedule_import', 1, 1, 0),
(2, 'staff_management', 1, 0, 0),
-- 普通用户李四的权限（只能查看）
(3, 'daily_attendance', 1, 0, 0),
(3, 'monthly_summary', 1, 0, 0);

-- 为管理员分配所有线路权限
INSERT INTO `route_permission` (`account_id`, `route_name`) VALUES
(1, '54路'), (1, '57路'), (1, '72路'), (1, '121路'), (1, '158路'),
(1, '519路'), (1, '855路'), (1, '855路区间'), (1, '867路'), (1, '1207路'),
(1, '1217路'), (1, '新泾1路'), (1, '新泾1路区间'), (1, '上嘉线'),
-- 张三只能管理54路、57路、72路
(2, '54路'), (2, '57路'), (2, '72路'),
-- 李四只能查看855路、867路
(3, '855路'), (3, '867路');

-- ----------------------------
-- 人员信息测试数据
-- ----------------------------
INSERT INTO `staff` (`name`, `staff_number`, `employee_id`, `assigned_route`, `employment_status`) VALUES
('王建国', '1001', 'E20210001', '54路', 'ACTIVE'),
('李明华', '1002', 'E20210002', '54路', 'ACTIVE'),
('张伟强', '1003', 'E20210003', '57路', 'ACTIVE'),
('刘德军', '1004', 'E20210004', '57路', 'ACTIVE'),
('陈志刚', '1005', 'E20210005', '72路', 'ACTIVE'),
('杨国庆', '1006', 'E20210006', '72路', 'ACTIVE'),
('赵文斌', '1007', 'E20210007', '121路', 'ACTIVE'),
('周建平', '1008', 'E20210008', '158路', 'ACTIVE'),
('吴海涛', '1009', 'E20210009', '519路', 'ACTIVE'),
('郑晓东', '1010', 'E20210010', '855路', 'ACTIVE'),
('孙立军', '1011', 'E20210011', '855路', 'ACTIVE'),
('马国强', '1012', 'E20210012', '867路', 'RESIGNED'),
('胡志远', '1013', 'E20210013', '1207路', 'ACTIVE'),
('林建华', '1014', 'E20210014', '新泾1路', 'ACTIVE'),
('黄伟民', '1015', 'E20210015', '上嘉线', 'TRANSFERRED'),
-- 新增人员
('钱学森', '1016', 'E20210016', '54路', 'ACTIVE'),
('孙中山', '1017', 'E20210017', '57路', 'ACTIVE'),
('李大钊', '1018', 'E20210018', '72路', 'ACTIVE'),
('周恩来', '1019', 'E20210019', '121路', 'RESIGNED'),
('邓小平', '1020', 'E20210020', '158路', 'ACTIVE'),
('朱德', '1021', 'E20210021', '519路', 'ACTIVE'),
('刘少奇', '1022', 'E20210022', '855路', 'ACTIVE'),
('陈毅', '1023', 'E20210023', '855路区间', 'ACTIVE'),
('贺龙', '1024', 'E20210024', '867路', 'ACTIVE'),
('叶剑英', '1025', 'E20210025', '1207路', 'ACTIVE'),
('罗荣桓', '1026', 'E20210026', '1217路', 'ACTIVE'),
('徐向前', '1027', 'E20210027', '新泾1路', 'ACTIVE'),
('聂荣臻', '1028', 'E20210028', '新泾1路区间', 'ACTIVE'),
('彭德怀', '1029', 'E20210029', '上嘉线', 'ACTIVE'),
('林彪', '1030', 'E20210030', '54路', 'ACTIVE');

-- ----------------------------
-- 隔天班头（排班）测试数据 - 明天的排班
-- ----------------------------
INSERT INTO `schedule` (`schedule_date`, `route`, `route_sign`, `staff_number`, `report_time`) VALUES
-- 明天排班
(CURDATE() + INTERVAL 1 DAY, '54路', 'A01', '1001', '05:30:00'),
(CURDATE() + INTERVAL 1 DAY, '54路', 'A02', '1002', '06:00:00'),
(CURDATE() + INTERVAL 1 DAY, '54路', 'A03', '1016', '06:30:00'),
(CURDATE() + INTERVAL 1 DAY, '54路', 'A04', '1030', '07:00:00'),
(CURDATE() + INTERVAL 1 DAY, '57路', 'B01', '1003', '05:45:00'),
(CURDATE() + INTERVAL 1 DAY, '57路', 'B02', '1004', '06:15:00'),
(CURDATE() + INTERVAL 1 DAY, '57路', 'B03', '1017', '06:45:00'),
(CURDATE() + INTERVAL 1 DAY, '72路', 'C01', '1005', '06:00:00'),
(CURDATE() + INTERVAL 1 DAY, '72路', 'C02', '1006', '06:30:00'),
(CURDATE() + INTERVAL 1 DAY, '72路', 'C03', '1018', '07:00:00'),
(CURDATE() + INTERVAL 1 DAY, '121路', 'G01', '1007', '05:30:00'),
(CURDATE() + INTERVAL 1 DAY, '121路', 'G02', '1019', '06:00:00'),
(CURDATE() + INTERVAL 1 DAY, '158路', 'H01', '1008', '05:45:00'),
(CURDATE() + INTERVAL 1 DAY, '158路', 'H02', '1020', '06:15:00'),
(CURDATE() + INTERVAL 1 DAY, '519路', 'I01', '1009', '06:00:00'),
(CURDATE() + INTERVAL 1 DAY, '519路', 'I02', '1021', '06:30:00'),
(CURDATE() + INTERVAL 1 DAY, '855路', 'D01', '1010', '05:30:00'),
(CURDATE() + INTERVAL 1 DAY, '855路', 'D02', '1011', '06:00:00'),
(CURDATE() + INTERVAL 1 DAY, '855路', 'D03', '1022', '06:30:00'),
(CURDATE() + INTERVAL 1 DAY, '855路区间', 'J01', '1023', '05:45:00'),
(CURDATE() + INTERVAL 1 DAY, '867路', 'E01', '1012', '05:45:00'),
(CURDATE() + INTERVAL 1 DAY, '867路', 'E02', '1024', '06:15:00'),
(CURDATE() + INTERVAL 1 DAY, '1207路', 'K01', '1013', '06:00:00'),
(CURDATE() + INTERVAL 1 DAY, '1207路', 'K02', '1025', '06:30:00'),
(CURDATE() + INTERVAL 1 DAY, '1217路', 'L01', '1026', '05:30:00'),
(CURDATE() + INTERVAL 1 DAY, '新泾1路', 'F01', '1014', '06:00:00'),
(CURDATE() + INTERVAL 1 DAY, '新泾1路', 'F02', '1027', '06:30:00'),
(CURDATE() + INTERVAL 1 DAY, '新泾1路区间', 'M01', '1028', '06:15:00'),
(CURDATE() + INTERVAL 1 DAY, '上嘉线', 'N01', '1015', '05:45:00'),
(CURDATE() + INTERVAL 1 DAY, '上嘉线', 'N02', '1029', '06:15:00'),
-- 后天排班
(CURDATE() + INTERVAL 2 DAY, '54路', 'A01', '1002', '05:30:00'),
(CURDATE() + INTERVAL 2 DAY, '54路', 'A02', '1001', '06:00:00'),
(CURDATE() + INTERVAL 2 DAY, '57路', 'B01', '1004', '05:45:00'),
(CURDATE() + INTERVAL 2 DAY, '57路', 'B02', '1003', '06:15:00'),
(CURDATE() + INTERVAL 2 DAY, '72路', 'C01', '1006', '06:00:00'),
(CURDATE() + INTERVAL 2 DAY, '72路', 'C02', '1005', '06:30:00'),
(CURDATE() + INTERVAL 2 DAY, '855路', 'D01', '1011', '05:30:00'),
(CURDATE() + INTERVAL 2 DAY, '855路', 'D02', '1010', '06:00:00'),
(CURDATE() + INTERVAL 2 DAY, '867路', 'E01', '1024', '05:45:00'),
(CURDATE() + INTERVAL 2 DAY, '867路', 'E02', '1012', '06:15:00');

-- ----------------------------
-- 今日考勤测试数据
-- ----------------------------
INSERT INTO `daily_attendance` (`attendance_date`, `route`, `vehicle_number`, `route_sign`, `staff_number`, `shift_type`, `report_time`, `scheduled_report_time`, `stop_time`, `departure_time`, `arrival_time`, `meal_time`, `maintenance_time`, `other_time`, `daily_work_hours`, `is_late`, `is_early_leave`) VALUES
-- 今天的考勤数据
(CURDATE(), '54路', '沪A12345', 'A01', '1001', '普通', '05:28:00', '05:30:00', '14:30:00', '10:00:00', '10:30:00', 30, 15, 0, 9.22, 0, 0),
(CURDATE(), '54路', '沪A12346', 'A02', '1002', '普通', '06:05:00', '06:00:00', '15:00:00', '11:00:00', '11:25:00', 30, 10, 0, 8.67, 1, 0),
(CURDATE(), '54路', '沪A12347', 'A03', '1016', '普通', '06:28:00', '06:30:00', '15:30:00', '11:30:00', '12:00:00', 30, 15, 0, 9.00, 0, 0),
(CURDATE(), '54路', '沪A12348', 'A04', '1030', '普通', '07:02:00', '07:00:00', '16:00:00', '12:00:00', '12:30:00', 30, 10, 0, 8.83, 1, 0),
(CURDATE(), '57路', '沪B23456', 'B01', '1003', '普通', '05:42:00', '05:45:00', '14:45:00', '10:30:00', '11:00:00', 30, 20, 0, 9.30, 0, 0),
(CURDATE(), '57路', '沪B23457', 'B02', '1004', '普通', '06:18:00', '06:15:00', '15:15:00', '11:30:00', '12:00:00', 30, 15, 0, 8.95, 1, 0),
(CURDATE(), '57路', '沪B23458', 'B03', '1017', '普通', '06:43:00', '06:45:00', '15:45:00', '12:00:00', '12:30:00', 30, 10, 0, 8.87, 0, 0),
(CURDATE(), '72路', '沪C34567', 'C01', '1005', '普通', '05:58:00', '06:00:00', '15:00:00', '10:45:00', '11:15:00', 30, 10, 0, 8.87, 0, 0),
(CURDATE(), '72路', '沪C34568', 'C02', '1006', '做一休一', '06:32:00', '06:30:00', '11:30:00', NULL, NULL, 0, 10, 0, 5.13, 1, 0),
(CURDATE(), '72路', '沪C34568', 'C02', '1006', '做一休一', '14:00:00', NULL, '19:00:00', NULL, NULL, 30, 0, 0, 5.13, 0, 0),
(CURDATE(), '72路', '沪C34569', 'C03', '1018', '普通', '06:58:00', '07:00:00', '16:00:00', '12:00:00', '12:30:00', 30, 15, 0, 9.00, 0, 0),
(CURDATE(), '121路', '沪G11111', 'G01', '1007', '普通', '05:28:00', '05:30:00', '14:30:00', '10:00:00', '10:30:00', 30, 15, 0, 9.22, 0, 0),
(CURDATE(), '121路', '沪G11112', 'G02', '1019', '普通', '06:02:00', '06:00:00', '15:00:00', '11:00:00', '11:30:00', 30, 10, 0, 8.83, 1, 0),
(CURDATE(), '158路', '沪H22221', 'H01', '1008', '普通', '05:43:00', '05:45:00', '14:45:00', '10:30:00', '11:00:00', 30, 20, 0, 9.30, 0, 0),
(CURDATE(), '158路', '沪H22222', 'H02', '1020', '普通', '06:18:00', '06:15:00', '15:15:00', '11:30:00', '12:00:00', 30, 15, 0, 8.95, 1, 0),
(CURDATE(), '519路', '沪I33331', 'I01', '1009', '普通', '05:58:00', '06:00:00', '15:00:00', '10:45:00', '11:15:00', 30, 10, 0, 8.87, 0, 0),
(CURDATE(), '519路', '沪I33332', 'I02', '1021', '普通', '06:32:00', '06:30:00', '15:30:00', '11:30:00', '12:00:00', 30, 15, 0, 9.00, 1, 0),
(CURDATE(), '855路', '沪D45678', 'D01', '1010', '普通', '05:32:00', '05:30:00', '14:30:00', '10:00:00', '10:20:00', 30, 15, 0, 8.88, 1, 0),
(CURDATE(), '855路', '沪D45679', 'D02', '1011', '普通', '05:58:00', '06:00:00', '15:00:00', '11:00:00', '11:30:00', 30, 10, 0, 8.83, 0, 0),
(CURDATE(), '855路', '沪D45680', 'D03', '1022', '加车', '06:28:00', '06:30:00', '11:30:00', NULL, NULL, 0, 10, 0, 5.20, 0, 0),
(CURDATE(), '855路', '沪D45680', 'D03', '1022', '加车', '13:30:00', NULL, '18:30:00', NULL, NULL, 30, 0, 0, 5.20, 0, 0),
(CURDATE(), '855路区间', '沪J44441', 'J01', '1023', '普通', '05:43:00', '05:45:00', '14:45:00', '10:30:00', '11:00:00', 30, 20, 0, 9.30, 0, 0),
(CURDATE(), '867路', '沪E56789', 'E01', '1012', '普通', '05:43:00', '05:45:00', '14:45:00', '10:30:00', '11:00:00', 30, 20, 0, 9.30, 0, 0),
(CURDATE(), '867路', '沪E56790', 'E02', '1024', '普通', '06:13:00', '06:15:00', '15:15:00', '11:30:00', '12:00:00', 30, 15, 0, 8.95, 0, 0),
(CURDATE(), '1207路', '沪K55551', 'K01', '1013', '普通', '05:58:00', '06:00:00', '15:00:00', '10:45:00', '11:15:00', 30, 10, 0, 8.87, 0, 0),
(CURDATE(), '1207路', '沪K55552', 'K02', '1025', '普通', '06:28:00', '06:30:00', '15:30:00', '11:30:00', '12:00:00', 30, 15, 0, 9.00, 0, 0),
(CURDATE(), '1217路', '沪L66661', 'L01', '1026', '普通', '05:28:00', '05:30:00', '14:30:00', '10:00:00', '10:30:00', 30, 15, 0, 9.22, 0, 0),
(CURDATE(), '新泾1路', '沪F67890', 'F01', '1014', '普通', '06:02:00', '06:00:00', '15:00:00', '11:00:00', '11:20:00', 30, 15, 0, 8.72, 1, 0),
(CURDATE(), '新泾1路', '沪F67891', 'F02', '1027', '普通', '06:28:00', '06:30:00', '15:30:00', '11:30:00', '12:00:00', 30, 10, 0, 8.83, 0, 0),
(CURDATE(), '新泾1路区间', '沪M77771', 'M01', '1028', '普通', '06:13:00', '06:15:00', '15:15:00', '11:15:00', '11:45:00', 30, 15, 0, 8.95, 0, 0),
(CURDATE(), '上嘉线', '沪N88881', 'N01', '1015', '普通', '05:43:00', '05:45:00', '14:45:00', '10:30:00', '11:00:00', 30, 20, 0, 9.30, 0, 0),
(CURDATE(), '上嘉线', '沪N88882', 'N02', '1029', '普通', '06:13:00', '06:15:00', '15:15:00', '11:30:00', '12:00:00', 30, 15, 0, 8.95, 0, 0),
-- 昨天的考勤数据
(CURDATE() - INTERVAL 1 DAY, '54路', '沪A12345', 'A01', '1001', '普通', '05:30:00', '05:30:00', '14:30:00', '10:00:00', '10:30:00', 30, 15, 0, 9.22, 0, 0),
(CURDATE() - INTERVAL 1 DAY, '54路', '沪A12346', 'A02', '1002', '普通', '06:00:00', '06:00:00', '15:00:00', '11:00:00', '11:25:00', 30, 10, 0, 8.67, 0, 0),
(CURDATE() - INTERVAL 1 DAY, '54路', '沪A12347', 'A03', '1016', '普通', '06:30:00', '06:30:00', '15:30:00', '11:30:00', '12:00:00', 30, 15, 0, 9.00, 0, 0),
(CURDATE() - INTERVAL 1 DAY, '57路', '沪B23456', 'B01', '1003', '普通', '05:45:00', '05:45:00', '14:45:00', '10:30:00', '11:00:00', 30, 20, 0, 9.30, 0, 0),
(CURDATE() - INTERVAL 1 DAY, '57路', '沪B23457', 'B02', '1004', '普通', '06:15:00', '06:15:00', '15:15:00', '11:30:00', '12:00:00', 30, 15, 0, 8.95, 0, 0),
(CURDATE() - INTERVAL 1 DAY, '72路', '沪C34567', 'C01', '1005', '普通', '06:00:00', '06:00:00', '15:00:00', '10:45:00', '11:15:00', 30, 10, 0, 8.87, 0, 0),
(CURDATE() - INTERVAL 1 DAY, '121路', '沪G11111', 'G01', '1007', '普通', '05:30:00', '05:30:00', '14:30:00', '10:00:00', '10:30:00', 30, 15, 0, 9.22, 0, 0),
(CURDATE() - INTERVAL 1 DAY, '158路', '沪H22221', 'H01', '1008', '普通', '05:45:00', '05:45:00', '14:45:00', '10:30:00', '11:00:00', 30, 20, 0, 9.30, 0, 0),
(CURDATE() - INTERVAL 1 DAY, '519路', '沪I33331', 'I01', '1009', '普通', '06:00:00', '06:00:00', '15:00:00', '10:45:00', '11:15:00', 30, 10, 0, 8.87, 0, 0),
(CURDATE() - INTERVAL 1 DAY, '855路', '沪D45678', 'D01', '1010', '普通', '05:30:00', '05:30:00', '14:30:00', '10:00:00', '10:20:00', 30, 15, 0, 8.88, 0, 0),
(CURDATE() - INTERVAL 1 DAY, '855路', '沪D45679', 'D02', '1011', '普通', '06:00:00', '06:00:00', '15:00:00', '11:00:00', '11:30:00', 30, 10, 0, 8.83, 0, 0),
(CURDATE() - INTERVAL 1 DAY, '867路', '沪E56789', 'E01', '1012', '普通', '05:45:00', '05:45:00', '14:45:00', '10:30:00', '11:00:00', 30, 20, 0, 9.30, 0, 0),
(CURDATE() - INTERVAL 1 DAY, '1207路', '沪K55551', 'K01', '1013', '普通', '06:00:00', '06:00:00', '15:00:00', '10:45:00', '11:15:00', 30, 10, 0, 8.87, 0, 0),
(CURDATE() - INTERVAL 1 DAY, '新泾1路', '沪F67890', 'F01', '1014', '普通', '06:00:00', '06:00:00', '15:00:00', '11:00:00', '11:20:00', 30, 15, 0, 8.72, 0, 0),
(CURDATE() - INTERVAL 1 DAY, '上嘉线', '沪N88881', 'N01', '1015', '普通', '05:45:00', '05:45:00', '14:45:00', '10:30:00', '11:00:00', 30, 20, 0, 9.30, 0, 0),
-- 前天的考勤数据
(CURDATE() - INTERVAL 2 DAY, '54路', '沪A12345', 'A01', '1001', '普通', '05:32:00', '05:30:00', '14:30:00', '10:00:00', '10:30:00', 30, 15, 0, 9.22, 1, 0),
(CURDATE() - INTERVAL 2 DAY, '54路', '沪A12346', 'A02', '1002', '普通', '05:58:00', '06:00:00', '15:00:00', '11:00:00', '11:25:00', 30, 10, 0, 8.67, 0, 0),
(CURDATE() - INTERVAL 2 DAY, '57路', '沪B23456', 'B01', '1003', '普通', '05:43:00', '05:45:00', '14:45:00', '10:30:00', '11:00:00', 30, 20, 0, 9.30, 0, 0),
(CURDATE() - INTERVAL 2 DAY, '72路', '沪C34567', 'C01', '1005', '普通', '06:02:00', '06:00:00', '15:00:00', '10:45:00', '11:15:00', 30, 10, 0, 8.87, 1, 0),
(CURDATE() - INTERVAL 2 DAY, '855路', '沪D45678', 'D01', '1010', '普通', '05:28:00', '05:30:00', '14:30:00', '10:00:00', '10:20:00', 30, 15, 0, 8.88, 0, 0),
(CURDATE() - INTERVAL 2 DAY, '867路', '沪E56789', 'E01', '1012', '普通', '05:47:00', '05:45:00', '14:45:00', '10:30:00', '11:00:00', 30, 20, 0, 9.30, 1, 0);

-- ----------------------------
-- 月度考勤汇总测试数据 (上个月)
-- ----------------------------
INSERT INTO `monthly_summary` (`staff_number`, `year`, `month`, `total_work_hours`, `work_days`, `late_count`, `early_leave_count`, `absence_count`, `attendance_symbols`) VALUES
('1001', YEAR(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), MONTH(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), 198.50, 22, 1, 0, 0, '√,√,√,√,√,√,√,√,√,√,√,√,迟,√,√,√,√,√,√,√,√,√'),
('1002', YEAR(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), MONTH(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), 185.20, 21, 2, 1, 1, '√,√,迟,√,√,√,√,×,√,√,√,√,√,迟,√,√,早,√,√,√,√,√'),
('1003', YEAR(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), MONTH(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), 201.30, 22, 0, 0, 0, '√,√,√,√,√,√,√,√,√,√,√,√,√,√,√,√,√,√,√,√,√,√'),
('1004', YEAR(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), MONTH(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), 192.80, 22, 3, 0, 0, '√,迟,√,√,√,√,迟,√,√,√,√,√,√,√,迟,√,√,√,√,√,√,√'),
('1005', YEAR(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), MONTH(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), 195.60, 22, 1, 1, 0, '√,√,√,√,√,√,√,√,迟,√,√,√,√,√,√,早,√,√,√,√,√,√'),
('1010', YEAR(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), MONTH(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), 188.90, 21, 2, 0, 1, '√,√,√,迟,√,√,√,√,√,×,√,√,√,√,迟,√,√,√,√,√,√,√'),
('1011', YEAR(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), MONTH(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), 199.20, 22, 0, 0, 0, '√,√,√,√,√,√,√,√,√,√,√,√,√,√,√,√,√,√,√,√,√,√'),
('1012', YEAR(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), MONTH(DATE_SUB(CURDATE(), INTERVAL 1 MONTH)), 196.50, 22, 1, 0, 0, '√,√,√,√,√,√,√,√,√,√,迟,√,√,√,√,√,√,√,√,√,√,√');
