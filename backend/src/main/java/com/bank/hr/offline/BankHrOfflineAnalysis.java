package com.bank.hr.offline;

import java.io.BufferedWriter;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/**
 * Offline demo pipeline for the course requirement.
 * It simulates bank HR data, exports Power BI friendly CSV files, runs
 * attendance/performance/training analytics, and calculates a PageRank-style
 * collaboration score without requiring an external Flink cluster.
 */
public class BankHrOfflineAnalysis {
    private static final String[] DEPARTMENTS = {"个贷部", "存款部", "理财部", "IT部", "风控部", "运营部"};
    private static final String[] POSITIONS = {"柜员", "客户经理", "主管", "部门经理"};
    private static final String[] COURSES = {"零售贷款合规", "柜面服务标准", "财富产品更新", "反欺诈风险识别", "运营流程优化", "客户投诉沟通"};
    private static final int EMPLOYEE_COUNT = 200;
    private static final int MONTH_COUNT = 6;
    private static final int WORKDAYS_PER_MONTH = 22;
    private static final Random RANDOM = new Random(20260622L);

    public static void main(String[] args) throws IOException {
        Path outputDir = args.length > 0 ? Paths.get(args[0]) : Paths.get("analysis-output");
        Files.createDirectories(outputDir);

        LocalDate firstMonth = YearMonth.now().minusMonths(MONTH_COUNT - 1).atDay(1);
        List<EmployeeRow> employees = createEmployees(firstMonth);
        List<AttendanceRow> attendances = createAttendance(employees, firstMonth);
        List<PerformanceRow> performances = createPerformance(employees, firstMonth);
        List<TrainingRow> trainings = createTraining(employees, firstMonth, performances);
        List<AlertRow> alerts = detectContinuousAbsence(attendances);
        List<CollaborationEdge> edges = createCollaborationEdges(employees);
        Map<String, Double> pagerank = calculatePageRank(employees, edges);
        List<StatRow> stats = buildStats(employees, attendances, performances, trainings, pagerank);

        writeEmployees(outputDir.resolve("employees.csv"), employees);
        writeAttendance(outputDir.resolve("attendance.csv"), attendances);
        writePerformance(outputDir.resolve("performance.csv"), performances);
        writeTraining(outputDir.resolve("training.csv"), trainings);
        writeAlerts(outputDir.resolve("absence_alerts.csv"), alerts);
        writeEdges(outputDir.resolve("collaboration_edges.csv"), edges);
        writePageRank(outputDir.resolve("collaboration_pagerank.csv"), employees, pagerank);
        writeStats(outputDir.resolve("hr_stats.csv"), stats);
        writeKafkaJsonLines(outputDir.resolve("bank_hr.jsonl"), employees, attendances, performances, trainings);

        System.out.println("Bank HR offline analysis completed.");
        System.out.println("Output directory: " + outputDir.toAbsolutePath());
        System.out.println("Employees: " + employees.size());
        System.out.println("Attendance rows: " + attendances.size());
        System.out.println("Performance rows: " + performances.size());
        System.out.println("Training rows: " + trainings.size());
        System.out.println("Absence alerts: " + alerts.size());
        System.out.println("Power BI entry file: " + outputDir.resolve("hr_stats.csv").toAbsolutePath());
    }

    private static List<EmployeeRow> createEmployees(LocalDate firstMonth) {
        List<EmployeeRow> rows = new ArrayList<EmployeeRow>();
        for (int i = 1; i <= EMPLOYEE_COUNT; i++) {
            String employeeId = String.format(Locale.ROOT, "E%04d", i);
            String department = DEPARTMENTS[(i - 1) % DEPARTMENTS.length];
            String position = POSITIONS[pickPositionIndex(i)];
            LocalDate hireDate = firstMonth.minusMonths(6 + RANDOM.nextInt(72)).minusDays(RANDOM.nextInt(28));
            rows.add(new EmployeeRow(employeeId, "员工" + String.format(Locale.ROOT, "%03d", i),
                    department, position, hireDate, i % 25 == 0 ? 0 : 1));
        }
        return rows;
    }

    private static int pickPositionIndex(int index) {
        if (index % 50 == 0) {
            return 3;
        }
        if (index % 8 == 0) {
            return 2;
        }
        if (index % 3 == 0) {
            return 1;
        }
        return 0;
    }

