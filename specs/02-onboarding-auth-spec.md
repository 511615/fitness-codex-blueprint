# SPEC 02 - 账户与引导流程

## 目标
完成用户首次进入 App 的最小闭环，采集生成训练建议所需的核心信息，并落地本地持久化。

## In Scope
- 欢迎页 / 启动页
- 登录占位（可为匿名登录、本地访客模式，后续再扩展真实账号）
- 引导流程多步表单
- 用户基础资料本地保存
- 目标、训练经验、器械条件、饮食偏好录入
- 根据录入信息生成初始推荐摘要

## Out of Scope
- 第三方登录正式接入
- 云端账号同步
- 智能 AI 推荐引擎

## 页面清单
- SplashScreen
- WelcomeScreen
- OnboardingGoalScreen
- OnboardingBodyInfoScreen
- OnboardingTrainingProfileScreen
- OnboardingEquipmentScreen
- OnboardingDietPreferenceScreen
- OnboardingSummaryScreen

## 核心字段
- 性别（可选）
- 年龄
- 身高
- 体重
- 目标：增肌 / 减脂 / 塑形 / 体能 / 维持
- 训练水平：新手 / 进阶 / 高级
- 每周可训练天数
- 单次训练时长
- 训练场景：健身房 / 居家 / 混合
- 器械条件
- 饮食偏好与禁忌

## 交互要求
- 支持上一步 / 下一步
- 关键字段做输入校验
- 未完成中断后可恢复草稿
- 完成后进入首页并显示推荐结果摘要

## 数据模型
- UserProfile
- BodyMetrics
- GoalProfile
- EquipmentProfile
- DietPreference
- OnboardingDraft

## 验收标准
- 用户能完整走完引导并保存资料。
- 重启 App 后资料仍可恢复。
- 首页可以读取到用户目标与昵称/默认称呼。
- 关键字段校验合理，不出现明显异常值。

## 测试要求
- ViewModel 状态流转测试
- 表单校验测试
- 草稿恢复测试

## 风险与依赖
- 字段过多会降低完成率，第一版只保留高价值字段。
- 真实账号体系后续可能改动，但本地模型应尽量稳定。
