package com.wc.aicoder.core.builder;

import cn.hutool.core.util.RuntimeUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.io.File;
import java.sql.Time;
import java.util.concurrent.TimeUnit;

/*
    这里主要是通过命令行构建Vue项目，操作和Trae的过程是差不多的
 */
@Slf4j
@Component
public class VueProjectBuilder {//新建一个Vue项目

    public void buildProjectAsync(String projectPath){

        Thread.ofVirtual().name("vue-builder-" + System.currentTimeMillis())
                .start(()->{
                    try{
                        buildProject(projectPath);
                    }catch (Exception e){
                        log.error("异步构建Vue项目的时候发生异常：{}",e.getMessage(),e);
                    }
                });
    }

    public boolean buildProject(String projectPath){//首先检查路径的项目是否存在，也就是第一个方法是否执行成功
        //如果检查没有问题则进一步进行构建

        File projectDir = new File(projectPath);
        if(!projectDir.exists() || !projectDir.isDirectory()){

            log.error("项目不存在:{}",projectPath);

            return false;
        }

        File packageJsonFile = new File(projectDir,"package.json");
        if(!packageJsonFile.exists() || !packageJsonFile.isFile()){
            // 如果没有package.json文件，检查是否有index.html文件
            File indexHtmlFile = new File(projectDir,"index.html");
            if(indexHtmlFile.exists() && indexHtmlFile.isFile()){
                // 这是一个简单的HTML文件，不是完整的Vue项目
                log.info("发现简单HTML文件，直接使用:{}", projectPath);
                return true;
            }
            return false;
        }

        log.info("开始构建Vue项目:{}",projectPath);

        if(!executeNpmInstall(projectDir)){
            log.error("npm install 执行失败：{}",projectPath);
            return false;
        }

        if(!executeNpmBuild(projectDir)){
            log.error("npm run build执行失败：{}",projectPath);
            return false;
        }
        File disDir = new File(projectDir,"dist");
        if(!disDir.exists() || !disDir.isDirectory()){
            log.error("构建完成但是dist目录未生成：{}",projectPath);
            return false;
        }
        log.info("Vue项目构建完毕,dist目录:{}",projectPath);
        return true;
    }

    private boolean executeNpmInstall(File projectDir){//执行npm安装

        log.info("执行npm install...");
        String command = String.format("%s install",buildCommand("npm"));
        return executeCommand(projectDir,command,300);
    }

    private boolean executeNpmBuild(File projectDir){
        log.info("执行npm run build...");//执行环境中运行

        String command = String.format("%s run build",buildCommand("npm"));
        return executeCommand(projectDir,command,180);
    }

    private String buildCommand(String command){//根据操作系统来使用不同的命令行的格式

        if(isWindow()){

            return command + ".cmd";
        }
        return command;
    }

    private boolean isWindow(){//操作系统检测
        return System.getProperty("os.name").toLowerCase().contains("windows");
    }

    private boolean executeCommand(File workingDir,String command,int timeoutSeconds){//执行命令行命令

        try{

            log.info("在目录中{}中执行命令:{}",workingDir.getAbsolutePath(),command);
            Process process = RuntimeUtil.exec(
                    null,
                    workingDir,
                    command.split("\\s+")
            );

            // 捕获命令输出
            StringBuilder output = new StringBuilder();
            StringBuilder errorOutput = new StringBuilder();
            
            Thread outputThread = new Thread(() -> {
                try (java.io.BufferedReader reader = new java.io.BufferedReader(
                        new java.io.InputStreamReader(process.getInputStream()))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        output.append(line).append("\n");
                    }
                } catch (Exception e) {
                    log.error("读取命令输出失败: {}", e.getMessage());
                }
            });
            
            Thread errorThread = new Thread(() -> {
                try (java.io.BufferedReader reader = new java.io.BufferedReader(
                        new java.io.InputStreamReader(process.getErrorStream()))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        errorOutput.append(line).append("\n");
                    }
                } catch (Exception e) {
                    log.error("读取命令错误输出失败: {}", e.getMessage());
                }
            });
            
            outputThread.start();
            errorThread.start();

            boolean finished = process.waitFor(timeoutSeconds, TimeUnit.SECONDS);
            if(!finished){

                log.error("命令执行超时({}秒),强制终止进程",timeoutSeconds);
                process.destroyForcibly();
                return false;
            }
            
            // 等待输出线程完成
            try {
                outputThread.join(1000);
                errorThread.join(1000);
            } catch (InterruptedException e) {
                log.error("等待输出线程失败: {}", e.getMessage());
            }
            
            // 记录命令输出
            if (!output.toString().isEmpty()) {
                log.info("命令输出:\n{}", output.toString());
            }
            if (!errorOutput.toString().isEmpty()) {
                log.error("命令错误输出:\n{}", errorOutput.toString());
            }
            
            int exitCode = process.exitValue();
            if(exitCode == 0){
                log.info("命令行执行成功:{}",command);
                return true;
            }else{
                log.error("命令行执行失败，退出码:{}",exitCode);
                return false;
            }
        }catch (Exception e){
            log.error("命令行执行失败：{},错误信息：{}",command,e.getMessage(),e);
            return false;
        }
    }
}