    private static List<AttendanceRow> createAttendance(List<EmployeeRow> employees, LocalDate firstMonth) {
        List<AttendanceRow> rows = new ArrayList<AttendanceRow>();
        Set<String> forcedAbsence = new LinkedHashSet<String>();
        for (EmployeeRow employee : employees) {
            if (RANDOM.nextDouble() < 0.08) {
                int month = RANDOM.nextInt(MONTH_COUNT);
                int startDay = 6 + RANDOM.nextInt(12);
                forcedAbsence.add(employee.employeeId + "|" + month + "|" + startDay);
                forcedAbsence.add(employee.employeeId + "|" + month + "|" + (startDay + 1));
                forcedAbsence.add(employee.employeeId + "|" + month + "|" + (startDay + 2));
            }
        }
        for (EmployeeRow employee : employees) {
            for (int m = 0; m < MONTH_COUNT; m++) {
                YearMonth month = YearMonth.from(firstMonth.plusMonths(m));
                for (int d = 1; d <= WORKDAYS_PER_MONTH; d++) {
                    LocalDate date = month.atDay(Math.min(d, month.lengthOfMonth()));
                    String key = employee.employeeId + "|" + m + "|" + d;
                    String status = forcedAbsence.contains(key) ? "缺勤" : randomAttendanceStatus();
                    rows.add(new AttendanceRow(employee.employeeId, employee.department, month.toString(), date, status));
                }
            }
        }
        return rows;
    }

    private static String randomAttendanceStatus() {
        double p = RANDOM.nextDouble();
        if (p < 0.85) return "出勤";
        if (p < 0.93) return "迟到";
        if (p < 0.97) return "缺勤";
        return "出差";
    }

    private static List<PerformanceRow> createPerformance(List<EmployeeRow> employees, LocalDate firstMonth) {
        List<PerformanceRow> rows = new ArrayList<PerformanceRow>();
        for (EmployeeRow employee : employees) {
            int base = departmentBaseScore(employee.department) + positionBonus(employee.position) + RANDOM.nextInt(9) - 4;
            for (int m = 0; m < MONTH_COUNT; m++) {
                String month = YearMonth.from(firstMonth.plusMonths(m)).toString();
                long tenureMonths = Math.max(0, ChronoUnit.MONTHS.between(employee.hireDate, firstMonth.plusMonths(m)));
                int growth = (int) Math.min(6, tenureMonths / 18) + m / 2;
                int score = clamp(base + growth + RANDOM.nextInt(11) - 5, 45, 100);
                double sales = score * departmentSalesFactor(employee.department) * (0.8 + RANDOM.nextDouble() * 0.5);
                int complaints = score < 60 ? 2 + RANDOM.nextInt(3) : (RANDOM.nextDouble() < 0.12 ? 1 : 0);
                rows.add(new PerformanceRow(employee.employeeId, employee.department, employee.position, month,
                        score, round(sales), complaints));
            }
        }
        return rows;
    }

    private static int departmentBaseScore(String department) {
        if ("理财部".equals(department)) return 84;
        if ("个贷部".equals(department)) return 82;
        if ("IT部".equals(department)) return 78;
        if ("风控部".equals(department)) return 76;
        if ("运营部".equals(department)) return 74;
        return 72;
    }

    private static int positionBonus(String position) {
        if ("部门经理".equals(position)) return 5;
        if ("主管".equals(position)) return 3;
        if ("客户经理".equals(position)) return 2;
        return 0;
    }

    private static double departmentSalesFactor(String department) {
        if ("理财部".equals(department)) return 2.25;
        if ("个贷部".equals(department)) return 2.05;
        if ("存款部".equals(department)) return 1.45;
        if ("运营部".equals(department)) return 1.2;
        return 0.95;
    }

    private static List<TrainingRow> createTraining(List<EmployeeRow> employees, LocalDate firstMonth, List<PerformanceRow> performances) {
        Map<String, List<PerformanceRow>> byEmployee = new LinkedHashMap<String, List<PerformanceRow>>();
        for (PerformanceRow row : performances) {
            byEmployee.computeIfAbsent(row.employeeId, key -> new ArrayList<PerformanceRow>()).add(row);
        }
        List<TrainingRow> rows = new ArrayList<TrainingRow>();
        for (EmployeeRow employee : employees) {
            if (RANDOM.nextDouble() < 0.76) {
                int monthOffset = 2 + RANDOM.nextInt(3);
                int score = clamp(68 + RANDOM.nextInt(31) + ("理财部".equals(employee.department) ? 2 : 0), 0, 100);
                double before = averageKpi(byEmployee.get(employee.employeeId), 0, monthOffset);
                double after = averageKpi(byEmployee.get(employee.employeeId), monthOffset, MONTH_COUNT);
                rows.add(new TrainingRow(employee.employeeId, employee.department,
                        COURSES[RANDOM.nextInt(COURSES.length)], firstMonth.plusMonths(monthOffset).plusDays(4 + RANDOM.nextInt(15)),
                        score, score >= 85 ? "必修" : "选修", round(after - before)));
            }
        }
        return rows;
    }

