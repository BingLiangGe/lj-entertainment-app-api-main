package com.lj.iot.biz.service.impl;

import com.alibaba.fastjson.JSONObject;
import com.lj.iot.biz.db.smart.entity.UserDevice;
import com.lj.iot.biz.db.smart.service.IUserDeviceService;
import com.lj.iot.biz.hotel.dto.TestIrDataDto;
import com.lj.iot.biz.hotel.enums.SignalEnum;
import com.lj.iot.biz.service.BizIrDataService;
import com.lj.iot.biz.service.BizIrDeviceService;
import com.lj.iot.biz.service.BizProductThingModelKeyService;
import com.lj.iot.biz.service.enums.ProductTypeEnum;
import com.lj.iot.biz.service.mqtt.push.service.IMqttPushService;
import com.lj.iot.common.base.dto.ThingModel;
import com.lj.iot.common.base.dto.ThingModelProperty;
import com.lj.iot.common.base.dto.mqtt.MqttMessageDto;
import com.lj.iot.common.base.enums.AppPlatEnum;
import com.lj.iot.common.base.vo.CommonResultVo;
import com.lj.iot.common.base.vo.PlatDeviceVo;
import com.lj.iot.common.redis.service.ICacheService;
import com.lj.iot.common.sso.constant.RedisConstant;
import com.lj.iot.common.util.ValidUtils;
import com.lj.iot.feign.device.DeviceApiFeignClient;
import com.lj.iot.feign.device.ProductApiFeignClient;
import com.lj.iot.feign.device.dto.*;
import com.lj.iot.iotplat.IotplatManager;
import io.netty.util.NettyRuntime;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
public class BizIrDeviceServiceImpl implements BizIrDeviceService {

    @Resource
   private IUserDeviceService userDeviceService;

    @Resource
    private IMqttPushService mqttPushService;

    @Resource
    private BizIrDataService irDataService;

    @Resource
    private BizProductThingModelKeyService bizProductThingModelKeyService;

    @Resource
    private ICacheService cacheService;
    @Resource
    private IotplatManager iotplatManager;
    @Resource
    private ProductApiFeignClient productApiFeignClient;
    @Resource
    private DeviceApiFeignClient deviceApiFeignClient;

    public ScheduledThreadPoolExecutor scheduledThreadPool = new ScheduledThreadPoolExecutor(NettyRuntime.availableProcessors());

    @Override
    public void sendIrData(UserDevice userDevice, ThingModel changeThingModel, String keyCode) {

        String key = "send_ir" + RedisConstant.wait_device + "_" + keyCode + ":" + userDevice.getDeviceId();

        UserDevice masterUserDevice = userDeviceService.masterStatus(userDevice.getMasterDeviceId());

        if (cacheService.get(key) != null && "213350486".equals(masterUserDevice.getProductId()) ) {
            log.info("空调触发指定时间不发送码,deviceId={}", userDevice.getMasterDeviceId());
            return;
        }

        IrModelDto irModel = iotplatManager.infoIrModel(userDevice.getModelId());
        ValidUtils.isNullThrow(irModel, "红外设备模型数据不存在");

        List<ThingModelProperty> changeThingModelProperties = changeThingModel.getProperties();
        ValidUtils.isNullThrow(changeThingModelProperties, "属性数据不能为空");

        ProductThingModelKeyDto productThingModelKey = bizProductThingModelKeyService.getProductThingModelKey(userDevice, keyCode);
        //获取红外码
        String irData = irDataService.getIrData(userDevice.getRealProductType(), irModel, changeThingModel, productThingModelKey.getKeyIdx());

        Integer time = productThingModelKey.getTime();

        //发送红外数据
        for (int t = 0; t < time; t++) {
            JSONObject extend = extendData(userDevice.getTopProductType(), changeThingModel);
            extend.put("deviceId", userDevice.getDeviceId());
            extend.put("operateType", keyCode);
            extend.put("typeId", userDevice.getProductId());

            // 场景下发对应标识
            if (userDevice.getIsTrigger() != null) {
                masterUserDevice.setIsTrigger(1);
            }

            log.info("time={},delay={},time*d={}", t, productThingModelKey.getDelay(), (long) productThingModelKey.getDelay() * t);
            CommonResultVo<PlatDeviceVo> resultVo2 = deviceApiFeignClient.platDeviceInfo(DeviceDto.builder().appId(AppPlatEnum.ENTERTAINMENT_APP_ID.getCode()).deviceId(masterUserDevice.getDeviceId()).build());
            PlatDeviceVo platDeviceVo = resultVo2.getData();
            scheduledThreadPool.schedule(() -> mqttPushService.pushFROrIRCode(MqttMessageDto.builder().isTrigger(masterUserDevice.getIsTrigger()).productId(platDeviceVo.getProductId()).deviceId(platDeviceVo.getDeviceId()).hardWareVersion(platDeviceVo.getHardWareVersion()).build()
                            , com.lj.iot.common.base.enums.SignalEnum.IR, irData.split(","),
                            extend),
                    (long) productThingModelKey.getDelay() * t, TimeUnit.MILLISECONDS);

            cacheService.add(key, "1", 8500, TimeUnit.MILLISECONDS);

           /*
            todo 新代码
             String finalRespData = respData;
              String [] irDatas=irData.split(",");

            String respData="";

            for (String data:irDatas
                 ) {
                respData+=data;
            }
            scheduledThreadPool.schedule(() -> mqttPushService.pushIRCode(masterUserDevice, SignalEnum.IR, finalRespData,
                            extend),
                    (long) productThingModelKey.getDelay() * t, TimeUnit.MILLISECONDS);*/
        }

        userDeviceService.saveChangeThingModel(userDevice, changeThingModel);
        /*bizWsPublishService.publishEditMemberByHomeId(
                RedisTopicConstant.TOPIC_CHANNEL_DEVICE_PROPERTIES_POST,
                userDevice.getHomeId(),
                userDeviceService.getById(userDevice.getDeviceId()));*/
    }

