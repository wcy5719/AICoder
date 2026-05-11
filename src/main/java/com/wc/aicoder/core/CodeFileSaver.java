package com.wc.aicoder.core;

import cn.hutool.core.io.FileUtil;
import cn.hutool.core.util.IdUtil;
import cn.hutool.core.util.StrUtil;
import com.wc.aicoder.ai.model.HtmlCodeResult;
import com.wc.aicoder.ai.model.MultiFileCodeResult;
import com.wc.aicoder.model.enums.CodeGenTypeEnum;

import java.io.File;
import java.nio.charset.StandardCharsets;


/*
    代码文件保存器
 */
@Deprecated//难道是加了这个注解导致整个类的名字被IDEA坐上了标记吗
public class CodeFileSaver {

    //保存的路径常量
    private static final String FILE_SAVE_ROOT_DIR = System.getProperty("user.dir") + "/tmp/code_output";

    //保存html代码文件
    public static File saveHtmlCodeResult(HtmlCodeResult htmlCodeResult){

        String baseDirPath = buildUniqueDir(CodeGenTypeEnum.HTML.getValue());
        writeToFile(baseDirPath,"index.html",htmlCodeResult.getHtmlCode());
        return new File(baseDirPath+"/index.html");
    }

    //保存多种代码文件
    public static File saveMultiCodeResult(MultiFileCodeResult multiFileCodeResult){

        String baseDirPath = buildUniqueDir(CodeGenTypeEnum.MULTI_FILE.getValue());
        writeToFile(baseDirPath,"index.html",multiFileCodeResult.getHtmlCode());
        writeToFile(baseDirPath,"style.css",multiFileCodeResult.getCssCode());
        writeToFile(baseDirPath,"script.js", multiFileCodeResult.getJsCode());
        return new File(baseDirPath+"/index.html");
    }
    private static String buildUniqueDir(String bizType){//路径独特化

        String uniqueDirName = StrUtil.format("{}_{}",bizType, IdUtil.getSnowflakeNextIdStr());
        String dirPath = FILE_SAVE_ROOT_DIR + File.separator + uniqueDirName;
        FileUtil.mkdir(dirPath);
        return dirPath;
    }

    //将代码写入文件中
    private static void writeToFile(String baseDirPath,String fileName,String code){

        String filePath = baseDirPath + File.separator + fileName;
        FileUtil.writeString(code,filePath, StandardCharsets.UTF_8);
    }
}