    private static double averageKpi(List<PerformanceRow> rows, int fromInclusive, int toExclusive) {
        if (rows == null || rows.isEmpty()) {
            return 0D;
        }
        double sum = 0D;
        int count = 0;
        for (int i = fromInclusive; i < rows.size() && i < toExclusive; i++) {
            sum += rows.get(i).kpiScore;
            count++;
        }
        return count == 0 ? 0D : sum / count;
    }

    private static List<AlertRow> detectContinuousAbsence(List<AttendanceRow> rows) {
        List<AttendanceRow> sorted = new ArrayList<AttendanceRow>(rows);
        sorted.sort(Comparator.comparing((AttendanceRow row) -> row.employeeId).thenComparing(row -> row.date));
        List<AlertRow> alerts = new ArrayList<AlertRow>();
        String currentEmployee = "";
        int streak = 0;
        LocalDate start = null;
        for (AttendanceRow row : sorted) {
            if (!row.employeeId.equals(currentEmployee)) {
                currentEmployee = row.employeeId;
                streak = 0;
                start = null;
            }
            if ("缺勤".equals(row.status)) {
                if (streak == 0) {
                    start = row.date;
                }
                streak++;
                if (streak == 3) {
                    alerts.add(new AlertRow(row.employeeId, row.department, start, row.date, "连续缺勤预警"));
                }
            } else {
                streak = 0;
                start = null;
            }
        }
        return alerts;
    }

    private static List<CollaborationEdge> createCollaborationEdges(List<EmployeeRow> employees) {
        Map<String, List<EmployeeRow>> groups = new LinkedHashMap<String, List<EmployeeRow>>();
        for (EmployeeRow employee : employees) {
            groups.computeIfAbsent(employee.department, key -> new ArrayList<EmployeeRow>()).add(employee);
        }
        List<CollaborationEdge> edges = new ArrayList<CollaborationEdge>();
        for (List<EmployeeRow> group : groups.values()) {
            for (int i = 0; i < group.size(); i++) {
                EmployeeRow source = group.get(i);
                for (int step = 1; step <= 3; step++) {
                    EmployeeRow target = group.get((i + step) % group.size());
                    if (!source.employeeId.equals(target.employeeId)) {
                        int weight = 1 + RANDOM.nextInt(5) + positionBonus(source.position) / 2 + positionBonus(target.position) / 2;
                        edges.add(new CollaborationEdge(source.employeeId, target.employeeId, source.department, weight));
                    }
                }
            }
        }
        return edges;
    }

    private static Map<String, Double> calculatePageRank(List<EmployeeRow> employees, List<CollaborationEdge> edges) {
        Map<String, Double> rank = new LinkedHashMap<String, Double>();
        Map<String, List<CollaborationEdge>> outgoing = new LinkedHashMap<String, List<CollaborationEdge>>();
        double initial = 1D / employees.size();
        for (EmployeeRow employee : employees) {
            rank.put(employee.employeeId, initial);
            outgoing.put(employee.employeeId, new ArrayList<CollaborationEdge>());
        }
        for (CollaborationEdge edge : edges) {
            outgoing.get(edge.source).add(edge);
        }
        for (int iteration = 0; iteration < 30; iteration++) {
            Map<String, Double> next = new LinkedHashMap<String, Double>();
            for (EmployeeRow employee : employees) {
                next.put(employee.employeeId, 0.15D / employees.size());
            }
            for (Map.Entry<String, List<CollaborationEdge>> entry : outgoing.entrySet()) {
                List<CollaborationEdge> links = entry.getValue();
                if (links.isEmpty()) {
                    continue;
                }
                int totalWeight = links.stream().mapToInt(edge -> edge.weight).sum();
                for (CollaborationEdge edge : links) {
                    double contribution = 0.85D * rank.get(entry.getKey()) * edge.weight / totalWeight;
                    next.put(edge.target, next.get(edge.target) + contribution);
                }
            }
            rank = next;
        }
        return rank;
    }

