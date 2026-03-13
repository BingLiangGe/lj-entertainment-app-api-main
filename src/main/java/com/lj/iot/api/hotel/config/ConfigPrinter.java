package com.lj.iot.api.hotel.config;

import cn.hutool.core.thread.ThreadUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

@Component
@Slf4j
public class ConfigPrinter implements CommandLineRunner {

    @Value("${spring.cloud.nacos.config.server-addr}")
    private String nacosServerUrl;
    @Value("${spring.datasource.url}")
    private String mysqlServerUrl;

    @Override
    public void run(String... args) {
        ThreadUtil.sleep(3, TimeUnit.SECONDS);
        log.info("ConfigPrinter nacosServerUrl = {} ", nacosServerUrl);
        log.info("ConfigPrinter mysqlServerUrl = {} ", mysqlServerUrl);
        log.info("\n----------------------------------------------------------\n\t" + "项目启动成功！\n\t" +

                "----------------------------------------------------------");
    }
}
