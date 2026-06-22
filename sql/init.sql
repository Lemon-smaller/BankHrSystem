CREATE DATABASE IF NOT EXISTS bank_hr DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE bank_hr;

DROP TABLE IF EXISTS t_alert;
DROP TABLE IF EXISTS t_training;
DROP TABLE IF EXISTS t_performance;
DROP TABLE IF EXISTS t_attendance;
DROP TABLE IF EXISTS t_attendance_rule;
DROP TABLE IF EXISTS t_user;
DROP TABLE IF EXISTS t_employee;

CREATE TABLE t_employee (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    employee_id VARCHAR(10) NOT NULL UNIQUE COMMENT 'E0001~E0200',
    name VARCHAR(20) NOT NULL,
    department VARCHAR(20) NOT NULL COMMENT '个贷部/存款部/理财部/IT部/风控部/运营部',
    position VARCHAR(20) NOT NULL COMMENT '柜员/客户经理/主管/部门经理',
    hire_date DATE NOT NULL,
    status TINYINT DEFAULT 1 COMMENT '1在职 0离职',
    openid VARCHAR(64) COMMENT '微信openid',
    password VARCHAR(128) NOT NULL,
    role TINYINT DEFAULT 1 COMMENT '1员工 2管理员',
    INDEX idx_dept (department),
    INDEX idx_employee_id (employee_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE t_user (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(20) NOT NULL UNIQUE,
    password VARCHAR(128) NOT NULL,
    employee_id VARCHAR(10),
    role VARCHAR(10) NOT NULL COMMENT 'admin/employee',
    enabled TINYINT DEFAULT 1,
    INDEX idx_user_employee (employee_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE t_attendance (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    employee_id VARCHAR(10) NOT NULL,
    attendance_date DATE NOT NULL,
    check_in_time DATETIME COMMENT '签到时间',
    check_out_time DATETIME COMMENT '签退时间',
    check_in_longitude DECIMAL(10,6) COMMENT '签到经度',
    check_in_latitude DECIMAL(10,6) COMMENT '签到纬度',
    check_out_longitude DECIMAL(10,6) COMMENT '签退经度',
    check_out_latitude DECIMAL(10,6) COMMENT '签退纬度',
    status VARCHAR(10) NOT NULL COMMENT '出勤/迟到/早退/缺勤/出差/请假',
    leave_type VARCHAR(10) COMMENT '事假/病假/年假/调休',
    leave_reason VARCHAR(200),
    leave_status TINYINT DEFAULT 0 COMMENT '0无请假 1待审批 2已批准 3已拒绝',
    UNIQUE KEY uk_emp_date (employee_id, attendance_date),
    INDEX idx_emp_date (employee_id, attendance_date),
    INDEX idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE t_attendance_rule (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    location_name VARCHAR(50) NOT NULL COMMENT '签到点名称',
    longitude DECIMAL(10,6) NOT NULL COMMENT '签到点经度',
    latitude DECIMAL(10,6) NOT NULL COMMENT '签到点纬度',
    allowed_distance_meters INT NOT NULL DEFAULT 300 COMMENT '允许打卡范围(米)',
    work_start_time TIME NOT NULL DEFAULT '09:00:00' COMMENT '上班时间',
    work_end_time TIME NOT NULL DEFAULT '18:00:00' COMMENT '下班时间',
    check_in_start_time TIME NOT NULL DEFAULT '08:00:00' COMMENT '允许签到开始时间',
    check_in_end_time TIME NOT NULL DEFAULT '10:00:00' COMMENT '允许签到结束时间',
    check_out_start_time TIME NOT NULL DEFAULT '17:00:00' COMMENT '允许签退开始时间',
    check_out_end_time TIME NOT NULL DEFAULT '21:00:00' COMMENT '允许签退结束时间',
    enabled TINYINT DEFAULT 1 COMMENT '1启用 0禁用'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE t_performance (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    employee_id VARCHAR(10) NOT NULL,
    record_month VARCHAR(7) NOT NULL COMMENT 'YYYY-MM',
    kpi_score INT NOT NULL COMMENT '0~100',
    sales_amount DECIMAL(12,2) DEFAULT 0 COMMENT '销售额(万元)',
    complaint_count INT DEFAULT 0,
    UNIQUE KEY uk_emp_month (employee_id, record_month),
    INDEX idx_emp_month (employee_id, record_month),
    INDEX idx_record_month (record_month)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE t_training (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    employee_id VARCHAR(10) NOT NULL,
    training_name VARCHAR(50) NOT NULL,
    training_date DATE NOT NULL,
    training_score INT COMMENT '0~100',
    training_type VARCHAR(20) COMMENT '必修/选修/外部',
    INDEX idx_emp_train (employee_id, training_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE t_alert (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    employee_id VARCHAR(10) NOT NULL,
    alert_type VARCHAR(20) NOT NULL COMMENT '连续缺勤/低绩效/投诉超标',
    alert_level VARCHAR(10) NOT NULL COMMENT '高/中/低',
    description VARCHAR(200),
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    handled TINYINT DEFAULT 0,
    INDEX idx_alert_employee (employee_id),
    INDEX idx_alert_handled (handled)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

INSERT INTO t_employee (employee_id, name, department, position, hire_date, status, openid, password, role) VALUES
('E0001', '张明', 'IT部', '部门经理', '2019-03-12', 1, 'E0001', 'admin123', 2),
('E0002', '李娜', '个贷部', '客户经理', '2020-06-18', 1, 'E0002', '123456', 1),
('E0003', '王强', '存款部', '柜员', '2021-04-02', 1, 'E0003', '123456', 1),
('E0004', '赵敏', '理财部', '主管', '2018-11-21', 1, 'E0004', '123456', 1),
('E0005', '陈晨', '风控部', '主管', '2022-01-10', 1, 'E0005', '123456', 1),
('E0006', '刘洋', '运营部', '柜员', '2023-07-15', 1, 'E0006', '123456', 1),
('E0007', '周静', '个贷部', '客户经理', '2021-09-08', 1, 'E0007', '123456', 1),
('E0008', '孙磊', '理财部', '客户经理', '2020-12-30', 1, 'E0008', '123456', 1);

INSERT INTO t_user (username, password, employee_id, role, enabled) VALUES
('admin', 'admin123', 'E0001', 'admin', 1),
('E0001', 'admin123', 'E0001', 'admin', 1),
('E0002', '123456', 'E0002', 'employee', 1),
('E0003', '123456', 'E0003', 'employee', 1),
('E0004', '123456', 'E0004', 'employee', 1),
('E0005', '123456', 'E0005', 'employee', 1),
('E0006', '123456', 'E0006', 'employee', 1),
('E0007', '123456', 'E0007', 'employee', 1),
('E0008', '123456', 'E0008', 'employee', 1);

INSERT INTO t_attendance_rule (location_name, longitude, latitude, allowed_distance_meters, work_start_time, work_end_time, check_in_start_time, check_in_end_time, check_out_start_time, check_out_end_time, enabled) VALUES
('总行办公点', 116.397428, 39.909230, 300, '09:00:00', '18:00:00', '08:00:00', '10:00:00', '17:00:00', '21:00:00', 1);

INSERT INTO t_attendance (employee_id, attendance_date, check_in_time, check_out_time, status, leave_type, leave_reason, leave_status) VALUES
('E0002', '2026-06-01', '2026-06-01 08:52:00', '2026-06-01 18:08:00', '出勤', NULL, NULL, 0),
('E0003', '2026-06-01', '2026-06-01 09:18:00', '2026-06-01 18:03:00', '迟到', NULL, NULL, 0),
('E0004', '2026-06-01', '2026-06-01 08:45:00', '2026-06-01 17:35:00', '早退', NULL, NULL, 0),
('E0005', '2026-06-01', NULL, NULL, '请假', '病假', '身体不适，需休息一天', 1),
('E0006', '2026-06-01', '2026-06-01 08:56:00', '2026-06-01 18:10:00', '出勤', NULL, NULL, 0),
('E0007', '2026-06-01', NULL, NULL, '缺勤', NULL, NULL, 0),
('E0008', '2026-06-01', '2026-06-01 08:50:00', '2026-06-01 18:20:00', '出勤', NULL, NULL, 0),
('E0002', '2026-06-02', '2026-06-02 08:55:00', NULL, '出勤', NULL, NULL, 0),
('E0003', '2026-06-02', '2026-06-02 09:08:00', NULL, '迟到', NULL, NULL, 0);

INSERT INTO t_performance (employee_id, record_month, kpi_score, sales_amount, complaint_count) VALUES
('E0002', '2026-01', 82, 146.50, 1),
('E0002', '2026-02', 84, 155.20, 0),
('E0002', '2026-03', 88, 168.80, 1),
('E0002', '2026-04', 91, 188.60, 0),
('E0002', '2026-05', 89, 172.10, 0),
('E0002', '2026-06', 92, 196.00, 0),
('E0003', '2026-06', 73, 62.30, 2),
('E0004', '2026-06', 86, 143.80, 0),
('E0005', '2026-06', 78, 74.00, 1),
('E0006', '2026-06', 81, 80.20, 0),
('E0007', '2026-06', 58, 52.00, 4),
('E0008', '2026-06', 95, 220.00, 0);

INSERT INTO t_training (employee_id, training_name, training_date, training_score, training_type) VALUES
('E0002', '零售信贷合规培训', '2026-05-08', 92, '必修'),
('E0003', '柜面服务标准化', '2026-05-12', 86, '必修'),
('E0004', '财富管理产品更新', '2026-05-18', 95, '选修'),
('E0005', '反欺诈风险识别', '2026-05-20', 90, '必修'),
('E0006', '运营流程优化工作坊', '2026-05-23', 84, '外部'),
('E0007', '客户投诉沟通技巧', '2026-05-26', 72, '选修'),
('E0008', '高净值客户资产配置', '2026-05-28', 96, '外部');

INSERT INTO t_alert (employee_id, alert_type, alert_level, description, create_time, handled) VALUES
('E0007', '低绩效', '高', '本月 KPI 低于 60，建议安排主管面谈并制定改进计划。', '2026-06-02 09:30:00', 0),
('E0007', '投诉超标', '中', '本月客户投诉 4 次，超过部门阈值。', '2026-06-02 10:10:00', 0),
('E0005', '请假待审', '低', '病假申请等待管理员审批。', '2026-06-01 14:20:00', 0);
