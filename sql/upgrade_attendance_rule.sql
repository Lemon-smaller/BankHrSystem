USE bank_hr;

ALTER TABLE t_attendance
    ADD COLUMN check_in_longitude DECIMAL(10,6) COMMENT '签到经度',
    ADD COLUMN check_in_latitude DECIMAL(10,6) COMMENT '签到纬度',
    ADD COLUMN check_out_longitude DECIMAL(10,6) COMMENT '签退经度',
    ADD COLUMN check_out_latitude DECIMAL(10,6) COMMENT '签退纬度';

CREATE TABLE IF NOT EXISTS t_attendance_rule (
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

ALTER TABLE t_attendance_rule
    ADD COLUMN check_in_start_time TIME NOT NULL DEFAULT '08:00:00' COMMENT '允许签到开始时间',
    ADD COLUMN check_in_end_time TIME NOT NULL DEFAULT '10:00:00' COMMENT '允许签到结束时间',
    ADD COLUMN check_out_start_time TIME NOT NULL DEFAULT '17:00:00' COMMENT '允许签退开始时间',
    ADD COLUMN check_out_end_time TIME NOT NULL DEFAULT '21:00:00' COMMENT '允许签退结束时间';

INSERT INTO t_attendance_rule (location_name, longitude, latitude, allowed_distance_meters, work_start_time, work_end_time, check_in_start_time, check_in_end_time, check_out_start_time, check_out_end_time, enabled)
SELECT '总行办公点', 116.397428, 39.909230, 300, '09:00:00', '18:00:00', '08:00:00', '10:00:00', '17:00:00', '21:00:00', 1
WHERE NOT EXISTS (SELECT 1 FROM t_attendance_rule WHERE enabled = 1);
