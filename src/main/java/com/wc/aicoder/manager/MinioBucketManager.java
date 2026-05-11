package com.wc.aicoder.manager;

import com.wc.aicoder.config.MinioConfig;
import io.minio.*;
import io.minio.messages.Item;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class MinioBucketManager implements CommandLineRunner {

    @Autowired
    private MinioClient minioClient;
    
    @Autowired
    private MinioConfig minioProperties;

    public static void main(String[] args) {
        // 手动运行时使用
        try {
            MinioConfig config = new MinioConfig();
            config.setEndpoint("http://127.0.0.1:9000");
            config.setAccessKey("minioadmin");
            config.setSecretKey("minioadmin");
            config.setRegion("us-east-1");
            config.setBucket("my-bucket");
            
            MinioClient client = MinioClient.builder()
                    .endpoint(config.getEndpoint())
                    .credentials(config.getAccessKey(), config.getSecretKey())
                    .region(config.getRegion())
                    .build();
            
            MinioBucketManager manager = new MinioBucketManager();
            manager.minioClient = client;
            manager.minioProperties = config;
            
            manager.resetBucket();
        } catch (Exception e) {
            log.error("Error: {}", e.getMessage(), e);
        }
    }

    @Override
    public void run(String... args) throws Exception {
        // 应用启动时自动运行
        startMinioService();
        resetBucket();
    }

    /**
     * 启动 MinIO 服务
     */
    private void startMinioService() {
        try {
            // 检查 MinIO 服务是否已经在运行
            if (!isMinioRunning()) {
                log.info("MinIO 服务未运行，开始启动...");
                // 启动 MinIO 服务
                ProcessBuilder processBuilder = new ProcessBuilder(
                        "minio", "server", "minio-data"
                );
                processBuilder.directory(new java.io.File(System.getProperty("user.dir")));
                processBuilder.inheritIO();
                processBuilder.start();
                
                // 等待 MinIO 服务启动完成
                log.info("等待 MinIO 服务启动...");
                Thread.sleep(5000); // 等待 5 秒，确保服务启动
                
                // 再次检查服务是否启动成功
                if (isMinioRunning()) {
                    log.info("MinIO 服务启动成功");
                } else {
                    log.warn("MinIO 服务启动失败，将尝试继续执行");
                }
            } else {
                log.info("MinIO 服务已经在运行");
            }
        } catch (Exception e) {
            log.warn("启动 MinIO 服务时出错：{}", e.getMessage());
        }
    }

    /**
     * 检查 MinIO 服务是否正在运行
     */
    private boolean isMinioRunning() {
        try {
            // 尝试连接到 MinIO 服务
            minioClient.bucketExists(BucketExistsArgs.builder()
                    .bucket(minioProperties.getBucket())
                    .build());
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    /**
     * 初始化 bucket：如果不存在则创建，并设置策略（不删除已有对象）
     * 修复：之前每次重启都会删除所有对象，导致应用封面截图丢失
     */
    public void resetBucket() {
        try {
            // 检查 bucket 是否存在
            boolean bucketExists = minioClient.bucketExists(BucketExistsArgs.builder()
                    .bucket(minioProperties.getBucket())
                    .build());
            
            if (!bucketExists) {
                // bucket 不存在，创建新 bucket
                minioClient.makeBucket(MakeBucketArgs.builder()
                        .bucket(minioProperties.getBucket())
                        .build());
                log.info("创建 bucket 成功：{}", minioProperties.getBucket());
            } else {
                log.info("bucket 已存在，跳过创建：{}", minioProperties.getBucket());
            }

            // 设置 bucket 策略
            setBucketPolicy();

        } catch (Exception e) {
            log.error("初始化 bucket 失败：{}", e.getMessage(), e);
        }
    }

    /**
     * 设置 bucket 策略，允许公共访问
     */
    private void setBucketPolicy() {
        try {
            String policy = "{\n" +
                    "    \"Version\": \"2012-10-17\",\n" +
                    "    \"Statement\": [\n" +
                    "        {\n" +
                    "            \"Effect\": \"Allow\",\n" +
                    "            \"Principal\": {\"AWS\": [\"*\"]},\n" +
                    "            \"Action\": [\"s3:GetObject\"],\n" +
                    "            \"Resource\": [\"arn:aws:s3:::" + minioProperties.getBucket() + "/*\"]\n" +
                    "        }\n" +
                    "    ]\n" +
                    "}";

            minioClient.setBucketPolicy(SetBucketPolicyArgs.builder()
                    .bucket(minioProperties.getBucket())
                    .config(policy)
                    .build());
            log.info("设置 bucket 策略成功：{}", minioProperties.getBucket());
        } catch (Exception e) {
            log.error("设置 bucket 策略失败：{}", e.getMessage(), e);
        }
    }
}
