package com.wc.aicoder.generatorCRUD;


import cn.hutool.core.lang.Dict;
import cn.hutool.setting.yaml.YamlUtil;
import com.mybatisflex.codegen.Generator;
import com.mybatisflex.codegen.config.GlobalConfig;
import com.zaxxer.hikari.HikariDataSource;

import java.util.Map;

/*
    非常牛逼的开发神器，可以根据SQL建表语句直接生成对应的实体类和CRUD接口
 */
public class MyBatisCodeGenerator {

    private static final String[] TABLE_NAMES = {"chat_history"};

    public static void main(String[] args) {

        Dict dict = YamlUtil.loadByPath("application.yml");
        Map<String,Object> dataSourceConfig = dict.getByPath("Spring.datasource");
        String url = String.valueOf(dataSourceConfig.get("url"));
        String username = String.valueOf(dataSourceConfig.get("username"));
        String password = String.valueOf(dataSourceConfig.get("password"));

        HikariDataSource dataSource = new HikariDataSource();
        dataSource.setJdbcUrl(url);
        dataSource.setUsername(username);
        dataSource.setPassword(password);

        GlobalConfig globalConfig = new GlobalConfig();

        Generator generator = new Generator(dataSource, globalConfig);

        generator.generate();

    }

    public static GlobalConfig getGlobalConfig() {

        GlobalConfig globalConfig = new GlobalConfig();

        globalConfig.getPackageConfig()
                .setBasePackage("com.wc.aicoder.generator-result");

        globalConfig.getStrategyConfig()
                .setGenerateTable(TABLE_NAMES)
                .setLogicDeleteColumn("isDelete");

        globalConfig.enableEntity()
                .setWithLombok(true)
                .setJdkVersion(21);

        globalConfig.enableMapper();
        globalConfig.enableMapperXml();

        globalConfig.enableService();
        globalConfig.enableServiceImpl();

        globalConfig.enableController();

        return globalConfig;
    }

}
