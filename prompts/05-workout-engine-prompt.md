# Prompt 05 - 训练执行与休息计时

你现在是本仓库的实现代理，请严格执行 **SPEC 驱动开发**。

## 先阅读
1. `AGENTS.md`
2. `specs/05-workout-engine-spec.md`
3. `.agents/skills/spec-driven-delivery/SKILL.md`
4. `.agents/skills/android-compose-feature/SKILL.md`

## 目标
实现健身 App 的高频核心链路：**开始训练 -> 记录每组 -> 休息倒计时 -> 完成总结**。

## 严格范围
### In Scope
- 首页今日训练入口
- 训练执行页
- 每组记录输入
- 临时加组 / 跳过动作 / 替换动作
- 组间休息倒计时
- 训练中进度显示
- 训练完成总结页
- 训练记录持久化
- 中断恢复

### Out of Scope
- 手表联动
- 实时动作识别
- 语音输入
- 高级 AI 教练交互

## 关键实现要求
1. 这是留存关键页面，必须优先优化交互路径和输入速度。
2. 记录每组时应尽量少点击、少跳转。
3. 完成一组后可自动触发休息计时。
4. 休息弹层支持 `+15 秒 / -15 秒 / 跳过休息`。
5. 训练中断后可恢复现场。
6. 训练总结中的卡路里必须表述为估算值。
7. 报告模块后续必须能读取本阶段产生的数据。

## 推荐页面 / 组件
- `TodayWorkoutEntryCard`
- `WorkoutSessionScreen`
- `SetLoggingRow`
- `RestTimerSheet`
- `WorkoutCompleteScreen`

## 数据模型建议
- `WorkoutSession`
- `SessionExercise`
- `SetRecord`
- `RestTimerRecord`
- `WorkoutSummary`
- `PersonalRecordCandidate`

## 交付要求
请完成：
- 从计划发起训练
- 训练状态机
- 每组记录输入 UI
- 休息计时
- 中断恢复
- 完成总结
- 训练记录持久化
- 关键测试

## 验收标准
以 `specs/05-workout-engine-spec.md` 为准，尤其确保：
- 用户能完整完成一次训练
- 每组数据可保存
- 休息计时正常
- 训练总结可展示
- 训练记录可供阶段 06 使用

## 输出格式
完成后请按以下格式汇报：
1. 读取了哪些文档/技能
2. 实施计划
3. 实际完成内容
4. 改动文件清单
5. 验证命令与结果
6. 风险 / 未完成项
7. 下一步建议（仅限阶段 06 所需准备）