    private static List<StatRow> buildStats(List<EmployeeRow> employees, List<AttendanceRow> attendances,
                                            List<PerformanceRow> performances, List<TrainingRow> trainings,
                                            Map<String, Double> pagerank) {
        List<StatRow> rows = new ArrayList<StatRow>();
        Map<String, Integer> deptHeadcount = new LinkedHashMap<String, Integer>();
        for (EmployeeRow employee : employees) {
            deptHeadcount.put(employee.department, deptHeadcount.getOrDefault(employee.department, 0) + 1);
        }
        for (Map.Entry<String, Integer> entry : deptHeadcount.entrySet()) {
            rows.add(new StatRow("人员总览", entry.getKey(), "headcount", entry.getValue()));
        }

        Map<String, int[]> attendanceStats = new LinkedHashMap<String, int[]>();
        for (AttendanceRow row : attendances) {
            String key = row.month + "|" + row.department;
            int[] counts = attendanceStats.computeIfAbsent(key, item -> new int[4]);
            counts[0]++;
            if ("出勤".equals(row.status) || "出差".equals(row.status)) counts[1]++;
            if ("迟到".equals(row.status)) counts[2]++;
            if ("缺勤".equals(row.status)) counts[3]++;
        }
        for (Map.Entry<String, int[]> entry : attendanceStats.entrySet()) {
            String[] parts = entry.getKey().split("\\|");
            int[] counts = entry.getValue();
            rows.add(new StatRow("考勤分析", parts[0] + " " + parts[1], "attendance_rate", roundRate(counts[1], counts[0])));
            rows.add(new StatRow("考勤分析", parts[0] + " " + parts[1], "late_rate", roundRate(counts[2], counts[0])));
            rows.add(new StatRow("考勤分析", parts[0] + " " + parts[1], "absence_rate", roundRate(counts[3], counts[0])));
        }

        Map<String, double[]> performanceStats = new LinkedHashMap<String, double[]>();
        for (PerformanceRow row : performances) {
            String key = row.month + "|" + row.department + "|" + row.position;
            double[] values = performanceStats.computeIfAbsent(key, item -> new double[3]);
            values[0] += row.kpiScore;
            values[1] += row.salesAmount;
            values[2]++;
        }
        for (Map.Entry<String, double[]> entry : performanceStats.entrySet()) {
            String[] parts = entry.getKey().split("\\|");
            double[] values = entry.getValue();
            rows.add(new StatRow("绩效分析", parts[0] + " " + parts[1] + " " + parts[2], "avg_kpi", round(values[0] / values[2])));
            rows.add(new StatRow("绩效分析", parts[0] + " " + parts[1] + " " + parts[2], "sales_amount", round(values[1])));
        }

        for (TrainingRow row : trainings) {
            rows.add(new StatRow("培训效果", row.department + " " + row.trainingName, "kpi_delta", row.kpiDelta));
        }

        List<Map.Entry<String, Double>> ranks = new ArrayList<Map.Entry<String, Double>>(pagerank.entrySet());
        ranks.sort(Map.Entry.<String, Double>comparingByValue().reversed());
        for (int i = 0; i < Math.min(20, ranks.size()); i++) {
            rows.add(new StatRow("协作图谱", ranks.get(i).getKey(), "pagerank", round(ranks.get(i).getValue() * 1000)));
        }
        return rows;
    }

    private static void writeEmployees(Path path, List<EmployeeRow> rows) throws IOException {
        try (BufferedWriter writer = writer(path)) {
            writer.write("employee_id,name,department,position,hire_date,status\n");
            for (EmployeeRow row : rows) {
                writer.write(csv(row.employeeId, row.name, row.department, row.position, row.hireDate, row.status));
            }
        }
    }

    private static void writeAttendance(Path path, List<AttendanceRow> rows) throws IOException {
        try (BufferedWriter writer = writer(path)) {
            writer.write("employee_id,department,month,attendance_date,attendance_status\n");
            for (AttendanceRow row : rows) {
                writer.write(csv(row.employeeId, row.department, row.month, row.date, row.status));
            }
        }
    }

