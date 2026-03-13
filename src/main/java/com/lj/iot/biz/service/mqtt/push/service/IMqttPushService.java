package com.lj.iot.biz.service.mqtt.push.service;

import com.alibaba.fastjson.JSONObject;
import com.lj.iot.common.base.dto.ThingModel;
import com.lj.iot.common.base.dto.mqtt.MqttMessageDto;
import com.lj.iot.common.base.enums.OfflineTypeEnum;
import com.lj.iot.common.base.enums.OperationEnum;
import com.lj.iot.common.base.enums.PubTopicEnum;
import com.lj.iot.common.base.enums.SignalEnum;
import com.lj.iot.common.base.vo.SendUserDeviceBindVo;

import java.util.List;

/**
 * @author Administrator
 */
public interface IMqttPushService {

    /**
     * 消息发送
     *
     * @param mqttMessageDto
     * @param topicEnum
     * @param params
     */
    void push(MqttMessageDto mqttMessageDto, PubTopicEnum topicEnum, Object params);

    /**
     * 不存在设备
     *
     * @param productId
     * @param deviceId
     */
    void noExistDevice(String productId, String deviceId);

    /**
     * 新增场景触发
     *
     * @param dto
     * @param code
     * @param messageDto
     */
    void pushOfficeSceneData(Object dto, String code, MqttMessageDto messageDto);

    /**
     * 扫描登录TOKEN
     *
     * @param messageDto
     * @param extendData
     */
    void pushLoginToken(MqttMessageDto messageDto, Object extendData);

    /**
     * 离线数据推送
     *
     * @param messageDto
     * @param offlineTypeEnum
     * @param pubTopicEnum
     * @param data
     */
    void pushOfficeData(MqttMessageDto messageDto, OfflineTypeEnum offlineTypeEnum, PubTopicEnum pubTopicEnum, Object data);

    /**
     * 添加设备
     *
     * @param messageDto
     * @param params
     */
    void addTopology(MqttMessageDto messageDto, Object params);

    /**
     * searchNewMesh
     *
     * @param messageDto
     * @param productId
     */
    void searchNewMesh(MqttMessageDto messageDto, String productId);

    /**
     * 设备消息推送
     *
     * @param messageDto
     */
    void pushDevice(MqttMessageDto messageDto, String masterProductId, String masterDeviceId);

    /**
     * 删除设备
     *
     * @param masterMessageDto
     * @param messageDto
     */
    void delete(MqttMessageDto masterMessageDto, MqttMessageDto messageDto);

    /**
     * 重启主控
     */
    void restartMasterDevice(MqttMessageDto messageDto);

    /**
     * 重置mesh
     *
     * @param messageDto
     */
    void reset(MqttMessageDto messageDto);

    /**
     * mesh设备属性下发-转义
     *
     * @param
     */
    void pushMeshPropertiesCase(MqttMessageDto masterMessageDto, MqttMessageDto messageDto, ThingModel properties, OperationEnum operationEnum, JSONObject valueJson);

    /**
     * @param masterMessageDto
     * @param messageDto
     * @param data
     * @param identifier
     * @param properties
     * @param operationEnum
     */
    void pushMethMajongMachine(MqttMessageDto masterMessageDto, MqttMessageDto messageDto, String[] data, String identifier, ThingModel properties, OperationEnum operationEnum);

    void pushMeshHeatingTable(MqttMessageDto masterMessageDto, MqttMessageDto messageDto, String commend, String identifier, ThingModel properties, OperationEnum operationEnum);

    /**
     * mesh设备属性下发
     *
     * @param
     */
    void pushMeshProperties(MqttMessageDto masterMessageDto, MqttMessageDto messageDto, ThingModel properties, OperationEnum operationEnum);

    /**
     * 发送绑定的设备信息数据
     *
     * @param messageDto
     * @param sendUserDeviceBindVos
     */
    void sendBindDevice(MqttMessageDto messageDto, List<SendUserDeviceBindVo> sendUserDeviceBindVos, String groupId);

    /**
     * 音乐切换
     *
     * @param messageDto
     * @param type
     */
    void musicChange(MqttMessageDto messageDto, String type, String musicId, String volume);

    /**
     * 射频学码
     *
     * @param
     * @return
     */
    void signalStudy(MqttMessageDto messageDto, Object params);

    /**
     * 测试红外码
     *
     * @param messageDto 主控设备
     * @param ir           信号类型
     * @param signal       红外码
     */
    void pushFROrIRCode(MqttMessageDto messageDto, SignalEnum ir, String[] signal, Object extendData);

    /**
     * 推送房间编辑功能
     *
     * @param messageDto
     * @param data
     * @param s
     */
    void pushOfficeHomeRoomData(MqttMessageDto messageDto, Object data, String s);

    void scanDevice(String masterProductId, String productId, String masterDeviceId);

    /**
     * 下发音乐列表
     *
     * @param messageDto
     * @param musicMenuList
     */
    void musicMenu(MqttMessageDto messageDto, Object musicMenuList);
}
