package com.geo.agent.prompt;

import static org.assertj.core.api.Assertions.assertThat;

import com.geo.agent.model.ProductInfo;
import org.junit.jupiter.api.Test;

class PromptTemplatesTest {

    @Test
    void analysisPromptShouldContainFixedSkeletonAndExtensionSlots() {
        PromptTemplates templates = new PromptTemplates();
        ProductInfo product = new ProductInfo();
        product.setName("测试产品");
        product.setCategory("教育");
        product.setPositioning("AI学习");
        product.setTargetUsers("家长");
        String prompt = templates.analysisPrompt(product, "这是一段测试内容", "运营模板v1");

        assertThat(prompt).contains("固定输出骨架（必须始终存在）");
        assertThat(prompt).contains("reportVersion: \"v2\"");
        assertThat(prompt).contains("diagnosis");
        assertThat(prompt).contains("actionPlan");
        assertThat(prompt).contains("businessGoals");
        assertThat(prompt).contains("priorityMatrix");
        assertThat(prompt).contains("executionPlan");
        assertThat(prompt).contains("extensions");
        assertThat(prompt).contains("audiencePersonaVariants");
        assertThat(prompt).contains("riskAndComplianceChecks");
        assertThat(prompt).contains("channelSpecificToneGuide");
        assertThat(prompt).contains("abTestHypotheses");
        assertThat(prompt).contains("输出 JSON");
        assertThat(prompt).contains("运营模板（高优先级参考");
        assertThat(prompt).contains("不得猜测");
    }
}