    private static void writePerformance(Path path, List<PerformanceRow> rows) throws IOException {
        try (BufferedWriter writer = writer(path)) {
            writer.write("employee_id,department,position,record_month,kpi_score,sales_amount,complaint_count\n");
            for (PerformanceRow row : rows) {
                writer.write(csv(row.employeeId, row.department, row.position, row.month, row.kpiScore, row.salesAmount, row.complaintCount));
            }
        }
    }

    private static void writeTraining(Path path, List<TrainingRow> rows) throws IOException {
        try (BufferedWriter writer = writer(path)) {
            writer.write("employee_id,department,training_name,training_date,training_score,training_type,kpi_delta\n");
            for (TrainingRow row : rows) {
                writer.write(csv(row.employeeId, row.department, row.trainingName, row.trainingDate, row.trainingScore, row.trainingType, row.kpiDelta));
            }
        }
    }

    private static void writeAlerts(Path path, List<AlertRow> rows) throws IOException {
        try (BufferedWriter writer = writer(path)) {
            writer.write("employee_id,department,start_date,end_date,alert_type\n");
            for (AlertRow row : rows) {
                writer.write(csv(row.employeeId, row.department, row.startDate, row.endDate, row.alertType));
            }
        }
    }

    private static void writeEdges(Path path, List<CollaborationEdge> rows) throws IOException {
        try (BufferedWriter writer = writer(path)) {
            writer.write("source,target,department,weight\n");
            for (CollaborationEdge row : rows) {
                writer.write(csv(row.source, row.target, row.department, row.weight));
            }
        }
    }

    private static void writePageRank(Path path, List<EmployeeRow> employees, Map<String, Double> pagerank) throws IOException {
        Map<String, EmployeeRow> byId = new LinkedHashMap<String, EmployeeRow>();
        for (EmployeeRow employee : employees) {
            byId.put(employee.employeeId, employee);
        }
        List<Map.Entry<String, Double>> rows = new ArrayList<Map.Entry<String, Double>>(pagerank.entrySet());
        rows.sort(Map.Entry.<String, Double>comparingByValue().reversed());
        try (BufferedWriter writer = writer(path)) {
            writer.write("employee_id,name,department,pagerank\n");
            for (Map.Entry<String, Double> row : rows) {
                EmployeeRow employee = byId.get(row.getKey());
                writer.write(csv(row.getKey(), employee.name, employee.department, round(row.getValue())));
            }
        }
    }

    private static void writeStats(Path path, List<StatRow> rows) throws IOException {
        try (BufferedWriter writer = writer(path)) {
            writer.write("page,dimension,metric,value\n");
            for (StatRow row : rows) {
                writer.write(csv(row.page, row.dimension, row.metric, row.value));
            }
        }
    }

    private static void writeKafkaJsonLines(Path path, List<EmployeeRow> employees, List<AttendanceRow> attendances,
                                            List<PerformanceRow> performances, List<TrainingRow> trainings) throws IOException {
        try (BufferedWriter writer = writer(path)) {
            for (EmployeeRow row : employees) {
                writer.write(json("employee", row.employeeId, mapOf(
                        "department", row.department, "position", row.position, "hire_date", row.hireDate.toString())));
                writer.newLine();
            }
            for (AttendanceRow row : attendances) {
                writer.write(json("attendance", row.employeeId, mapOf(
                        "department", row.department, "month", row.month, "attendance_date", row.date.toString(), "attendance_status", row.status)));
                writer.newLine();
            }
            for (PerformanceRow row : performances) {
                writer.write(json("performance", row.employeeId, mapOf(
                        "department", row.department, "position", row.position, "record_month", row.month,
                        "kpi_score", row.kpiScore, "sales_amount", row.salesAmount, "complaint_count", row.complaintCount)));
                writer.newLine();
            }
            for (TrainingRow row : trainings) {
                writer.write(json("training", row.employeeId, mapOf(
                        "department", row.department, "training_name", row.trainingName, "training_date", row.trainingDate.toString(),
                        "training_score", row.trainingScore, "kpi_delta", row.kpiDelta)));
                writer.newLine();
            }
        }
    }

    private static BufferedWriter writer(Path path) throws IOException {
        return Files.newBufferedWriter(path, StandardCharsets.UTF_8);
    }

