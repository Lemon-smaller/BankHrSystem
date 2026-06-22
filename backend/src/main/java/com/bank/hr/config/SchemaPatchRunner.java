package com.bank.hr.config;

import org.springframework.boot.CommandLineRunner;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
public class SchemaPatchRunner implements CommandLineRunner {
    private final JdbcTemplate jdbcTemplate;

    public SchemaPatchRunner(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    @Override
    public void run(String... args) {
        ensureAttendanceRuleColumns();
    }

    private void ensureAttendanceRuleColumns() {
        if (!tableExists("t_attendance_rule")) {
            return;
        }
        ensureColumn("t_attendance_rule", "check_in_start_time",
                "ALTER TABLE t_attendance_rule ADD COLUMN check_in_start_time TIME NOT NULL DEFAULT '08:00:00' COMMENT '允许签到开始时间'");
        ensureColumn("t_attendance_rule", "check_in_end_time",
                "ALTER TABLE t_attendance_rule ADD COLUMN check_in_end_time TIME NOT NULL DEFAULT '10:00:00' COMMENT '允许签到结束时间'");
        ensureColumn("t_attendance_rule", "check_out_start_time",
                "ALTER TABLE t_attendance_rule ADD COLUMN check_out_start_time TIME NOT NULL DEFAULT '17:00:00' COMMENT '允许签退开始时间'");
        ensureColumn("t_attendance_rule", "check_out_end_time",
                "ALTER TABLE t_attendance_rule ADD COLUMN check_out_end_time TIME NOT NULL DEFAULT '21:00:00' COMMENT '允许签退结束时间'");
    }

    private boolean tableExists(String tableName) {
        List<String> tables = jdbcTemplate.queryForList(
                "SELECT TABLE_NAME FROM information_schema.TABLES WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = ?",
                String.class,
                tableName
        );
        return !tables.isEmpty();
    }

    private void ensureColumn(String tableName, String columnName, String alterSql) {
        List<String> columns = jdbcTemplate.queryForList(
                "SELECT COLUMN_NAME FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = ? AND COLUMN_NAME = ?",
                String.class,
                tableName,
                columnName
        );
        if (columns.isEmpty()) {
            jdbcTemplate.execute(alterSql);
        }
    }
}
