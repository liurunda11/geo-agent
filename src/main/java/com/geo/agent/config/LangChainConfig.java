package com.geo.agent.config;

import com.geo.agent.service.CacheService;
import com.geo.agent.service.GeoAssistant;
import com.geo.agent.service.MemoryService;
import com.geo.agent.service.ReActGeoAgent;
import com.geo.agent.skill.CaseTemplateSkill;
import com.geo.agent.skill.GeoProcessSkill;
import com.geo.agent.skill.IntentHandlerSkill;
import com.geo.agent.skill.ResponseBuilderSkill;
import dev.langchain4j.memory.chat.MessageWindowChatMemory;
import dev.langchain4j.model.chat.ChatLanguageModel;
import dev.langchain4j.model.openai.OpenAiChatModel;
import dev.langchain4j.service.AiServices;
import java.time.Duration;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

@Configuration
/**
 * LangChain4j 配置。
 *
 * 职责：
 * - 组装模型、工具、记忆并产出 GeoAssistant Bean。
 * 输入：
 * - Spring 配置项与各业务工具 Bean。
 * 输出：
 * - 可直接被控制层调用的 GeoAssistant。
 * 边界：
 * - 不处理业务流程，仅负责依赖装配和降级策略。
 */
public class LangChainConfig {

    @Value("${langchain4j.doubao.api-key:}")
    private String apiKey;

    @Value("${langchain4j.doubao.endpoint:}")
    private String endpoint;

    @Value("${langchain4j.doubao.model-name:}")
    private String modelName;

    /**
     * 职责：构建 GeoAssistant 主实例。
     * 输入：工具服务、记忆服务与模型配置。
     * 输出：真实模型助手或降级助手实现。
     * 边界：不决定业务回复内容，仅提供调用通道。
     */
    @Bean
    @Primary
    public GeoAssistant geoAssistant(
            ReActGeoAgent reActAgent,
            MemoryService memoryService,
            CacheService cacheService,
            GeoProcessSkill processSkill,
            IntentHandlerSkill intentHandler,
            CaseTemplateSkill caseTemplate,
            ResponseBuilderSkill responseBuilder) {
        if (apiKey == null || apiKey.isBlank() || endpoint == null || endpoint.isBlank()) {
            // 降级模式：用于无外部模型凭据时的开发与接口联调。
            return (sessionId, userMessage) -> {
                memoryService.hydrateShortTermFromLongTerm(sessionId);
                memoryService.addMemory(sessionId, "user", userMessage);
                String answer = "【模拟回复】当前为本地降级模式。已收到：" + userMessage;
                memoryService.addMemory(sessionId, "assistant", answer);
                return answer;
            };
        }

        ChatLanguageModel model = OpenAiChatModel.builder()
                .apiKey(apiKey)
                .baseUrl(endpoint)
                .modelName(modelName)
                .temperature(0.3)
                .timeout(Duration.ofSeconds(120))
                .build();

        // 构建ReAct Agent，注入工具
        GeoAssistant delegate = AiServices.builder(GeoAssistant.class)
                .chatLanguageModel(model)
                .chatMemoryProvider(memoryId -> MessageWindowChatMemory.withMaxMessages(20))
                .tools(reActAgent, processSkill, intentHandler, caseTemplate, responseBuilder, cacheService)
                .build();

        return (sessionId, userMessage) -> {
            memoryService.hydrateShortTermFromLongTerm(sessionId);
            memoryService.addMemory(sessionId, "user", userMessage);
            String promptWithContext = memoryService.buildContextPrompt(sessionId, userMessage);
            String answer = delegate.chat(sessionId, promptWithContext);
            memoryService.addMemory(sessionId, "assistant", answer);
            return answer;
        };
    }
}