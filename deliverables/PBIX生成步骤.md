# PBIX 生成步骤

Power BI Desktop 路径：

`D:\Hadoop\View\bin\PBIDesktop.exe`

数据源目录：

`D:\Work\projects\Bank-hr-system\analysis-output`

## 一键打开

双击运行：

`deliverables/open_powerbi_bankhr.cmd`

## 导入数据

1. Power BI Desktop 打开后，选择“获取数据”。
2. 选择“文本/CSV”。
3. 依次导入以下文件：
   - `employees.csv`
   - `attendance.csv`
   - `performance.csv`
   - `training.csv`
   - `absence_alerts.csv`
   - `collaboration_pagerank.csv`
4. 如果中文乱码，编码选择 `65001: Unicode (UTF-8)`。
5. 加载后，在“模型”视图建立关系：
   - `employees[employee_id]` -> `attendance[employee_id]`
   - `employees[employee_id]` -> `performance[employee_id]`
   - `employees[employee_id]` -> `training[employee_id]`
   - `employees[employee_id]` -> `absence_alerts[employee_id]`
   - `employees[employee_id]` -> `collaboration_pagerank[employee_id]`

## 新建度量

在 Power BI 的“建模 -> 新建度量值”中，按 `BankHR-DAX-Measures.txt` 添加度量。

## 仪表盘页面

建议建立 5 页：

1. 人员总览：员工总数、在职员工数、部门人数占比、岗位分布。
2. 考勤分析：月度考勤热力图、部门出勤率/迟到率/缺勤率对比。
3. 绩效分析：月度 KPI 趋势、KPI 与销售额散点图、销售额排名。
4. 培训效果：培训前后 KPI 变化、课程参加人数、培训成绩与提升关系。
5. 预警大屏：连续缺勤预警数、预警表格、PageRank Top 10 核心协作人员。

## 保存为 PBIX

完成页面后，点击：

`文件 -> 另存为 -> BankHR-PowerBI.pbix`

推荐保存到：

`D:\Work\projects\Bank-hr-system\deliverables\BankHR-PowerBI.pbix`

