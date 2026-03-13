package com.lj.iot.biz.service.mqtt.push.service.impl;

import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.IdUtil;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.lj.iot.biz.service.mqtt.push.service.IMqttPushService;
import com.lj.iot.common.base.dto.ThingModel;
import com.lj.iot.common.base.dto.UserDeviceUpdateDto;
import com.lj.iot.common.base.dto.mqtt.MqttMessageDto;
import com.lj.iot.common.base.dto.mqtt.MqttParamDto;
import com.lj.iot.common.base.enums.OfflineTypeEnum;
import com.lj.iot.common.base.enums.OperationEnum;
import com.lj.iot.common.base.enums.PubTopicEnum;
import com.lj.iot.common.base.enums.SignalEnum;
import com.lj.iot.common.base.vo.SendUserDeviceBindVo;
import com.lj.iot.util.MqttUtils;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * @author Administrator
 */
@Slf4j
@Service
public class MqttPushServiceImpl implements IMqttPushService {

    /**
     * 旗云酒店版本
     */
    private final String QI_YUN_HARDWARE_VERSION = "1.3";

    /**
     * 旗云酒店时间设置
     */
    private final Long QI_YUN_TIME = 1693917705000L;

    @Override
    public void pushOfficeSceneData(Object dto, String type, MqttMessageDto messageDto) {
        JSONObject jsonObject = new JSONObject();
        jsonObject.put("type", type);
        jsonObject.put("data", dto);
        push(messageDto, PubTopicEnum.PUB_SCENE_CHANGE, jsonObject);
    }

    @Override
    public void noExistDevice(String productId, String deviceId) {
        JSONObject params = new JSONObject();
        params.put("productId", productId);
        params.put("deviceId", deviceId);
        push(MqttMessageDto.builder().productId(productId).deviceId(deviceId).build(), PubTopicEnum.PUB_TOPOLOGY_NO_EXIST_DEVICE, params);
    }

    @Override
    public void pushLoginToken(MqttMessageDto messageDto, Object extendData) {
        push(messageDto, PubTopicEnum.PUB_LOGIN_TOKEN, extendData);
    }

    @Override
    public void pushOfficeData(MqttMessageDto messageDto, OfflineTypeEnum offlineTypeEnum, PubTopicEnum pubTopicEnum, Object data) {
        JSONObject jsonObject = new JSONObject();
        jsonObject.put("type", offlineTypeEnum.getCode());
        jsonObject.put("data", data);
        push(messageDto, pubTopicEnum, jsonObject);
    }

    @Override
    public void addTopology(MqttMessageDto messageDto, Object params) {
        push(messageDto, PubTopicEnum.PUB_TOPOLOGY_ADD, params);
    }

    @Override
    public void searchNewMesh(MqttMessageDto messageDto, String productId) {
        if (StringUtils.isNotBlank(productId)) {
            JSONObject jsonObject = new JSONObject();
            jsonObject.put("productId", messageDto.getProductId());
            push(messageDto, PubTopicEnum.TOPOLOGY_MESH_UNBIND, jsonObject);
            return;
        }
        push(messageDto, PubTopicEnum.TOPOLOGY_MESH_UNBIND, null);
    }

    @Override
    public void pushDevice(MqttMessageDto messageDto, String masterProductId, String masterDeviceId) {
        UserDeviceUpdateDto userDeviceUpdate = new UserDeviceUpdateDto();
        userDeviceUpdate.setDeviceId(messageDto.getDeviceId());
        userDeviceUpdate.setMasterDeviceId(messageDto.getMasterDeviceId());
        userDeviceUpdate.setPhysicalDeviceId(messageDto.getPhysicalDeviceId());
        userDeviceUpdate.setStatus(messageDto.getStatus());
        userDeviceUpdate.setProductId(messageDto.getProductId());
        userDeviceUpdate.setMasterProductId(messageDto.getMasterProductId());
        messageDto.setProductId(masterProductId);
        messageDto.setPhysicalDeviceId(masterDeviceId);
        push(messageDto, PubTopicEnum.PUB_DEVICE_UPDATE, userDeviceUpdate);
    }

    @Override
    public void push(MqttMessageDto messageDto, PubTopicEnum topicEnum, Object params) {
        String topic = PubTopicEnum.handlerTopic(topicEnum, messageDto.getProductId(), messageDto.getDeviceId());

        MqttParamDto paramDto = null;

        // 旗云酒店-时间固定
        if (QI_YUN_HARDWARE_VERSION.equals(messageDto.getHardWareVersion())) {
            paramDto = MqttParamDto.builder().id(IdUtil.simpleUUID()).time(QI_YUN_TIME).data(params).build();
        } else {
            paramDto = MqttParamDto.builder().id(IdUtil.simpleUUID()).time(DateUtil.current()).data(params).build();
        }
        MqttUtils.pushMqtt(topic, messageDto.getDeviceId(), messageDto.getProductId(), JSON.toJSONString(paramDto));
    }

