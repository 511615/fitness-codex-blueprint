# Prompt 06 - 报告与趋势分析

你现在是本仓库的实现代理，请严格执行 **SPEC 驱动开发**。

## 先阅读
1. `AGENTS.md`
2. `specs/06-reporting-spec.md`
3. `.agents/skills/spec-driven-delivery/SKILL.md`
4. `.agents/skills/android-compose-feature/SKILL.md`

## 目标
把历史训练与身体数据转化为用户能理解的**进步反馈系统**，至少覆盖周报、月报、关键动作趋势、体重趋势、训练完成率和 PR 展示。

## 严格范围
### In Scope
- 报告首页
- 周报
- 月报
- 关键动作趋势
- 体重趋势
- 训练完成率
- PR 识别与展示
- 训练量统计
- 基础图表

### Out of Scope
- AI 深度分析
- 社区排行榜
- 教练端对比
- 复杂 BI 系统

## 关键实现要求
1. 统计必须基于训练结果，而不是计划表。
2. 报告首页要先显示最高价值指标，不要做信息堆砌。
3. 图表要清晰，不追求炫技。
4. PR 识别逻辑要可测试、可解释。
5. 支持基本的时间范围切换。

## 推荐页面
- `ReportHomeScreen`
- `WeeklySummaryTab`
- `MonthlySummaryTab`
- `ExerciseProgressTab`
- `BodyTrendTab`
- `PRHistorySection`

## 数据模型建议
- `WeeklySummary`
- `MonthlySummary`
- `VolumeStat`
- `ExerciseTrendPoint`
- `BodyWeightEntry`
- `PersonalRecord`

## 交付要求
请完成：
- 报告聚合逻辑
- 周报 / 月报 UI
- 至少一个动作趋势图
- 体重记录与趋势图
- PR 识别与展示
- 关键统计测试

## 验收标准
以 `specs/06-reporting-spec.md` 为准，尤其确保：
- 能生成周报 / 月报
- 能展示至少一个关键动作趋势
- 能管理体重记录
- PR 可识别并展示

## 输出格式
完成后请按以下格式汇报：
1. 读取了哪些文档/技能
2. 实施计划
3. 实际完成内容
4. 改动文件清单
5. 验证命令与结果
6. 风险 / 未完成项
7. 下一步建议（仅限阶段 07 所需准备）
