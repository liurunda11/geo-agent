package com.geo.agent.model;

import java.util.ArrayList;
import java.util.List;
import lombok.Data;

/**
 * Skill 执行上下文。
 *
 * 职责：
 * - 承载执行前的角色提示、技能选择与模板参考信息。
 * 输入：
 * - 技能编排服务根据任务类型和业务上下文生成。
 * 输出：
 * - 供分析师/优化师执行前注入提示与记录链路使用。
 * 边界：
 * - 仅封装上下文，不触发实际模型调用。
 */
@Data
public class SkillExecutionContext {
    private String rolePrompt;
    private String ragHint;
    private String guidancePrompt;
    private List<String> selectedSkills = new ArrayList<>();
}
