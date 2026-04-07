# Prompt 02 - 账户与引导流程

你现在是本仓库的实现代理，请严格执行 **SPEC 驱动开发**。

## 先阅读
1. `AGENTS.md`
2. `specs/02-onboarding-auth-spec.md`
3. `.agents/skills/spec-driven-delivery/SKILL.md`
4. `.agents/skills/android-compose-feature/SKILL.md`

## 目标
实现用户首次进入 App 的**最小闭环**：欢迎、引导、多步表单、资料保存、摘要生成，并确保重启后可恢复。

## 严格范围
### In Scope
- Splash / Welcome / Onboarding 多步流程
- 访客模式或本地匿名进入
- 基础资料录入
- 目标、训练经验、器械条件、饮食偏好录入
- 表单校验
- 草稿保存与恢复
- 完成后进入首页，并展示推荐摘要

### Out of Scope
- 第三方登录
- 云端账号体系
- AI 智能推荐引擎
- 复杂社交资料

## 关键实现要求
1. 多步表单必须支持上一步 / 下一步。
2. 必填项必须校验，并提供用户可理解的错误提示。
3. 资料和草稿必须落地本地存储。
4. 完成引导后能在首页读取用户目标和基础摘要。
5. 中断应用后可恢复未完成引导进度。
6. 健康/身体数据属于敏感信息，不要在日志中输出。

## 推荐页面
- `SplashScreen`
- `WelcomeScreen`
- `OnboardingGoalScreen`
- `OnboardingBodyInfoScreen`
- `OnboardingTrainingProfileScreen`
- `OnboardingEquipmentScreen`
- `OnboardingDietPreferenceScreen`
- `OnboardingSummaryScreen`

## 数据模型建议
- `UserProfile`
- `BodyMetrics`
- `GoalProfile`
- `EquipmentProfile`
- `DietPreference`
- `OnboardingDraft`

## 交付要求
请完成：
- 多步引导 UI
- ViewModel 与状态管理
- 本地持久化
- 关键校验
- 草稿恢复
- 首页读取用户摘要
- 至少必要的单元测试

## 验收标准
以 `specs/02-onboarding-auth-spec.md` 为准，尤其确保：
- 可完整走通
- 重启可恢复
- 首页可读取用户目标
- 明显异常值被拦截

## 输出格式
完成后请按以下格式汇报：
1. 读取了哪些文档/技能
2. 实施计划
3. 实际完成内容
4. 改动文件清单
5. 验证命令与结果
6. 风险 / 未完成项
7. 下一步建议（仅限阶段 03 所需准备）
