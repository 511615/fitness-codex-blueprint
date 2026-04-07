---
name: repo-guardrail-update
description: 当任务是“把反复出现的评审意见、架构修正或目录规则固化到仓库规则中”时触发。适用于更新 AGENTS.md、补充 SPEC 约束、修复命名与目录漂移。
---

# 目的
把一次性的口头纠错变成可持续规则，减少 Codex 重复犯错。

# 执行步骤
1. 先定位问题属于哪一类：
   - 架构规则
   - 目录规则
   - 命名规范
   - 测试/PR 规范
   - SPEC 缺口
2. 如果规则长期有效：更新 `AGENTS.md`。
3. 如果规则仅限某阶段：更新对应 `specs/*.md`。
4. 如果需要重复执行的流程：新增或更新 `.agents/skills/*/SKILL.md`。

# 输出要求
- 说明为什么此规则应被持久化。
- 说明规则落在 AGENTS、SPEC 还是 Skill。
- 避免把一次性需求塞进 AGENTS.md。
