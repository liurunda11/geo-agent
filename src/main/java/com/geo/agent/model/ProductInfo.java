package com.geo.agent.model;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

/**
 * 产品信息模型。
 *
 * 职责：
 * - 统一承载产品画像与待优化内容素材。
 * 输入：
 * - 来自对话收集和分析请求的产品基础字段。
 * 输出：
 * - 作为分析、竞品和优化服务的共同事实输入。
 * 边界：
 * - 仅承担数据校验与承载，不参与业务推理。
 */
@Data
public class ProductInfo {
    @NotBlank(message = "name must not be blank")
    private String name;
    @NotBlank(message = "category must not be blank")
    private String category;
    @NotBlank(message = "positioning must not be blank")
    private String positioning;
    @NotBlank(message = "targetUsers must not be blank")
    private String targetUsers;
    private String productInfo;
    private String content;
}
