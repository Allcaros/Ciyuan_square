package com.dimension.square.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.info.License;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * Knife4j / OpenAPI 配置
 */
@Configuration
public class Knife4jConfig {

    @Bean
    public OpenAPI customOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("次元广场 API 文档")
                        .version("1.0.0")
                        .description("次元广场后端接口文档")
                        .contact(new Contact().name("Dimension Square").url("https://dimension.square"))
                        .license(new License().name("Apache 2.0")));
    }

}
