# Prompt 03 - 动作库与动作详情

你现在是本仓库的实现代理，请严格执行 **SPEC 驱动开发**。

## 先阅读
1. `AGENTS.md`
2. `specs/03-exercise-library-spec.md`
3. `.agents/skills/spec-driven-delivery/SKILL.md`
4. `.agents/skills/android-compose-feature/SKILL.md`

## 目标
实现健身 App 的**结构化动作库系统**，包括动作列表、搜索、筛选、详情、收藏、最近使用，以及基础种子数据导入。

## 严格范围
### In Scope
- 动作库列表页
- 搜索
- 多维筛选
- 动作详情页
- 收藏状态
- 最近使用记录
- 替代动作展示
- 本地种子数据导入

### Out of Scope
- 后台 CMS
- 社区上传动作
- 复杂在线视频流
- 大规模远程动作同步

## 关键实现要求
1. 动作模型必须稳定、可复用，供后续计划页直接引用。
2. 至少支持 3 个维度组合筛选。
3. 详情页结构必须完整，即使媒体先用占位资源也要预留字段。
4. 收藏与最近使用必须持久化。
5. 不要只做 UI 假数据；要形成可查询的数据访问链路。

## 推荐页面
- `ExerciseLibraryScreen`
- `ExerciseFilterSheet`
- `ExerciseDetailScreen`
- `FavoriteExercisesScreen`（时间不足可延后，但请预留入口）

## 数据模型建议
- `Exercise`
- `ExerciseTag`
- `MuscleGroup`
- `EquipmentType`
- `ExerciseDifficulty`
- `ExercisePattern`
- `ExerciseMedia`
- `ExerciseAlternative`
- `ExerciseFavorite`

## 交付要求
请完成：
- 动作库数据层与 Repository
- 动作列表 UI
- 搜索与筛选逻辑
- 详情页
- 收藏与最近使用
- 种子数据导入方案
- 关键单元测试

## 验收标准
以 `specs/03-exercise-library-spec.md` 为准，尤其确保：
- 支持关键词搜索
- 支持多维筛选
- 详情结构完整
- 收藏与最近使用持久化
- 数据模型可被阶段 04 复用

## 输出格式
完成后请按以下格式汇报：
1. 读取了哪些文档/技能
2. 实施计划
3. 实际完成内容
4. 改动文件清单
5. 验证命令与结果
6. 风险 / 未完成项
7. 下一步建议（仅限阶段 04 所需准备）