    @Override
    public void testIrData(TestIrDataDto dto, String userId) {
        UserDevice masterUserDevice = userDeviceService.masterStatus(dto.getMasterDeviceId(), userId);
        IrModelDto irModel = iotplatManager.infoIrModel(dto.getModelId());
        ValidUtils.isNullThrow(irModel, "红外设备模型数据不存在");

        List<ThingModelProperty> properties = dto.getThingModel().getProperties();
        ValidUtils.isNullThrow(properties, "属性数据不能为空");

        ProductDto product = iotplatManager.productInfo(dto.getProductId());
        ValidUtils.isNullThrow(product, "产品不存在");

        //获取红外码
        String irData = irDataService.getIrData(product.getProductType(), irModel, dto.getThingModel(), dto.getKeyIndex());

        ValidUtils.isNullThrow(irData, "当前遥控器无此按键");
        //发送红外数据
        ProductTypeDto topProductType = productApiFeignClient.getTopProductType(product.getProductType()).getData();

        JSONObject extend = extendData(topProductType.getProductType(), dto.getThingModel());
        CommonResultVo<PlatDeviceVo> resultVo3 = deviceApiFeignClient.platDeviceInfo(DeviceDto.builder().deviceId(masterUserDevice.getDeviceId()).appId(AppPlatEnum.ENTERTAINMENT_APP_ID.getCode()).build());
        PlatDeviceVo platDeviceVo = resultVo3.getData();
        mqttPushService.pushFROrIRCode(MqttMessageDto.builder().isTrigger(masterUserDevice.getIsTrigger()).productId(platDeviceVo.getProductId()).deviceId(platDeviceVo.getDeviceId()).hardWareVersion(platDeviceVo.getHardWareVersion()).build(), com.lj.iot.common.base.enums.SignalEnum.IR, irData.split(","), extend);
    }

    @Override
    public JSONObject extendData(String topProductType, ThingModel changeThingModel) {
        JSONObject extend = new JSONObject();
        extend.put("topProductType", topProductType);
        if (ProductTypeEnum.AC.getCode().equals(topProductType)) {
            extend.put("powerstate", changeThingModel.thingModel2Map().get("powerstate").getValue() + "");
            extend.put("temperature", changeThingModel.thingModel2Map().get("temperature").getValue() + "");
            extend.put("workmode", changeThingModel.thingModel2Map().get("workmode").getValue() + "");
            extend.put("fanspeed", changeThingModel.thingModel2Map().get("fanspeed").getValue() + "");
        }
        return extend;
    }
}
