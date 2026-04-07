# SPEC 01 - 基础工程与设计系统

## 目标
建立可持续开发的 Android 工程骨架，确保后续功能都在统一架构、统一样式和统一测试约束下推进。

## In Scope
- Android 项目初始化
- Compose + Material 3 基础配置
- Hilt / Room / DataStore / Navigation 依赖接入
- 目录骨架创建
- 设计系统基础 token（颜色、字体、间距、圆角）
- 通用页面状态组件：Loading / Empty / Error / Content 容器
- 底部导航骨架：首页 / 计划 / 开练 / 报告 / 我的
- 假数据占位页
- 基础 lint / 测试 / 格式化配置

## Out of Scope
- 真实业务功能
- 真实登录流程
- 真实数据库表
- 真实图表与同步

## 页面清单
- AppShell
- BottomNavScaffold
- HomePlaceholderScreen
- PlannerPlaceholderScreen
- WorkoutPlaceholderScreen
- ReportPlaceholderScreen
- ProfilePlaceholderScreen

## 关键实现要求
- 所有导航页使用统一 `AppRoute` 定义。
- 设计系统放在 `core/designsystem`。
- 所有页面都能预览。
- 支持深色模式。
- 为后续平板适配预留响应式能力。

## 数据模型
- AppDestination
- UiText
- AppError
- ThemePreference

## 验收标准
- 工程可编译运行。
- 底部导航可切换。
- 主题可切换或至少预留接口。
- 通用状态组件可在至少一个占位页演示。
- CI 或本地命令可完成编译与测试。

## 测试要求
- 至少覆盖导航状态与一个通用状态组件。
- 记录编译命令与测试命令。

## 风险与依赖
- 过早引入复杂模块化会拖慢进度，先保持可读结构。
- 设计系统不要一次定义过细，先覆盖主要组件。
