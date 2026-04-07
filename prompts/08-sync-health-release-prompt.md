# Prompt 08 - 同步、设备接入与发布准备

你现在是本仓库的实现代理，请严格执行 **SPEC 驱动开发**。

## 先阅读
1. `AGENTS.md`
2. `specs/08-sync-health-release-spec.md`
3. `.agents/skills/spec-driven-delivery/SKILL.md`
4. `.agents/skills/qa-release-readiness/SKILL.md`
5. `.agents/skills/repo-guardrail-update/SKILL.md`

## 目标
为 App 从本地单机版走向可同步、可接设备、可发布的版本打基础，包括同步状态框架、Health Connect 最小接入、权限说明、数据导出和发布检查。

## 严格范围
### In Scope
- 本地数据同步框架
- 同步状态字段与重试机制
- Health Connect 最小接入
- 权限说明页
- 数据导出基础能力
- 通知与提醒基础设施
- 发布检查清单

### Out of Scope
- 多设备复杂冲突解决
- 全量商业化后端
- 穿戴设备深度联动
- 复杂同步合并算法

## 关键实现要求
1. 同步任务不得阻塞训练主链路。
2. 同步失败必须可重试，且不破坏本地数据。
3. Health Connect 权限请求必须在合适上下文中触发。
4. 权限说明和隐私边界必须可见。
5. 发布前检查清单要可执行，而不是空文档。
6. 若发现仓库级规范需要更新，请同步更新 `AGENTS.md` 或相关 Skill。

## 推荐页面 / 组件
- `DataAndDeviceScreen`
- `HealthPermissionScreen`
- `SyncStatusSection`
- `ExportDataSection`
- `ReleaseReadinessChecklist`

## 数据模型建议
- `SyncState`
- `SyncQueueItem`
- `HealthConnectionStatus`
- `ExportJob`

## 交付要求
请完成：
- 同步状态框架
- 至少一种数据同步演示链路
- Health Connect 最小接入或清晰接口预留
- 数据与设备状态页
- 导出能力基础实现
- 发布检查单
- 必要测试

## 验收标准
以 `specs/08-sync-health-release-spec.md` 为准，尤其确保：
- 数据具备同步状态标记
- 至少完成 1~2 类健康数据接入演示或接口打通
- 用户可查看设备与数据状态
- 发布检查单可用于验收

## 输出格式
完成后请按以下格式汇报：
1. 读取了哪些文档/技能
2. 实施计划
3. 实际完成内容
4. 改动文件清单
5. 验证命令与结果
6. 风险 / 未完成项
7. 发布前还需补哪些工作
