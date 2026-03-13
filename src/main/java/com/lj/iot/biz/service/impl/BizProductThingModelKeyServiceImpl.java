package com.lj.iot.biz.service.impl;

import com.alibaba.fastjson2.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.lj.iot.biz.db.smart.entity.UserDevice;
import com.lj.iot.biz.db.smart.entity.UserDeviceRfKey;
import com.lj.iot.biz.db.smart.service.IUserDeviceRfKeyService;
import com.lj.iot.biz.db.smart.service.IUserDeviceService;
import com.lj.iot.biz.hotel.dto.MqttDeviceDto;
import com.lj.iot.biz.hotel.enums.SignalEnum;
import com.lj.iot.biz.service.BizProductThingModelKeyService;
import com.lj.iot.common.base.exception.CommonException;
import com.lj.iot.common.base.vo.CommonResultVo;
import com.lj.iot.common.util.ValidUtils;
import com.lj.iot.feign.device.ProductApiFeignClient;
import com.lj.iot.feign.device.dto.ProductThingModelKeyDto;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;

@Slf4j
@Service
public class BizProductThingModelKeyServiceImpl implements BizProductThingModelKeyService {

    @Resource
    private IUserDeviceService userDeviceService;
    @Resource
    private IUserDeviceRfKeyService userDeviceRfKeyService;
    @Resource
    private ProductApiFeignClient productApiFeignClient;

    @Override
    public List<ProductThingModelKeyDto> keyList(MqttDeviceDto dto) {

        if (StringUtils.isNotEmpty(dto.getDeviceId())) {

            UserDevice userDevice = userDeviceService.getById(dto.getDeviceId());
            ValidUtils.isNullThrow(userDevice, "数据不存在");

            CommonResultVo<List<ProductThingModelKeyDto>> keyListRet =  productApiFeignClient.productThingModelKeyList(ProductThingModelKeyDto.builder()
                    .productId(userDevice.getProductId())
                    .modelId(userDevice.getModelId())
                    .build());
            if(keyListRet.getCode() != 0){
                throw CommonException.FAILURE("productThingModelKeyList 请求失败!");
            }
            List<ProductThingModelKeyDto> productThingModelKeyList = keyListRet.getData();

            //射频设备需要获取codeData
            if (userDevice.getSignalType().equals(SignalEnum.RF.getCode())) {
                List<UserDeviceRfKey> userDeviceRfKeyList = userDeviceRfKeyService.list(new QueryWrapper<>(UserDeviceRfKey.builder()
                        .deviceId(dto.getDeviceId())
                        .build()));
                for (UserDeviceRfKey userDeviceRfKey : userDeviceRfKeyList) {
                    for (ProductThingModelKeyDto productThingModelKey : productThingModelKeyList) {
                        if (productThingModelKey.getKeyCode().equals(userDeviceRfKey.getKeyCode())) {
                            productThingModelKey.setKeyCode(userDeviceRfKey.getKeyCode());
                            break;
                        }
                    }
                }
            }
            return productThingModelKeyList;
        }

        if (StringUtils.isEmpty(dto.getProductId())) {
            throw CommonException.FAILURE("产品ID不能为空");
        }

        CommonResultVo<List<ProductThingModelKeyDto>> keyListRet =  productApiFeignClient.productThingModelKeyList(ProductThingModelKeyDto.builder()
                .productId(dto.getProductId())
                .modelId( dto.getModelId() == null ? 0L : dto.getModelId())
                .build());
        if(keyListRet.getCode() != 0){
            throw CommonException.FAILURE("productThingModelKeyList 请求失败!");
        }

        return keyListRet.getData();
    }

    @Override
    public ProductThingModelKeyDto getProductThingModelKey(UserDevice userDevice, String keyCode) {
        CommonResultVo<ProductThingModelKeyDto>  ret = productApiFeignClient.productThingModelKeyInfo(ProductThingModelKeyDto.builder()
                .productId(userDevice.getProductId())
                .modelId(userDevice.getModelId())
                .keyCode(keyCode)
                .build());
        log.error("getProductThingModelKey,deviceId={},productId={},modelId={},keyCode={},productThingModelKey ={}",
                userDevice.getDeviceId(), userDevice.getProductId(), userDevice.getModelId(), keyCode, JSONObject.toJSONString(ret));
        ValidUtils.isNullThrow(ret.getData(), "按键不存在");
        return ret.getData();
    }
}