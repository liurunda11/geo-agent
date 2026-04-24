package com.geo.agent;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
/**
 * 应用启动入口。
 *
 * 职责：
 * - 启动 Spring Boot 容器并加载 GEO Agent 全部组件。
 * 输入：
 * - 启动参数 args。
 * 输出：
 * - 运行中的应用上下文。
 * 边界：
 * - 仅负责启动，不承载业务逻辑。
 */
public class GeoAgentApplication {

    /**
     * 职责：应用主函数入口。
     * 输入：命令行参数 args。
     * 输出：无（启动应用）。
     * 边界：异常交由 Spring Boot 启动机制处理。
     */
    public static void main(String[] args) {
        SpringApplication.run(GeoAgentApplication.class, args);
    }
}
