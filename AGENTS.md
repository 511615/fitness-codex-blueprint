# AGENTS.md

## 1) 项目定位
本仓库用于开发一款 **Android 健身管理 App**。产品核心闭环是：
**计划编排 -> 训练执行 -> 数据记录 -> 训练报告 -> 饮食建议**。

目标用户：
- 健身新手：需要清晰模板与低学习成本。
- 有基础用户：需要动作库、计划编排、记录与趋势分析。
- 目标明确用户：需要增肌/减脂/塑形/体能提升的长期管理。

默认技术栈：
- Kotlin
- Jetpack Compose + Material 3
- MVVM + Repository + UDF
- Room + DataStore
- Hilt
- Coroutines + Flow
- WorkManager
- Health Connect（阶段性接入）

## 2) Codex 在本仓库中的工作方式
Codex 在此仓库中必须遵守以下执行顺序：
1. 先读本文件。
2. 根据当前任务定位到对应的 `specs/*.md`。
3. 如任务属于重复性流程，优先加载 `.agents/skills/` 下对应技能。
4. 先产出实施计划，再修改代码。
5. 每次实现必须补齐验证步骤与结果说明。

如果任务没有对应 SPEC：
- 先不要直接编码。
- 先新增或更新 SPEC，再开始实现。

## 3) 目录约定
推荐目录结构如下：

```text
app/
core/
  common/
  model/
  ui/
  designsystem/
  database/
  datastore/
  network/
feature/
  onboarding/
  home/
  exercise/
  planner/
  workout/
  report/
  nutrition/
  profile/
sync/
specs/
.agents/skills/
```

约束：
- `feature/*` 只放该领域相关的 UI、ViewModel、use case、mapper。
- `core/model` 放跨模块稳定领域模型。
- `core/ui` 与 `core/designsystem` 放通用 UI 组件，不得掺入业务逻辑。
- `sync/` 只放同步、后台任务、数据协调逻辑。
- 页面文档、功能验收与阶段规划统一放 `specs/`。

## 4) 架构约束
### 4.1 UI 层
- 使用 Jetpack Compose。
- 所有页面必须有明确的 `UiState`。
- 使用单向数据流：`Event -> ViewModel -> State -> UI`。
- Composable 不直接访问数据库、网络、DataStore。
- 禁止把复杂业务规则写在 Composable 中。

### 4.2 ViewModel 层
- ViewModel 负责页面状态聚合、交互事件处理、错误态与加载态管理。
- UI 与数据层之间不得出现隐式共享状态。
- 除非有明确收益，不要把简单页面过度拆成多个 ViewModel。

### 4.3 Data 层
- Repository 是数据访问唯一入口。
- 本地优先：训练中关键能力在离线下必须可用。
- 写操作必须考虑同步标记、重试与幂等性。
- 数据模型区分：
  - Local entity
  - DTO
  - Domain model

### 4.4 Domain 层
- 只在业务逻辑明显复用时引入 use case。
- 不为“形式主义架构”而拆分 domain。

## 5) 产品原则
1. **训练中优先级最高**：任何训练执行链路都必须尽量减少点击次数。
2. **动作库优先结构化质量，不盲目追求数量**。
3. **报告必须能让用户看见进步**，而不是只堆原始数据。
4. **饮食建议先做可执行建议，不做伪专业复杂系统**。
5. **卡路里和训练消耗展示为估算值，不制造伪精度**。
6. **先做核心闭环，不提前做社区化复杂功能**。

## 6) 代码规范
### Kotlin
- 开启严格 lint / ktlint / detekt（如项目已接入则必须通过）。
- 优先不可变数据结构。
- 显式命名比缩写更重要。
- 避免超长函数；超过 80 行的函数要先考虑拆分。
- 避免 `Utils`, `Manager`, `Helper` 这种模糊命名。

### Compose
- 每个页面至少拆成：
  - Route
  - Screen
  - 可复用 Section / Card / Row
- 所有页面必须覆盖：
  - Loading
  - Empty
  - Error
  - Content
- 能 Preview 的组件尽量补 Preview。
- 不在 Composable 中直接启动长期协程，使用 `LaunchedEffect` 时要明确 key。

### 命名建议
- `FeatureRoute`
- `FeatureScreen`
- `FeatureUiState`
- `FeatureViewModel`
- `FeatureAction`
- `FeatureEvent`

## 7) 交互与设计规范
- 统一使用 Material 3。
- 默认支持深色模式。
- 触控目标不小于 48dp。
- 重要主按钮每页只保留一个主 CTA。
- 训练执行页必须支持快速输入，优先数字键盘与少步骤交互。
- 所有输入页都要考虑恢复现场与草稿保存。

## 8) 数据与隐私规范
- 身高、体重、体脂、饮食偏好等属于敏感个人数据，必须最小化收集。
- 本地缓存与同步字段要清晰区分。
- 日志中禁止输出用户敏感信息。
- 健康相关结论用“建议/估算/参考”措辞，不输出医疗诊断式文案。

## 9) 测试与验收
每个实现任务至少包含：
- 单元测试：核心 ViewModel / use case / mapper
- UI 状态覆盖：Loading / Empty / Error / Content
- 手动验证步骤
- 与 SPEC 对照的验收结果

完成定义（Definition of Done）：
- 对应 SPEC 中 In Scope 项已完成
- Out of Scope 未被误做
- 编译通过
- 测试通过或说明未覆盖原因
- 关键交互已人工验证
- 更新必要文档

## 10) Git / PR 规范
- 一个 PR 只解决一个阶段内的一个明确问题。
- 提交前自检：编译、测试、lint、基本手测。
- PR 描述必须包含：
  - 背景
  - 变更内容
  - 风险点
  - 验证方式
  - 截图或录屏（如有 UI）

## 11) Codex 输出格式要求
Codex 每次完成任务时，输出必须包含：
1. 读了哪些 SPEC/技能
2. 实施了什么
3. 哪些文件被改动
4. 如何验证
5. 风险和后续建议

## 12) 何时更新本文件
出现以下情况时，应优先更新 `AGENTS.md`：
- Codex 连续两次犯同类错误
- 团队评审反复提出同一条规范意见
- 目录结构或命名规范已稳定
- 某类功能反复需要同样的实施流程

## 13) SPEC 驱动开发规则
- 每个阶段必须先有 SPEC，再有代码。
- 每个 SPEC 至少包含：
  - 背景
  - 目标
  - 范围（In / Out）
  - 页面与交互
  - 数据模型
  - 验收标准
  - 测试要求
  - 风险与依赖
- 如实现与 SPEC 不一致，优先更新 SPEC 并说明原因。

## 14) Skill 使用规则
- 把“会重复发生、步骤稳定、值得复用”的流程抽成 Skill。
- 不要把一次性需求写成 Skill。
- Skill 优先解决：
  - 需求拆解
  - Compose 页面交付
  - 仓库规范修复
  - 发布验收检查

## 15) 当前阶段顺序
按以下阶段推进，不随意跳跃：
1. 基础工程与设计系统
2. 账户与引导流程
3. 动作库与动作详情
4. 周计划与动作编排
5. 训练执行与休息计时
6. 报告与趋势分析
7. 饮食建议
8. 同步、设备接入与发布准备

如需跨阶段开发，必须在任务说明中写明原因与影响范围。
