package com.lj.iot.api.hotel.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.cloud.context.config.annotation.RefreshScope;
import org.springframework.stereotype.Component;

/**
 * @author ykl
 * @since 2024/2/27
 */
@Data
@Component
@RefreshScope
@ConfigurationProperties(prefix = "lj.hotel-app-api")
public class DevProperties {

    private String musicOrderNotifyUrl="";

}
