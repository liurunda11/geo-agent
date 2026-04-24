package com.geo.agent.model;

import java.time.LocalDateTime;
import java.util.List;
import lombok.Data;

/**
 * 缓存条目模型。
 *
 * 职责：
 * - 表达一条可复用的模板缓存记录。
 * 输入：
 * - 缓存服务写入的 key、分类、内容和标签信息。
 * 输出：
 * - 供缓存查询、命中统计和后续淘汰策略使用。
 * 边界：
 * - 仅描述缓存数据形态，不负责缓存读写行为。
 */
@Data
public class CacheEntry {
    private String key;
    private String category;
    private String type;
    private String content;
    private List<String> tags;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private int usageCount;
}
