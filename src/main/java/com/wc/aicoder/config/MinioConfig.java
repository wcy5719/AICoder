package com.wc.aicoder.config;


import io.minio.MinioClient;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
@ConfigurationProperties(prefix = "s3.client")
@Data
public class MinioConfig {

    private String endpoint;//服务端点
    private String accessKey;//访问密钥
    private String secretKey;//秘密密钥

    private String region;//区域

    private String bucket;//存储桶

    private Boolean pathStyleAccess;//是否使用路径访问风格：MinIO必须为true

    @Bean
    public MinioClient minioClient() {

        return MinioClient.builder()
                .endpoint(endpoint)
                .credentials(accessKey,secretKey)
                .region(region)
                .build();
    }
}
