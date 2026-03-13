package com.lj.iot.api.hotel.config;

import lombok.Data;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@Data
@ConfigurationProperties(prefix = "lj")
public class LjIntelligenceProperties {
    @Value("${lj.ljSpeechUrl}")
    private String ljSpeechUrl;
}
