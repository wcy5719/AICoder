package com.wc.aicoder.service.impl;

import cn.hutool.core.util.StrUtil;
import cn.hutool.core.util.ZipUtil;
import com.wc.aicoder.exception.BusinessException;
import com.wc.aicoder.exception.ErrorCode;
import com.wc.aicoder.exception.ThrowUtils;
import com.wc.aicoder.service.ProjectDownloadService;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.io.File;
import java.io.FileFilter;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;

@Service
@Slf4j
public class ProjectDownloadServiceImpl implements ProjectDownloadService {

    /*
        需要过滤的文件和目录名称
     */
    private static final Set<String> IGNORED_NAMES = Set.of(
            "node_modules",
            ".git",
            "dist",
            "build",
            ".DS_Store",
            ".env",
            "target",
            ".mvn",
            ".idea",
            ".vscode"
    );

    /*
        需要过滤的文件扩展名
     */
    private static final Set<String> IGNORED_EXTENSIONS = Set.of(
            ".log",
            ".tmp",
            ".cache"
    );



    @Override
    public void downloadProjectAsZip(String projectPath, String downloadFileName, HttpServletResponse response) {
        //校验参数
        ThrowUtils.throwIf(StrUtil.isBlank(projectPath), ErrorCode.PARAMS_ERROR,"项目路径不可以为空");
        ThrowUtils.throwIf(StrUtil.isBlank(downloadFileName),ErrorCode.PARAMS_ERROR,"下载文件名不可以为空");
        File projectDir = new File(projectPath);
        ThrowUtils.throwIf( !projectDir.exists(),ErrorCode.PARAMS_ERROR,"项目路径不存在");
        ThrowUtils.throwIf( !projectDir.isDirectory(),ErrorCode.PARAMS_ERROR,"项目路径不是一个目录");
        log.info("开始打包下载目录：{} -> {}.zip",projectPath,downloadFileName);

        //设置HTTP响应请求头
        response.setStatus(HttpServletResponse.SC_OK);
        response.setContentType("application/zip");
        response.addHeader("Content-Disposition",String.format("attachment; filename=\"%s.zip\"",downloadFileName));

        //然后使用一个过滤器进行过滤
        FileFilter filter = file -> isPathAllowed(projectDir.toPath(),file.toPath());
        try{
            //再使用现成的包直接压缩输出到响应中
            ZipUtil.zip(response.getOutputStream(), StandardCharsets.UTF_8,false,filter,projectDir);
            log.info("打包下载项目成功:{} -> {}.zip",projectPath,downloadFileName);
        }catch(IOException e){

            log.error("打包下载项目失败",e);
            throw new BusinessException(ErrorCode.SYSTEM_ERROR,"打包下载项目失败");
        }
    }

    /*
        自定义的一个辅助方法：用于检验路径是否允许在压缩包中
     */
    private boolean isPathAllowed(Path projectDir, Path file){

        Path relativePath = projectDir.relativize(file);

        for(Path part : relativePath){

            String partName = part.toString();

            if(IGNORED_NAMES.contains(partName)){

                return false;
            }

            if(IGNORED_EXTENSIONS.stream().anyMatch(ext -> partName.toLowerCase().endsWith(ext))){

                return false;
            }
        }
        return true;
    }

}
