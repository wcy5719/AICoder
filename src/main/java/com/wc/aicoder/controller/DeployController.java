package com.wc.aicoder.controller;

import com.wc.aicoder.constant.AppConstant;
import com.wc.aicoder.model.enums.CodeGenTypeEnum;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * 部署控制器
 * 处理部署应用的访问请求
 */
@Controller
@RequestMapping("/api/deploy")
public class DeployController {

    private static final Logger logger = LoggerFactory.getLogger(DeployController.class);

    /**
     * 处理部署应用的访问请求
     * @param request HTTP 请求
     * @param response HTTP 响应
     * @return 静态资源响应
     */
    @GetMapping("/**")
    public ResponseEntity<Resource> serveDeployedApp(HttpServletRequest request, HttpServletResponse response) {
        try {
            // 获取请求路径
            String requestUri = request.getRequestURI();
            logger.info("请求 URI: {}", requestUri);
            
            // 移除/api/deploy 前缀
            String pathAfterDeploy = requestUri.substring("/api/deploy/".length());
            logger.info("部署路径：{}", pathAfterDeploy);
            
            // 解析 appId 和资源路径
            String[] pathParts = pathAfterDeploy.split("/");
            String appId = null;
            String resourcePath = "";
            
            // 找到 appId（第一个非空部分）
            for (int i = 0; i < pathParts.length; i++) {
                if (!pathParts[i].isEmpty()) {
                    appId = pathParts[i];
                    // 构建资源路径
                    StringBuilder sb = new StringBuilder();
                    for (int j = i + 1; j < pathParts.length; j++) {
                        if (!pathParts[j].isEmpty()) {
                            sb.append(pathParts[j]);
                            if (j < pathParts.length - 1) {
                                sb.append("/");
                            }
                        }
                    }
                    resourcePath = sb.toString();
                    break;
                }
            }
            
            logger.info("解析得到的 appId: {}", appId);
            logger.info("解析得到的资源路径：{}", resourcePath);
            
            // 如果没有找到appId，返回404
            if (appId == null) {
                System.out.println("未找到appId");
                response.setStatus(HttpServletResponse.SC_NOT_FOUND);
                return null;
            }
            
            // 构建部署目录路径
            String deployDirPathStr = AppConstant.CODE_DEPLOY_ROOT_DIR + File.separator + appId;
            Path deployDirPath = Paths.get(deployDirPathStr);
            System.out.println("尝试的部署目录: " + deployDirPathStr);
            System.out.println("AppConstant.CODE_DEPLOY_ROOT_DIR: " + AppConstant.CODE_DEPLOY_ROOT_DIR);
            
            // 检查部署目录是否存在
            if (!Files.exists(deployDirPath) || !Files.isDirectory(deployDirPath)) {
                System.out.println("部署目录不存在");
                // 列出部署根目录下的所有目录
                File deployRootDir = new File(AppConstant.CODE_DEPLOY_ROOT_DIR);
                if (deployRootDir.exists() && deployRootDir.isDirectory()) {
                    System.out.println("部署根目录存在，列出目录:");
                    File[] deployDirs = deployRootDir.listFiles(File::isDirectory);
                    if (deployDirs != null) {
                        for (File dir : deployDirs) {
                            System.out.println("  - " + dir.getName());
                        }
                    } else {
                        System.out.println("  没有目录");
                    }
                } else {
                    System.out.println("部署根目录不存在或不是目录: " + AppConstant.CODE_DEPLOY_ROOT_DIR);
                }
                
                response.setStatus(HttpServletResponse.SC_NOT_FOUND);
                return null;
            }
            
            System.out.println("找到部署目录: " + deployDirPathStr);
            
            // 如果资源路径为空，默认访问index.html
            if (resourcePath.isEmpty()) {
                resourcePath = "index.html";
                System.out.println("资源路径为空，使用默认值: index.html");
            }
            
            // 构建资源文件路径
            Path resourceFilePath = deployDirPath.resolve(resourcePath);
            System.out.println("尝试的资源文件: " + resourceFilePath.toString());
            
            // 检查资源文件是否存在
            if (!Files.exists(resourceFilePath) || Files.isDirectory(resourceFilePath)) {
                System.out.println("资源文件不存在或是目录");
                // 尝试访问index.html
                resourceFilePath = deployDirPath.resolve("index.html");
                System.out.println("尝试默认index.html: " + resourceFilePath.toString());
                if (!Files.exists(resourceFilePath)) {
                    System.out.println("默认index.html也不存在");
                    response.setStatus(HttpServletResponse.SC_NOT_FOUND);
                    return null;
                }
            }
            
            System.out.println("找到资源文件: " + resourceFilePath.toString());
            
            // 创建文件系统资源
            File resourceFile = resourceFilePath.toFile();
            FileSystemResource resource = new FileSystemResource(resourceFile);
            
            // 确定内容类型
            String contentType = Files.probeContentType(resourceFilePath);
            if (contentType == null) {
                contentType = MediaType.APPLICATION_OCTET_STREAM_VALUE;
            }
            System.out.println("内容类型: " + contentType);
            
            // 返回资源响应
            return ResponseEntity.ok()
                    .contentType(MediaType.parseMediaType(contentType))
                    .header(HttpHeaders.CONTENT_DISPOSITION, "inline; filename=\"" + resourceFile.getName() + "\"")
                    .body(resource);
                    
        } catch (Exception e) {
            e.printStackTrace();
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
            return null;
        }
    }
}
