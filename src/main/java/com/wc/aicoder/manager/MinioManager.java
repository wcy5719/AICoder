package com.wc.aicoder.manager;

import com.wc.aicoder.config.MinioConfig;
import io.minio.*;
import io.minio.errors.MinioException;
import io.minio.http.Method;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.io.FileInputStream;
import java.io.InputStream;
import java.util.concurrent.TimeUnit;

@Slf4j
@Component
public class MinioManager {

    private final MinioClient minioClient;
    private final MinioConfig minioProperties;

    public MinioManager(MinioClient minioClient, MinioConfig minioProperties) {
        this.minioClient = minioClient;
        this.minioProperties = minioProperties;
    }

    /**
     * 检查并创建bucket
     */
    private void ensureBucketExists() {
        try {
            boolean exists = minioClient.bucketExists(BucketExistsArgs.builder()
                    .bucket(minioProperties.getBucket())
                    .build());
            if (!exists) {
                minioClient.makeBucket(MakeBucketArgs.builder()
                        .bucket(minioProperties.getBucket())
                        .build());
                log.info("创建MinIO bucket成功: {}", minioProperties.getBucket());
                
                // 设置bucket策略，允许公共访问
                setBucketPolicy();
            }
        } catch (Exception e) {
            log.error("检查/创建bucket失败: {}", e.getMessage(), e);
        }
    }

    /**
     * 设置bucket策略，允许公共访问
     */
    private void setBucketPolicy() {
        try {
            String policy = "{\"Version\": \"2012-10-17\",\"Statement\": [{\"Effect\": \"Allow\",\"Principal\": {\"AWS\": [\"*\"]},\"Action\": [\"s3:GetObject\"],\"Resource\": [\"arn:aws:s3:::" + minioProperties.getBucket() + "/*\"]}]}";
            
            minioClient.setBucketPolicy(SetBucketPolicyArgs.builder()
                    .bucket(minioProperties.getBucket())
                    .config(policy)
                    .build());
            log.info("设置MinIO bucket策略成功: {}", minioProperties.getBucket());
        } catch (Exception e) {
            log.error("设置bucket策略失败: {}", e.getMessage(), e);
        }
    }

    /**
     * 上传文件
     *
     * @param objectName 对象名称（包含路径）
     * @param file       文件
     * @return 文件访问URL，失败返回null
     */
    public String uploadFile(String objectName, File file) {
        try (InputStream inputStream = new FileInputStream(file)) {
            // 确保bucket存在
            ensureBucketExists();
            
            // 上传文件
            minioClient.putObject(
                    PutObjectArgs.builder()
                            .bucket(minioProperties.getBucket())
                            .object(objectName)
                            .stream(inputStream, file.length(), -1)
                            .contentType("image/jpeg")
                            .build());

            log.info("文件上传成功到MinIO: {}", objectName);

            // 返回可直接访问的URL
            return getObjectUrl(objectName);

        } catch (Exception e) {
            log.error("MinIO文件上传失败: {}", e.getMessage(), e);
            return null;
        }
    }

    /**
     * 上传MultipartFile
     *
     * @param objectName 对象名称（包含路径）
     * @param file       MultipartFile
     * @return 文件访问URL，失败返回null
     */
    public String uploadFile(String objectName, MultipartFile file) {
        try (InputStream inputStream = file.getInputStream()) {
            // 确保bucket存在
            ensureBucketExists();
            
            minioClient.putObject(
                    PutObjectArgs.builder()
                            .bucket(minioProperties.getBucket())
                            .object(objectName)
                            .stream(inputStream, file.getSize(), -1)
                            .contentType(file.getContentType())
                            .build());

            log.info("文件上传成功到MinIO: {}", objectName);

            return getObjectUrl(objectName);

        } catch (Exception e) {
            log.error("MinIO文件上传失败: {}", e.getMessage(), e);
            return null;
        }
    }

    /**
     * 获取对象的访问URL（默认有效期为7天）
     *
     * @param objectName 对象名称
     * @return 访问URL
     */
    public String getObjectUrl(String objectName) {
        try {
            // 生成预签名URL，有效期7天
            return minioClient.getPresignedObjectUrl(
                    GetPresignedObjectUrlArgs.builder()
                            .method(Method.GET)
                            .bucket(minioProperties.getBucket())
                            .object(objectName)
                            .expiry(7, TimeUnit.DAYS)
                            .build());
        } catch (Exception e) {
            log.error("获取对象访问URL失败: {}", e.getMessage());
            // 如果无法生成预签名URL，返回相对路径
            return String.format("/%s/%s", minioProperties.getBucket(), objectName);
        }
    }

    /**
     * 获取对象（用于下载）
     *
     * @param objectName 对象名称
     * @return InputStream
     */
    public InputStream getObject(String objectName) {
        try {
            return minioClient.getObject(
                    GetObjectArgs.builder()
                            .bucket(minioProperties.getBucket())
                            .object(objectName)
                            .build());
        } catch (Exception e) {
            log.error("获取MinIO对象失败: {}", e.getMessage(), e);
            return null;
        }
    }

    /**
     * 删除对象
     *
     * @param objectName 对象名称
     * @return 是否成功
     */
    public boolean deleteObject(String objectName) {
        try {
            minioClient.removeObject(
                    RemoveObjectArgs.builder()
                            .bucket(minioProperties.getBucket())
                            .object(objectName)
                            .build());
            log.info("删除MinIO对象成功: {}", objectName);
            return true;
        } catch (Exception e) {
            log.error("删除MinIO对象失败: {}", e.getMessage(), e);
            return false;
        }
    }

    /**
     * 检查对象是否存在
     *
     * @param objectName 对象名称
     * @return 是否存在
     */
    public boolean objectExists(String objectName) {
        try {
            minioClient.statObject(
                    StatObjectArgs.builder()
                            .bucket(minioProperties.getBucket())
                            .object(objectName)
                            .build());
            return true;
        } catch (MinioException e) {
            return false;
        } catch (Exception e) {
            log.error("检查MinIO对象失败: {}", e.getMessage(), e);
            return false;
        }
    }
}