    private static String csv(Object... values) {
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < values.length; i++) {
            if (i > 0) builder.append(',');
            String value = String.valueOf(values[i] == null ? "" : values[i]);
            builder.append('"').append(value.replace("\"", "\"\"")).append('"');
        }
        builder.append('\n');
        return builder.toString();
    }

    private static String json(String type, String employeeId, Map<String, Object> payload) {
        StringBuilder builder = new StringBuilder();
        builder.append("{\"topic\":\"bank_hr\",\"type\":\"").append(type).append("\",\"employee_id\":\"")
                .append(employeeId).append("\",\"payload\":{");
        int index = 0;
        for (Map.Entry<String, Object> entry : payload.entrySet()) {
            if (index++ > 0) builder.append(',');
            builder.append('"').append(entry.getKey()).append("\":");
            Object value = entry.getValue();
            if (value instanceof Number) {
                builder.append(value);
            } else {
                builder.append('"').append(String.valueOf(value).replace("\"", "\\\"")).append('"');
            }
        }
        builder.append("}}");
        return builder.toString();
    }

    private static Map<String, Object> mapOf(Object... values) {
        Map<String, Object> map = new LinkedHashMap<String, Object>();
        for (int i = 0; i < values.length; i += 2) {
            map.put(String.valueOf(values[i]), values[i + 1]);
        }
        return map;
    }

    private static int clamp(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private static double round(double value) {
        return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).doubleValue();
    }

    private static double roundRate(int numerator, int denominator) {
        if (denominator == 0) {
            return 0D;
        }
        return round(numerator * 100D / denominator);
    }

    private static final class EmployeeRow {
        private final String employeeId;
        private final String name;
        private final String department;
        private final String position;
        private final LocalDate hireDate;
        private final int status;

        private EmployeeRow(String employeeId, String name, String department, String position, LocalDate hireDate, int status) {
            this.employeeId = employeeId;
            this.name = name;
            this.department = department;
            this.position = position;
            this.hireDate = hireDate;
            this.status = status;
        }
    }

    private static final class AttendanceRow {
        private final String employeeId;
        private final String department;
        private final String month;
        private final LocalDate date;
        private final String status;

        private AttendanceRow(String employeeId, String department, String month, LocalDate date, String status) {
            this.employeeId = employeeId;
            this.department = department;
            this.month = month;
            this.date = date;
            this.status = status;
        }
    }

    private static final class PerformanceRow {
        private final String employeeId;
        private final String department;
        private final String position;
        private final String month;
        private final int kpiScore;
        private final double salesAmount;
        private final int complaintCount;

        private PerformanceRow(String employeeId, String department, String position, String month, int kpiScore, double salesAmount, int complaintCount) {
            this.employeeId = employeeId;
            this.department = department;
            this.position = position;
            this.month = month;
            this.kpiScore = kpiScore;
            this.salesAmount = salesAmount;
            this.complaintCount = complaintCount;
        }
    }

    private static final class TrainingRow {
        private final String employeeId;
        private final String department;
        private final String trainingName;
        private final LocalDate trainingDate;
        private final int trainingScore;
        private final String trainingType;
        private final double kpiDelta;

        private TrainingRow(String employeeId, String department, String trainingName, LocalDate trainingDate,
                            int trainingScore, String trainingType, double kpiDelta) {
            this.employeeId = employeeId;
            this.department = department;
            this.trainingName = trainingName;
            this.trainingDate = trainingDate;
            this.trainingScore = trainingScore;
            this.trainingType = trainingType;
            this.kpiDelta = kpiDelta;
        }
    }

    private static final class AlertRow {
        private final String employeeId;
        private final String department;
        private final LocalDate startDate;
        private final LocalDate endDate;
        private final String alertType;

        private AlertRow(String employeeId, String department, LocalDate startDate, LocalDate endDate, String alertType) {
            this.employeeId = employeeId;
            this.department = department;
            this.startDate = startDate;
            this.endDate = endDate;
            this.alertType = alertType;
        }
    }

    private static final class CollaborationEdge {
        private final String source;
        private final String target;
        private final String department;
        private final int weight;

        private CollaborationEdge(String source, String target, String department, int weight) {
            this.source = source;
            this.target = target;
            this.department = department;
            this.weight = weight;
        }
    }

    private static final class StatRow {
        private final String page;
        private final String dimension;
        private final String metric;
        private final double value;

        private StatRow(String page, String dimension, String metric, double value) {
            this.page = page;
            this.dimension = dimension;
            this.metric = metric;
            this.value = value;
        }
    }
}
