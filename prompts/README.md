# prompts/

本目录存放**可直接交给 Codex 的阶段性任务提示词模板**。

使用方式：
1. 把对应阶段 prompt 原文复制给 Codex。
2. 在 prompt 中明确要求 Codex 先阅读 `AGENTS.md`、对应 `specs/*.md`、以及相关 Skill。
3. 让 Codex 先输出实施计划，再开始编码。
4. 要求 Codex 严格遵守 In Scope / Out of Scope。
5. 要求 Codex 在完成后输出：读了哪些文档、改了哪些文件、如何验证、遗留风险。

建议顺序：
- 01 基础工程与设计系统
- 02 账户与引导流程
- 03 动作库与动作详情
- 04 周计划与动作编排
- 05 训练执行与休息计时
- 06 报告与趋势分析
- 07 饮食建议
- 08 同步、设备接入与发布准备

建议配合 Skills：
- `.agents/skills/spec-driven-delivery`
- `.agents/skills/android-compose-feature`
- `.agents/skills/repo-guardrail-update`
- `.agents/skills/qa-release-readiness`
