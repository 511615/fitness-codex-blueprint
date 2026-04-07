# SPEC 08 - 同步、设备接入与发布准备

## 目标
为产品从本地单机版走向可同步、可发布的版本打基础，包括后台同步、健康数据接入、权限管理与发布前质量门禁。

## In Scope
- 本地数据同步框架
- 同步状态字段与重试机制
- Health Connect 接入预研与最小实现
- 权限说明页
- 数据导出基础能力
- 通知与提醒基础设施
- 发布检查清单

## Out of Scope
- 全量商业化基础设施
- 多设备复杂冲突解决
- 穿戴设备深度联动

## 页面清单
- DataAndDeviceScreen
- HealthPermissionScreen
- SyncStatusSection
- ExportDataSection
- ReleaseReadinessChecklist（可为内部调试页或文档）

## 数据模型
- SyncState
- SyncQueueItem
- HealthConnectionStatus
- ExportJob

## 技术要求
- 同步任务不得阻塞训练主链路。
- 同步失败可重试，且不破坏本地数据。
- Health Connect 权限请求要在合适上下文触发。
- 关键隐私说明需可见。

## 验收标准
- 本地数据具备同步状态标记。
- 至少完成 1~2 类健康数据接入演示（如体重、运动记录，按实际依赖决定）。
- 用户可看到数据与设备状态。
- 发布前检查单可用于版本验收。

## 测试要求
- 同步状态机测试
- 权限流程测试
- 导出流程测试

## 风险与依赖
- 权限与设备能力受系统版本影响。
- 真正的冲突合并逻辑不要在第一版做复杂化处理。
