# Prompt 01 - 基础工程与设计系统

你现在是本仓库的实现代理，请严格执行 **SPEC 驱动开发**。

## 先阅读
1. `AGENTS.md`
2. `specs/01-foundation-spec.md`
3. `.agents/skills/spec-driven-delivery/SKILL.md`
4. `.agents/skills/android-compose-feature/SKILL.md`

## 目标
实现 Android 健身管理 App 的**基础工程骨架与设计系统底座**，为后续所有功能提供统一的架构、导航、主题和通用状态能力。

## 严格范围
### In Scope
- Android 项目初始化与基础依赖接入
- Kotlin + Jetpack Compose + Material 3 基础配置
- Navigation、Hilt、Room、DataStore 依赖骨架
- 目录骨架创建
- 设计系统基础 token（颜色、字体、间距、圆角）
- 通用页面状态容器：Loading / Empty / Error / Content
- 底部导航骨架：首页 / 计划 / 开练 / 报告 / 我的
- 占位页与假数据
- 基础 lint / test / formatting 配置

### Out of Scope
- 任何真实业务逻辑
- 真实登录
- 真实训练记录
- 真实报告图表
- 真实云同步

## 实施要求
1. 先输出一份简洁实施计划，再开始改代码。
2. 所有导航页必须使用统一路由定义。
3. 设计系统组件放在 `core/designsystem`。
4. 所有页面必须至少具备可扩展的 `UiState` 思路。
5. 提供深色模式支持或主题切换预留。
6. 每个占位页都应可运行、可预览。
7. 不要过度模块化；先保证清晰结构和可维护性。

## 期望产出
至少完成以下内容：
- App 工程可运行
- 底部导航骨架
- 5 个主入口占位页
- 通用状态容器组件
- 基础主题与设计 token
- 依赖注入入口骨架
- DataStore / Room 接入预留
- README 或注释中写清当前工程结构

## 文件与结构建议
可按以下方向组织：
- `app/`
- `core/common/`
- `core/ui/`
- `core/designsystem/`
- `core/database/`
- `core/datastore/`
- `feature/home/`
- `feature/planner/`
- `feature/workout/`
- `feature/report/`
- `feature/profile/`

## 验收标准
以 `specs/01-foundation-spec.md` 为准，尤其确保：
- 工程可编译运行
- 底部导航可切换
- 通用状态组件可演示
- 至少一个测试可跑通
- 有明确的验证命令

## 输出格式
完成后请按以下格式汇报：
1. 读取了哪些文档/技能
2. 实施计划
3. 实际完成内容
4. 改动文件清单
5. 验证命令与结果
6. 风险 / 未完成项
7. 下一步建议（仅限阶段 02 所需准备）
