# Prompt 07 - 饮食建议

你现在是本仓库的实现代理，请严格执行 **SPEC 驱动开发**。

## 先阅读
1. `AGENTS.md`
2. `specs/07-nutrition-spec.md`
3. `.agents/skills/spec-driven-delivery/SKILL.md`
4. `.agents/skills/android-compose-feature/SKILL.md`

## 目标
根据用户身体数据、训练目标和偏好，提供**简洁可执行的饮食建议模块**，包括热量估算、三大营养素建议、基础菜单和食物替换建议。

## 严格范围
### In Scope
- 饮食建议首页
- 热量目标估算
- 三大营养素目标建议
- 饮食偏好与禁忌适配
- 基础餐单建议
- 常见食物替换建议
- 训练日前后饮食建议

### Out of Scope
- 完整记账系统
- 图像识别食物
- AI 营养师对话
- 医疗级建议

## 关键实现要求
1. 所有结论必须使用“建议 / 估算 / 参考”措辞。
2. 不要假装精确；重点是给出可执行建议。
3. 偏好修改后应能即时影响页面展示。
4. 食物替换和餐单建议要易理解、可落地。
5. 模型设计要为后续接真实食物数据库预留空间。

## 推荐页面
- `NutritionHomeScreen`
- `MacroTargetCard`
- `MealSuggestionSection`
- `FoodSwapSection`
- `NutritionPreferenceEditor`

## 数据模型建议
- `NutritionProfile`
- `CalorieTarget`
- `MacroTarget`
- `MealSuggestion`
- `FoodSwap`

## 交付要求
请完成：
- 饮食建议数据层
- 热量与宏量营养素估算逻辑
- 饮食建议 UI
- 偏好编辑与即时生效
- 基础餐单与替换建议
- 关键测试

## 验收标准
以 `specs/07-nutrition-spec.md` 为准，尤其确保：
- 用户能看到与目标一致的建议
- 菜单能反映偏好
- 页面文案明确表达估算边界
- 偏好修改即时生效

## 输出格式
完成后请按以下格式汇报：
1. 读取了哪些文档/技能
2. 实施计划
3. 实际完成内容
4. 改动文件清单
5. 验证命令与结果
6. 风险 / 未完成项
7. 下一步建议（仅限阶段 08 所需准备）
