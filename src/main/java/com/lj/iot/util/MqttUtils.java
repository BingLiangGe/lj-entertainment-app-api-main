package com.lj.iot.util;

import cn.hutool.extra.spring.SpringUtil;
import com.alibaba.fastjson2.JSON;
import com.lj.iot.common.base.enums.AppPlatEnum;
import com.lj.iot.feign.device.DeviceApiFeignClient;
import com.lj.iot.feign.device.enums.ServiceMethodEnum;
import com.lj.iot.feign.device.form.CallServiceRequest;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;

/**
 * @author Administrator
 */
@Slf4j
public class MqttUtils {
    /**
     * 发送MQTT
     *
     * @param topic
     * @param deviceId
     * @param productId
     * @param data
     */
    public static void pushMqtt(String topic, String deviceId, String productId, String data) {
       log.info("发送：" + topic + "=" + data);
        topic = StringUtils.substring(topic, topic.indexOf("/thing"));
        ServiceMethodEnum method = ServiceMethodEnum.parse(topic);
        DeviceApiFeignClient deviceApiFeignClient = SpringUtil.getBean(DeviceApiFeignClient.class);
        CallServiceRequest request = CallServiceRequest.builder().appId(AppPlatEnum.ENTERTAINMENT_APP_ID.getCode())
                .deviceId(deviceId).productId(productId).params(JSON.toJSON(data))
                .method(method).build();
        deviceApiFeignClient.callService(request);
    }
}
