---
name: qa-release-readiness
description: 当任务是在某个阶段完成后做验收、回归、发布前检查或质量门禁检查时触发。适用于功能对照 SPEC 验收、测试清单补全、风险汇总与发布 readiness 评估。
---

# 目的
保证每个阶段都能形成可 review、可测试、可发布的增量。

# 检查清单
1. 对照 SPEC 检查 In Scope 是否完成。
2. 确认 Out of Scope 未被误做。
3. 编译、测试、lint 是否通过。
4. 关键页面是否覆盖 Loading / Empty / Error / Content。
5. 是否补充必要截图、录屏、验证说明。
6. 是否记录已知风险与后续阶段依赖。

# 输出模板
- 对照的 SPEC
- 完成项
- 未完成项
- 风险项
- 建议是否可以合并 / 发布 / 继续补齐
