# Prompt 04 - 周计划与动作编排

你现在是本仓库的实现代理，请严格执行 **SPEC 驱动开发**。

## 先阅读
1. `AGENTS.md`
2. `specs/04-planner-spec.md`
3. `.agents/skills/spec-driven-delivery/SKILL.md`
4. `.agents/skills/android-compose-feature/SKILL.md`

## 目标
实现用户从动作库选择动作、配置参数、形成一周训练安排的**计划编排系统**。

## 严格范围
### In Scope
- 周计划总览页
- 每日训练详情
- 从动作库加入计划
- 日内动作排序
- 跨天移动或复制
- 动作参数配置页
- 模板创建与套用
- 复制到下周

### Out of Scope
- 多人共享计划
- 教练远程下发
- 复杂周期化系统
- 高级拖拽交互若代价过高，可先用可用替代方案

## 关键实现要求
1. 计划数据模型必须与训练执行历史解耦。
2. 周视图必须清楚表达训练日与休息日。
3. 从动作库加入动作的路径要短。
4. 历史做过的动作应预留“上次重量建议”能力；若当前仓库还没有历史记录，可先留接口。
5. 如果拖拽实现复杂，可先交付正确的移动/复制逻辑，再补高级手势。

## 推荐页面
- `WeeklyPlannerScreen`
- `DayPlanDetailScreen`
- `AddExerciseToPlanFlow`
- `PlanExerciseConfigScreen`
- `PlanTemplatePickerScreen`

## 数据模型建议
- `WeeklyPlan`
- `PlanDay`
- `PlanExercise`
- `PlanSetScheme`
- `ProgramTemplate`

## 交付要求
请完成：
- 计划数据层
- 周计划总览 UI
- 日计划编辑 UI
- 从动作库加入动作流程
- 参数配置页
- 模板保存/套用/复制
- 首页今日计划摘要接入
- 必要测试

## 验收标准
以 `specs/04-planner-spec.md` 为准，尤其确保：
- 用户能创建一整周计划
- 每天动作可编辑
- 模板可创建并套用
- 首页可显示今日计划摘要

## 输出格式
完成后请按以下格式汇报：
1. 读取了哪些文档/技能
2. 实施计划
3. 实际完成内容
4. 改动文件清单
5. 验证命令与结果
6. 风险 / 未完成项
7. 下一步建议（仅限阶段 05 所需准备）