    @Override
    public void delete(MqttMessageDto masterMessageDto, MqttMessageDto messageDto) {
        JSONObject jsonObject = new JSONObject();
        jsonObject.put("productId", messageDto.getProductId());
        jsonObject.put("deviceId", messageDto.getDeviceId());
        push(masterMessageDto, PubTopicEnum.PUB_TOPOLOGY_DELETE, jsonObject);
    }

    @Override
    public void restartMasterDevice(MqttMessageDto messageDto) {
        JSONObject jsonObject = new JSONObject();
        jsonObject.put("productId", messageDto.getProductId());
        jsonObject.put("deviceId", messageDto.getDeviceId());
        push(messageDto, PubTopicEnum.PUB_RESTART, jsonObject);
    }

    @Override
    public void reset(MqttMessageDto messageDto) {
        push(messageDto, PubTopicEnum.PUB_RESET, "");
    }

    @Override
    public void pushMeshPropertiesCase(MqttMessageDto masterMessageDto, MqttMessageDto messageDto, ThingModel properties, OperationEnum operationEnum, JSONObject valueJson) {

        Map<String, Object> data = new HashMap<>();
        data.put("productId", messageDto.getProductId());
        data.put("deviceId", messageDto.getPhysicalDeviceId());
        data.put("properties", properties.simpleProperties());

        pushCase(masterMessageDto, PubTopicEnum.PUB_MESH_PROPERTIES, data, valueJson);
    }

    public void pushCase(MqttMessageDto messageDto, PubTopicEnum topicEnum, Object params, JSONObject valueJson) {
        String topic = PubTopicEnum.handlerTopic(topicEnum, messageDto.getProductId(), messageDto.getPhysicalDeviceId());
        MqttParamDto paramDto = MqttParamDto.builder().id(IdUtil.simpleUUID()).time(DateUtil.current()).data(params).build();
        String data = JSON.toJSONString(paramDto);
        JSONObject respJson = JSONObject.parseObject(data);

        respJson.getJSONObject("data").getJSONArray("properties").getJSONObject(0).put("value", valueJson);
        MqttUtils.pushMqtt(topic, null, null, JSON.toJSONString(respJson));
        log.info("Mqtt-Send-CASE:" + topic + "=" + data);
    }


    @Override
    public void pushMethMajongMachine(MqttMessageDto masterMessageDto, MqttMessageDto messageDto, String[] datas, String identifier, ThingModel properties, OperationEnum operationEnum) {
        JSONObject identifierJSON = new JSONObject();

        identifierJSON.put("value", datas);
        identifierJSON.put("identifier", "mahjongCode");

        JSONArray propertiesArray = new JSONArray();
        propertiesArray.add(identifierJSON);

        Map<String, Object> data = new HashMap<>();
        data.put("productId", messageDto.getProductId());
        data.put("deviceId", messageDto.getDeviceId());
        data.put("properties", propertiesArray);

        // 场景下发对应标识
        if (messageDto.getIsTrigger() != null) {
            data.put("isTrigger", messageDto.getIsTrigger());
        }

        push(masterMessageDto, PubTopicEnum.PUB_MESH_PROPERTIES, data);
    }

    @Override
    public void pushMeshHeatingTable(MqttMessageDto masterMessageDto, MqttMessageDto messageDto, String commend, String identifier, ThingModel properties, OperationEnum operationEnum) {
        JSONObject identifierJSON = new JSONObject();

        identifierJSON.put("value", commend.split(","));
        identifierJSON.put("identifier", "warmCode");

        JSONArray propertiesJson = new JSONArray();
        propertiesJson.add(identifierJSON);

        Map<String, Object> data = new HashMap<>();
        data.put("productId", messageDto.getProductId());
        data.put("deviceId", messageDto.getDeviceId());
        data.put("properties", propertiesJson);

        // 场景下发对应标识
        if (messageDto.getIsTrigger() != null) {
            data.put("isTrigger", messageDto.getIsTrigger());
        }
        push(masterMessageDto, PubTopicEnum.PUB_MESH_PROPERTIES, data);
    }

