package com.lj.iot.biz.service;

import com.lj.iot.biz.db.smart.entity.UserDevice;
import com.lj.iot.biz.hotel.dto.MqttDeviceDto;
import com.lj.iot.feign.device.dto.ProductThingModelKeyDto;

import java.util.List;

public interface BizProductThingModelKeyService {


    List<ProductThingModelKeyDto> keyList(MqttDeviceDto dto);

    ProductThingModelKeyDto getProductThingModelKey(UserDevice userDevice, String keyCode);



}
