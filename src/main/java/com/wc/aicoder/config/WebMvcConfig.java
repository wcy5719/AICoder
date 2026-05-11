package com.wc.aicoder.config;

import com.wc.aicoder.constant.AppConstant;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

/**
 * Web MVC 配置类
 * 配置静态资源映射，让 Spring Boot 能够直接提供部署的静态文件
 */
@Slf4j
@Configuration
public class WebMvcConfig implements WebMvcConfigurer {

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        // 配置默认静态资源
        registry.addResourceHandler("/**")
                .addResourceLocations("classpath:/static/")
                .setCachePeriod(3600);
        
        // 配置部署目录的静态资源映射
        registry.addResourceHandler("/deploy/**")
                .addResourceLocations("file:" + System.getProperty("user.dir") + "/tmp/code_deploy/")
                .setCachePeriod(0);
    }
}
