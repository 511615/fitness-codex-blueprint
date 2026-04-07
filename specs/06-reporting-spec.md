# SPEC 06 - 报告与趋势分析

## 目标
把训练与身体数据转化为可理解、可行动的反馈，帮助用户看到进步并持续使用 App。

## In Scope
- 周报
- 月报
- 关键动作趋势
- 体重趋势
- 训练完成率
- PR 识别与展示
- 训练量统计
- 基础图表

## Out of Scope
- AI 深度分析
- 社区排行榜
- 教练端对比分析

## 页面清单
- ReportHomeScreen
- WeeklySummaryTab
- MonthlySummaryTab
- ExerciseProgressTab
- BodyTrendTab
- PRHistorySection

## 核心指标
- 周训练完成率
- 总训练时长
- 总训练量
- 关键动作近 N 次趋势
- 体重变化
- 连续训练天数
- PR 次数

## 数据模型
- WeeklySummary
- MonthlySummary
- VolumeStat
- ExerciseTrendPoint
- BodyWeightEntry
- PersonalRecord

## 交互要求
- 报告首页优先显示高价值摘要。
- 图表信息清晰，不追求复杂视觉炫技。
- 支持按时间范围查看。

## 验收标准
- 系统能基于历史训练记录生成周报/月报。
- 至少 1 个关键动作可展示趋势图。
- 体重记录可新增、编辑、展示趋势。
- PR 自动识别结果可展示。

## 测试要求
- 报告聚合计算测试
- PR 识别测试
- 图表数据映射测试

## 风险与依赖
- 报告质量直接影响留存，需要持续验证哪些指标最有价值。
- 计划数据和训练数据必须分离，统计以训练结果为准。
