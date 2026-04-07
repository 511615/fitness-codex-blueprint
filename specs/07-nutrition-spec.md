# SPEC 07 - 饮食建议

## 目标
根据用户身体数据、训练目标和基础偏好，给出简洁可执行的热量与营养建议，并生成基础菜单推荐。

## In Scope
- 饮食建议首页
- 热量目标估算
- 三大营养素目标建议
- 饮食偏好与禁忌适配
- 基础餐单建议
- 常见食物替换建议
- 训练日前后吃什么的建议文案

## Out of Scope
- 完整卡路里记账系统
- 图像识别食物
- AI 营养师对话
- 医疗级饮食建议

## 页面清单
- NutritionHomeScreen
- MacroTargetCard
- MealSuggestionSection
- FoodSwapSection
- NutritionPreferenceEditor

## 关键原则
- 用“建议/估算/参考”措辞，不输出医疗化结论。
- 第一版重点是可执行建议，而不是复杂记账。
- 应支持本地化食物命名与替换逻辑。

## 数据模型
- NutritionProfile
- CalorieTarget
- MacroTarget
- MealSuggestion
- FoodSwap

## 验收标准
- 用户能看到与目标一致的热量与宏量营养素建议。
- 菜单建议能反映饮食偏好。
- 页面文案清楚表达估算性质。
- 可从“我的”中修改饮食偏好并即时生效。

## 测试要求
- 热量与宏量建议计算测试
- 偏好过滤测试
- 文案降级与缺省值测试

## 风险与依赖
- 营养建议容易被误解为精准方案，必须在文案中做好边界说明。
- 后续若引入真实食物数据库，数据模型需保持兼容。
