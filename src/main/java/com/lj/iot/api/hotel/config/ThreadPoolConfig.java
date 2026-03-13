package com.lj.iot.api.hotel.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.context.annotation.Bean;
import org.springframework.scheduling.concurrent.ThreadPoolExecutorFactoryBean;
import org.springframework.stereotype.Component;

import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.ThreadPoolExecutor;

/**
 * @author ykl
 * @since 2024/2/26
 */
@Component
@Slf4j
public class ThreadPoolConfig {

    @Bean(name = "asyncDelayServiceExecutor")
    public ScheduledThreadPoolExecutor asyncDelayServiceExecutor() {

        log.info("start asyncDelayServiceExecutor");

        ThreadPoolExecutorFactoryBean factory = new ThreadPoolExecutorFactoryBean();
        factory.setCorePoolSize(5);
        factory.setMaxPoolSize(20);
        factory.setKeepAliveSeconds(60);
        factory.setQueueCapacity(20);
        factory.setThreadNamePrefix("hotel-feign-");
        ScheduledThreadPoolExecutor executor = new ScheduledThreadPoolExecutor(5,factory);
        executor.setRejectedExecutionHandler(new ThreadPoolExecutor.CallerRunsPolicy());
        return executor;
    }

}
