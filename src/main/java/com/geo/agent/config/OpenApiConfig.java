package com.geo.agent.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** OpenAPI 契约入口；可用 openapi-generator 由 /v3/api-docs 生成客户端。 */
@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI geoAgentOpenAPI() {
        return new OpenAPI()
                .info(new Info()
                        .title("GEO Agent API")
                        .description("生成式搜索（GEO）编排与分析接口。契约见 /v3/api-docs。")
                        .version("0.0.1")
                        .license(new License()
                                .name("Apache 2.0")
                                .url("https://www.apache.org/licenses/LICENSE-2.0.html")));
    }
}
