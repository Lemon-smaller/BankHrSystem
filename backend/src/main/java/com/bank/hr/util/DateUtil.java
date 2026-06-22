package com.bank.hr.util;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;

public class DateUtil {
    public static final DateTimeFormatter MONTH_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM");

    private DateUtil() {
    }

    public static boolean afterWorkStart(LocalDateTime time) {
        return time.toLocalTime().isAfter(LocalTime.of(9, 0));
    }

    public static boolean beforeWorkEnd(LocalDateTime time) {
        return time.toLocalTime().isBefore(LocalTime.of(18, 0));
    }

    public static LocalDate monthStart(String month) {
        return LocalDate.parse(month + "-01");
    }

    public static LocalDate nextMonthStart(String month) {
        return monthStart(month).plusMonths(1);
    }
}