    /**
     * 设置mesh设备属性
     *
     * @param
     */
    @Override
    public void pushMeshProperties(MqttMessageDto masterMessageDto, MqttMessageDto messageDto, ThingModel properties, OperationEnum operationEnum) {
        Map<String, Object> data = new HashMap<>();
        data.put("productId", messageDto.getProductId());
        data.put("deviceId", messageDto.getPhysicalDeviceId());
        data.put("properties", properties.simpleProperties());

        // 场景下发对应标识
        if (messageDto.getIsTrigger() != null) {
            data.put("isTrigger", messageDto.getIsTrigger());
        }

        push(masterMessageDto, PubTopicEnum.PUB_MESH_PROPERTIES, data);
    }

    @Override
    public void sendBindDevice(MqttMessageDto messageDto, List<SendUserDeviceBindVo> sendUserDeviceBindVos, String groupId) {
        JSONObject jsonObject = new JSONObject();
        jsonObject.put("groupId", groupId);
        jsonObject.put("deviceList", sendUserDeviceBindVos);
        push(messageDto, PubTopicEnum.PUB_BIND_DEVICE, jsonObject);


        String topic = PubTopicEnum.handlerTopic(PubTopicEnum.TRIGGER, messageDto.getMasterProductId(), messageDto.getMasterDeviceId());
        MqttParamDto paramDto = MqttParamDto.builder().id(IdUtil.simpleUUID()).time(DateUtil.current()).data("send").build();
        MqttUtils.pushMqtt(topic, null, null, JSON.toJSONString(paramDto));

        log.info("Mqtt-Send_trigger:" + topic + "=" + JSON.toJSONString(paramDto));
    }

    @Override
    public void musicChange(MqttMessageDto messageDto, String type, String musicId, String volume) {
        JSONObject jsonObject = new JSONObject();
        jsonObject.put("type", type);
        jsonObject.put("musicId", musicId);
        jsonObject.put("volume", volume);
        push(messageDto, PubTopicEnum.PUB_MUSIC_CHANGE, jsonObject);
    }

    /**
     * 学习射频码
     *
     * @param
     */
    @Override
    public void signalStudy(MqttMessageDto messageDto, Object params) {
        push(messageDto, PubTopicEnum.PUB_RF_CODE, params);
    }

    /**
     * 发送红外码
     *
     * @param messageDto 主控设备
     * @param ir         信号类型
     * @param signal     红外码
     * @param extendData 型号参数
     *                   <p>
     *                   {
     *                   "id": "123", //消息ID
     *                   "time": 1524448722000, //时间
     *                   "params": {
     *                   "signalType": "IR", //信号类型  IR\|RF
     *                   "signal": [89, 23, 23, ...],// 信号
     *                   "extendData":{ //扩展参数(不一定都有)
     *                   "encodeType":"xx",
     *                   "zero":"xx",
     *                   "sym":"xx",
     *                   "syncHead":"xx"
     *                   }
     *                   }
     *                   }
     */
    @Override
    public void pushFROrIRCode(MqttMessageDto messageDto, SignalEnum ir, String[] signal, Object extendData) {

        Map<String, Object> data = new HashMap<>();
        data.put("signalType", ir.getCode());
        data.put("signal", signal);
        data.put("extendData", extendData);
        // 场景下发对应标识
        if (messageDto.getIsTrigger() != null) {
            data.put("isTrigger", messageDto.getIsTrigger());
        }
        push(messageDto, PubTopicEnum.PUB_IR_OR_RF_CODE, data);
    }

    @Override
    public void pushOfficeHomeRoomData(MqttMessageDto messageDto, Object data, String type) {
        JSONObject jsonObject = new JSONObject();
        jsonObject.put("type", type);
        jsonObject.put("data", data);
        push(messageDto, PubTopicEnum.PUB_HOMEROOM_CHANGE, jsonObject);
    }

    @Override
    public void scanDevice(String masterProductId, String productId, String masterDeviceId) {
        JSONObject params = new JSONObject();
        params.put("productId", productId);
        params.put("masterDeviceId", masterDeviceId);
        MqttMessageDto messageDto = MqttMessageDto.builder().productId(masterProductId).physicalDeviceId(masterDeviceId).deviceId(masterDeviceId).build();
        push(messageDto, PubTopicEnum.PUB_DEVICE_SCAN, params);
    }

    @Override
    public void musicMenu(MqttMessageDto messageDto, Object musicMenuList) {
        JSONObject jsonObject = new JSONObject();
        jsonObject.put("MusicMenuList", musicMenuList);
        push(messageDto, PubTopicEnum.PUB_MUSIC_CHANGE, jsonObject);
    }
}

