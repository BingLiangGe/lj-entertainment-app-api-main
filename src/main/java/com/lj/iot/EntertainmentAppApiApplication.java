package com.lj.iot;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.EnableAspectJAutoProxy;
import org.springframework.transaction.annotation.EnableTransactionManagement;

@EnableTransactionManagement
@EnableAspectJAutoProxy
@RefreshScope
@EnableDiscoveryClient
@EnableCaching
@EnableFeignClients
@SpringBootApplication
public class EntertainmentAppApiApplication {

    public static void main(String[] args) {
        SpringApplication.run(EntertainmentAppApiApplication.class, args);
    }

}
