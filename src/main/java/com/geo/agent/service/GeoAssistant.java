package com.geo.agent.service;

import dev.langchain4j.service.MemoryId;
import dev.langchain4j.service.UserMessage;

/**
 * GEO 助手抽象接口。
 *
 * 职责：
 * - 定义统一的对话能力契约。
 * 输入：
 * - sessionId 与 userMessage。
 * 输出：
 * - 助手回复文本。
 * 边界：
 * - 不限定底层实现，可由真实模型或降级实现提供。
 */
public interface GeoAssistant {

    /**
     * 职责：基于会话上下文执行一次对话。
     * 输入：sessionId、userMessage。
     * 输出：assistant 回复文本。
     * 边界：不定义消息持久化策略。
     */
    String chat(@MemoryId String sessionId, @UserMessage String userMessage);
}