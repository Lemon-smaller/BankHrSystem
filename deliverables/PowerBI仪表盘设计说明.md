# Power BI 仪表盘设计说明

数据源目录：`analysis-output`

建议导入文件：

- `employees.csv`
- `attendance.csv`
- `performance.csv`
- `training.csv`
- `absence_alerts.csv`
- `collaboration_pagerank.csv`
- `hr_stats.csv`

## 页面 1：人员总览

图表：

- 卡片：员工总数，来自 `employees.csv` 的 `employee_id` 去重计数。
- 饼图或环形图：各部门人数占比，字段 `department`。
- 条形图：岗位人数分布，字段 `position`。
- 卡片：在职员工数，字段 `status = 1`。

## 页面 2：考勤分析

图表：

- 矩阵热力图：行 `department`，列 `month`，值为出勤率。
- 柱状图：各部门迟到率、缺勤率对比。
- 表格：员工考勤异常明细，来源 `absence_alerts.csv`。

指标口径：

- 出勤率 = `(出勤 + 出差) / 总考勤记录`
- 迟到率 = `迟到 / 总考勤记录`
- 缺勤率 = `缺勤 / 总考勤记录`

## 页面 3：绩效分析

图表：

- 折线图：月度平均 KPI 趋势，字段 `record_month`、`kpi_score`。
- 散点图：员工 KPI 与销售额分布，字段 `kpi_score`、`sales_amount`。
- 排名条形图：部门销售额排名。
- 矩阵：部门 + 岗位的平均 KPI。

## 页面 4：培训效果

图表：

- 瀑布图：培训前后 KPI 变化，字段 `kpi_delta`。
- 条形图：各课程参加人数，字段 `training_name`。
- 散点图：培训成绩与 KPI 提升关系，字段 `training_score`、`kpi_delta`。

## 页面 5：预警大屏

图表：

- 卡片：连续缺勤预警数量。
- 表格：连续缺勤员工列表，来源 `absence_alerts.csv`。
- 条形图：PageRank Top 10 核心协作人员，来源 `collaboration_pagerank.csv`。
- 表格：低绩效员工关注列表，可由 `performance.csv` 筛选 `kpi_score < 60`。

## 建议 DAX 指标

```DAX
员工总数 = DISTINCTCOUNT(employees[employee_id])

在职员工数 = CALCULATE(DISTINCTCOUNT(employees[employee_id]), employees[status] = 1)

平均KPI = AVERAGE(performance[kpi_score])

销售额合计 = SUM(performance[sales_amount])

投诉次数 = SUM(performance[complaint_count])

培训平均提升 = AVERAGE(training[kpi_delta])

连续缺勤预警数 = COUNTROWS(absence_alerts)
```

