package com.lj.iot.biz.service;

import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.IdUtil;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.lj.iot.biz.db.smart.entity.*;
import com.lj.iot.biz.db.smart.service.*;
import com.lj.iot.biz.hotel.dto.MqttOtaDto;
import com.lj.iot.biz.hotel.vo.DeviceWsVo;
import com.lj.iot.biz.hotel.vo.SceneSendInfoVo;
import com.lj.iot.biz.hotel.vo.SceneSendVo;
import com.lj.iot.biz.hotel.vo.UnBindMeshDeviceVo;
import com.lj.iot.commom.vms.core.VMS;
import com.lj.iot.commom.vms.dto.FutureDto;
import com.lj.iot.commom.vms.dto.VmsDto;
import com.lj.iot.common.base.constant.RedisConstant;
import com.lj.iot.common.base.constant.RedisTopicConstant;
import com.lj.iot.common.base.dto.ThingModel;
import com.lj.iot.common.base.dto.ThingModelProperty;
import com.lj.iot.common.base.dto.mqtt.MqttParamDto;
import com.lj.iot.common.base.enums.AppPlatEnum;
import com.lj.iot.common.base.enums.CommonCodeEnum;
import com.lj.iot.common.base.enums.OperationEnum;
import com.lj.iot.common.base.enums.SignalEnum;
import com.lj.iot.common.base.vo.CommonResultVo;
import com.lj.iot.common.base.vo.LoginVo;
import com.lj.iot.common.base.vo.PlatDeviceVo;
import com.lj.iot.common.jpush.core.JPUSH;
import com.lj.iot.common.jpush.dto.Alert;
import com.lj.iot.common.jpush.dto.JPushDto;
import com.lj.iot.common.redis.service.ICacheService;
import com.lj.iot.common.util.OkHttpUtils;
import com.lj.iot.common.util.ToPinYin;
import com.lj.iot.common.util.ValidUtils;
import com.lj.iot.common.util.mahjong.MahjongMachineUtil;
import com.lj.iot.fegin.websocket.WsFeignClient;
import com.lj.iot.fegin.websocket.dto.WsResultVo;
import com.lj.iot.feign.device.AirControlWordApiFeignClient;
import com.lj.iot.feign.device.DeviceApiFeignClient;
import com.lj.iot.feign.device.ProductApiFeignClient;
import com.lj.iot.feign.device.RfModelApiFeignClient;
import com.lj.iot.feign.device.dto.*;
import com.lj.iot.feign.device.enums.ServiceMethodEnum;
import com.lj.iot.feign.device.form.CallServiceRequest;
import com.lj.iot.util.WsUtils;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.compress.utils.Lists;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.time.LocalDateTime;
import java.util.*;
import java.util.stream.Collectors;

/**
 * @author Administrator
 */
@Slf4j
@Service
public class BizAppKafkaService {
    private Integer ZERO = Integer.parseInt("0");
    @Resource
    private IUserDeviceService userDeviceService;

    @Resource
    private IHomeUserService homeUserService;

    @Resource
    private WsFeignClient wsFeignClient;

    @Resource
    private IUserDeviceMeshKeyService userDeviceMeshKeyService;

    @Resource
    private BizSceneService bizSceneService;

    @Resource
    private IUpgradeRecordService upgradeRecordService;

    @Resource
    private DeviceApiFeignClient deviceApiFeignClient;

    @Resource
    private IHomeService homeService;

    @Resource
    private IHomeRoomService homeRoomService;

    @Resource
    private ISystemMessagesService systemMessagesService;

    @Resource
    private ICacheService cacheService;

    @Resource
    private IUserDeviceRfKeyService userDeviceRfKeyService;

    @Resource
    private RfModelApiFeignClient rfModelApiFeignClient;

    @Resource
    private ProductApiFeignClient productApiFeignClient;

    @Resource
    private ISceneDeviceService sceneDeviceService;

    @Resource
    private IHotelUserAccountService hotelUserAccountService;

    @Resource
    private ISceneService sceneService;

    @Resource
    private ISpeechRecordService speechRecordService;

    @Resource
    private AirControlWordApiFeignClient airControlWordApiFeignClient;

    @Resource
    private IProductUpgradeService productUpgradeService;

    @Resource
    private ICommunicateLogHisService communicateLogHisService;

    @Resource
    private ISosContactService sosContactService;

    /**
     * 删除设别
     * @param platDeviceVo
     */
    public void eventTopologyDelete(PlatDeviceVo platDeviceVo) {
        //主控设备
        UserDevice master = userDeviceService.getById(platDeviceVo.getTopicDeviceId());
        JSONObject params = platDeviceVo.getHandleMessage();

        String deviceId = params.getString("deviceId");

        ValidUtils.isFalseThrow(org.springframework.util.StringUtils.hasText(deviceId), CommonCodeEnum.SUB_NOT_EXIST.getCode(), "设备不存在");

        UserDevice device = userDeviceService.getOne(new QueryWrapper<>(UserDevice.builder()
                .deviceId(deviceId)
                .masterDeviceId(master.getDeviceId())
                .build()));
        ValidUtils.isNullThrow(device, CommonCodeEnum.SUB_NOT_EXIST.getCode(), "设备不存在");

        //删掉  提示异常
        //不删掉更新
        //需要把PO 和 P1等全部更新
        List<UserDevice> list = userDeviceService.list(new QueryWrapper<>(UserDevice.builder()
                .physicalDeviceId(device.getPhysicalDeviceId())
                .build()));
        for (UserDevice userDevice : list) {
            userDevice.setIsDel(true);
            userDevice.setStatus(false);
            userDeviceService.updateById(userDevice);

            WsUtils.publishAllMemberByHomeId(RedisTopicConstant.TOPIC_CHANNEL_DEVICE_DELETE,
                    userDevice.getHomeId(), userDevice.getDeviceId());
        }
    }

    /**
     * 硬件上报sos紧急呼叫
     *
     * @param platDeviceVo
     */
    public void eventSosTopic(PlatDeviceVo platDeviceVo) {
        String deviceId = platDeviceVo.getTopicDeviceId();
        UserDevice userDevice = userDeviceService.getById(deviceId);

        ValidUtils.isNullThrow(userDevice, "设备未绑定");

        Home home = homeService.getById(userDevice.getHomeId());
        if (home == null) {
            log.error("SosTopicHandler.handle:设备userDevice:{}没有对应的家", JSON.toJSONString(userDevice));
            return;
        }
        HomeRoom homeRoom = homeRoomService.getById(userDevice.getRoomId());
        if (homeRoom == null) {
            log.error("SosTopicHandler.handle:设备userDevice:{}没有对应的房间数据", JSON.toJSONString(userDevice));
            return;
        }

        HotelUserAccount userAccount = hotelUserAccountService.getById(userDevice.getUserId());
        if (userAccount == null) {
            log.error("SosTopicHandler.handle:设备userDevice:{}没有对应的用户", JSON.toJSONString(userDevice));
            return;
        }

        //保存消息记录
        try {
            userDeviceService.sos(userDevice);
        } catch (Exception e) {
            log.error("SosTopicHandler.handle:保存呼救数据异常{}", JSON.toJSONString(userDevice));
        }

        //获取紧急联系人
        List<SosContact> sosContactList = sosContactService.list(new QueryWrapper<>(SosContact.builder().homeId(userDevice.getHomeId()).build()));

        //电话呼救
        List<String> phoneNumberList = new ArrayList<>();
        for (SosContact sosContact : sosContactList) {
            phoneNumberList.add(sosContact.getPhoneNumber());
            VMS.async(VmsDto.builder().deviceName(userDevice.getCustomName()).homeName(home.getHomeName()).mobile(sosContact.getPhoneNumber()).roomName(homeRoom.getRoomName()).userName(userAccount.getNickname()).build(), future -> {
                FutureDto futureDto = (FutureDto) future.getNow();
                if (futureDto.isSuccess()) {
                    communicateLogHisService.save(CommunicateLogHis.builder().createDate(LocalDateTime.now()).deviceName(userDevice.getDeviceName()).homeId(home.getId()).flag("1").userId(userDevice.getUserId()).homeName(home.getHomeName()).msg(futureDto.getMessage()).code(futureDto.getCode()).roomName(homeRoom.getRoomName()).contactsName(userAccount.getNickname()).build());
                } else {
                    communicateLogHisService.save(CommunicateLogHis.builder().createDate(LocalDateTime.now()).deviceName(userDevice.getDeviceName()).homeId(home.getId()).flag("0").userId(userDevice.getUserId()).homeName(home.getHomeName()).msg(futureDto.getMessage()).code(futureDto.getCode()).roomName(homeRoom.getRoomName()).contactsName(userAccount.getNickname()).build());
                }
            });
        }

        //极光推送
        final String text = home.getHomeName() + "用户通过设备\"" + userDevice.getCustomName() + "\"，向您发出求助信号";
        JPUSH.async(JPushDto.builder().alias(phoneNumberList).alert(Alert.builder().title("求助").body(text).msgType("sos").build()).build(), future -> {
        });
    }

    /**
     * 硬件绑定后上报版本信息
     *
     * @param platDeviceVo
     */
    public void eventSubDeviceBindSuccess(PlatDeviceVo platDeviceVo) {
        JSONObject jsonObject = platDeviceVo.getHandleMessage();

        String softWareVersion = jsonObject.getString("softwareversion");
        String hardWareVersion = jsonObject.getString("hardwareversion");

        UserDevice userDevice = userDeviceService.getById(platDeviceVo.getTopicDeviceId());

        if (userDevice != null) {
            userDevice.setHardWareVersion(hardWareVersion);
            userDevice.setSoftWareVersion(softWareVersion);

            userDeviceService.updateById(userDevice);

            deviceApiFeignClient.editPlatDevice(platDeviceVo.getAppId(), PlatDeviceDto.builder().deviceId(platDeviceVo.getDeviceId()).softWareVersion(softWareVersion).hardWareVersion(hardWareVersion).build());
        }
        ValidUtils.isNullThrow(userDevice, "设备不存在");

        log.info("进入验证版本,deviceId=#{},productId={},hardWareVersion={},softWareVersion={}", userDevice.getDeviceId(), userDevice.getProductId(), hardWareVersion, softWareVersion);

        //主动请求，需要升级任务
        ProductUpgrade productUpgrade = productUpgradeService.findNewUpgradeByProduct(userDevice.getProductId(), hardWareVersion, softWareVersion);

        log.info("进入主动升级=device_id=#{},状态{}", userDevice.getDeviceId(), productUpgrade);
        if (productUpgrade != null) {
            deviceApiFeignClient.callService(CallServiceRequest.builder().method(ServiceMethodEnum.OTA_UPGRADE).appId(platDeviceVo.getAppId()).deviceId(userDevice.getMasterDeviceId()).params(JSON.toJSON(MqttOtaDto.builder().filepath(productUpgrade.getVersionUrl()).hardwareversion(productUpgrade.getHardWareVersion()).softwareversion(productUpgrade.getNewVersion()).productId(userDevice.getProductId()).deviceId(userDevice.getDeviceId()).time(LocalDateTime.now()).build())).productId(userDevice.getMasterProductId()).build());

            upgradeRecordService.save(UpgradeRecord.builder().deviceId(userDevice.getDeviceId()).createTime(LocalDateTime.now()).filePath(productUpgrade.getVersionUrl()).softWareVersion(productUpgrade.getNewVersion()).isSuccess(0).hardWareVersion(productUpgrade.getHardWareVersion()).build());
        }
    }

    /**
     * 查询子设备数据
     *
     * @param platDeviceVo
     */
    public void eventSubDeviceList(PlatDeviceVo platDeviceVo) {
        UserDevice masterUserDevice = userDeviceService.getById(platDeviceVo.getTopicDeviceId());

        ValidUtils.isNullThrow(masterUserDevice, "设备不存在");

        log.info("进入查询子设备,deviceId=#{}", masterUserDevice.getDeviceId());

        QueryWrapper<UserDevice> wrapper = new QueryWrapper<>();
        wrapper.eq("master_device_id", masterUserDevice.getDeviceId());
        wrapper.eq("is_show", true);
        List<UserDevice> list = userDeviceService.list(wrapper);
        JSONArray dataArray = new JSONArray();
        for (UserDevice userDevice : list) {
            // 房间锁_大门锁不下发subdevice
            if (userDevice.getProductId().equals("9337719") || userDevice.getProductId().equals("9337720")) {
                continue;
            }

            JSONObject resultMap = new JSONObject();

            String customName = ToPinYin.getPinYin(userDevice.getCustomName());
            resultMap.put("deviceId", userDevice.getDeviceId());
            resultMap.put("status", userDevice.getStatus());
            resultMap.put("productId", userDevice.getProductId());
            if (customName.equals("kong1 diao4")) {
                customName = "kong1 tiao2";
            } else if (customName.equals("cha2 ba5 ji1")) {
                customName = "cha2 ba1 ji1";
            } else if (customName.equals("jiu3 ju3 deng1")) {
                customName = "jiu3 gui4 deng1";
            }
            resultMap.put("customName", customName);
            dataArray.add(resultMap);
        }
        deviceApiFeignClient.callService(CallServiceRequest.builder().method(ServiceMethodEnum.TOPOLOGY_SUB_DEVICE).appId(platDeviceVo.getAppId()).deviceId(masterUserDevice.getMasterDeviceId()).params(JSON.toJSON(MqttParamDto.builder().id(IdUtil.simpleUUID()).time(DateUtil.current()).data(dataArray).build())).productId(masterUserDevice.getMasterProductId()).build());
    }

    /**
     * 设备离线红外码
     *
     * @param platDeviceVo
     */
    public void eventSubDeviceOfflineCode(PlatDeviceVo platDeviceVo) {
        JSONObject jsonObject = platDeviceVo.getHandleMessage();

        String keyWord = jsonObject.getString("keyWord");
        String masterId = jsonObject.getString("masterId");

        log.info("getIrCode----->masterId:{},keyWork:{}", masterId, keyWord);

        CommonResultVo<AirControlWordDto> airControlWordDto = airControlWordApiFeignClient.getAirControlWord(keyWord);

        AirControlWordDto one = airControlWordDto.getData();
        ValidUtils.isNullThrow(one, "控制命令不存在");
        //根据主控id来查用户
        QueryWrapper<UserDevice> wrapper = new QueryWrapper<>();
        wrapper.eq("master_device_id", masterId);
        wrapper.eq("is_show", true);
        wrapper.eq("device_name", one.getDeviceType());
        List<UserDevice> list = userDeviceService.list(wrapper); //主控下面的设备列表
        if (list.size() > 0) {

            for (UserDevice userDevice : list) {
                String keyCode = one.getKeyCode();
                ThingModel thingModel = userDevice.getThingModel();
                List<ThingModelProperty> properties = thingModel.getProperties();
                List<ThingModelProperty> changeList = null;
                List<ThingModelProperty> otherList = null;
                if (one.getDeviceType().equals("空调")) {
                    if (keyCode.equals("close") || keyCode.equals("open")) {
                        changeList = properties.stream().filter(it -> it.getIdentifier().contains("powerstate")).collect(Collectors.toList());
                        otherList = properties.stream().filter(it -> !it.getIdentifier().contains("powerstate")).collect(Collectors.toList());
                    } else {
                        String key = keyCode;
                        changeList = properties.stream().filter(it -> it.getIdentifier().contains(key)).collect(Collectors.toList());
                        otherList = properties.stream().filter(it -> !it.getIdentifier().contains(key)).collect(Collectors.toList());
                        for (ThingModelProperty thingModelProperty : otherList) {
                            if (thingModelProperty.getIdentifier().equals("powerstate")) {
                                thingModelProperty.setValue("1");
                            }
                        }
                    }

                    //设置相应的值
                    if (keyCode.equals("temperatureAdd") || keyCode.equals("temperatureReduce")) {
                        Integer value = Integer.parseInt(changeList.get(0).getValue().toString()) + Integer.parseInt(one.getValue());
                        if (value < 16) {
                            value = 16;
                        } else if (value > 30) {
                            value = 30;
                        }
                        changeList.get(0).setValue(value);
                    } else {
                        changeList.get(0).setValue(one.getValue());
                    }

                    //加上其他的参数
                    changeList.addAll(otherList);

                    //设置改变的thingModel
                    thingModel.setProperties(changeList);
                    //发送红外数据
                    if (keyCode.equals("temperature")) {
                        keyCode = "temperatureEq";
                    }
                } else {
                    if (keyCode.equals("close") || keyCode.equals("open")) {
                        changeList = properties.stream().filter(it -> it.getIdentifier().contains("powerstate")).collect(Collectors.toList());
                    } else if (keyCode.equals("fanSwing")) {
                        changeList = properties.stream().filter(it -> it.getIdentifier().contains("oscillatingswitch")).collect(Collectors.toList());
                    } else if (keyCode.equals("airdirection")) {
                        changeList = properties.stream().filter(it -> it.getIdentifier().contains("fancategory")).collect(Collectors.toList());
                    } else if (keyCode.equals("fanspeedAdd") || keyCode.equals("fanspeedReduce")) {
                        changeList = properties.stream().filter(it -> it.getIdentifier().contains("fanspeed")).collect(Collectors.toList());
                    } else {
                        String key = keyCode;
                        changeList = properties.stream().filter(it -> it.getIdentifier().contains(key)).collect(Collectors.toList());
                    }

                    //设置相应的值
                    if (keyCode.equals("fanspeedAdd") || keyCode.equals("fanspeedReduce")) {
                        Integer value = Integer.parseInt(changeList.get(0).getValue().toString()) + Integer.parseInt(one.getValue());
                        if (value > 3) {
                            value = 3;
                        } else if (value > 0) {
                            value = 0;
                        }
                        changeList.get(0).setValue(value);
                        keyCode = "fanspeed";
                    } else {
                        changeList.get(0).setValue(one.getValue());
                    }
                    thingModel.setProperties(changeList);
                }
                //保存识别记录
                speechRecordService.save(SpeechRecord.builder().deviceId(userDevice.getDeviceId()).userId(userDevice.getUserId()).homeId(userDevice.getHomeId()).intentName("离线语音控制").text(one.getCnName()).build());
                userDevice.setAppId(platDeviceVo.getAppId());
                userDeviceService.sendIrData(userDevice, thingModel, keyCode);
            }
        }
    }

    /**
     * 硬件获取场景
     *
     * @param platDeviceVo
     */
    public void eventSubDeviceTrigger(PlatDeviceVo platDeviceVo) {
        String masterDeviceId = platDeviceVo.getTopicDeviceId();

        UserDevice masterDevice = userDeviceService.getById(masterDeviceId);

        ValidUtils.isNullThrow(masterDevice, "设备不存在");

        List<Scene> sceneList = sceneService.list(new QueryWrapper<>(Scene.builder().homeId(masterDevice.getHomeId()).build()));

        List<SceneSendVo> dataList = org.apache.commons.compress.utils.Lists.newArrayList();

        for (Scene scene : sceneList) {
            List<SceneDevice> sceneDeviceList = sceneDeviceService.getBySceneId(scene.getId());

            log.info("comm={}", scene.getCommand());
            SceneSendVo vo = SceneSendVo.builder().sceneId(scene.getId()).command(scene.getCommand()).sceneName(scene.getSceneName()).build();

            List<SceneSendInfoVo> infoList = Lists.newArrayList();
            for (SceneDevice sceneDevice : sceneDeviceList) {
                UserDevice userDevice = userDeviceService.getById(sceneDevice.getDeviceId());
                if (userDevice == null) {
                    continue;
                }
                infoList.add(SceneSendInfoVo.builder().deviceId(sceneDevice.getDeviceId()).deviceType(userDevice.getSignalType()).type(sceneDevice.getThingModel().getProperties().get(0).getValue()).build());
            }
            vo.setDeviceList(infoList);
            dataList.add(vo);
        }

        // 设备端要求
        for (SceneSendVo vo : dataList) {
            try {
                Thread.sleep(20);
            } catch (InterruptedException e) {
                throw new RuntimeException(e);
            }
            deviceApiFeignClient.callService(CallServiceRequest.builder().method(ServiceMethodEnum.TRIGGER_INFO).appId(platDeviceVo.getAppId()).deviceId(masterDevice.getMasterDeviceId()).params(JSON.toJSON(MqttParamDto.builder().id(IdUtil.simpleUUID()).time(DateUtil.current()).data(vo).build())).productId(masterDevice.getMasterProductId()).build());
        }
    }

    /**
     * 主控设备上线
     *
     * @param platDeviceVo
     */
    public void eventSYSConnected(PlatDeviceVo platDeviceVo) {
        String topicDeviceId = platDeviceVo.getTopicDeviceId();

        //主控设备下的所有离线设备上线（排除mesh类型及虚设备）
        UserDevice masterDevice = userDeviceService.getById(topicDeviceId);
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    Thread.sleep(1000 * 9);
                } catch (InterruptedException e) {
                    throw new RuntimeException(e);
                }

                // 下发token
                HotelUserAccount hotelUserAccount = hotelUserAccountService.getById(masterDevice.getUserId());
                if (hotelUserAccount != null) {
                    //把token mqtt推送到硬件设备
                    deviceApiFeignClient.callService(CallServiceRequest.builder().method(ServiceMethodEnum.SEND_LOGIN_TOKEN).appId(platDeviceVo.getAppId()).deviceId(masterDevice.getMasterDeviceId()).params(JSON.toJSON(LoginVo.<HotelUserAccount>builder().account(hotelUserAccount.getMobile()).userInfo(hotelUserAccount).token("").params(masterDevice.getHomeId()).build())).productId(masterDevice.getMasterProductId()).build());
                    log.info("Mqtt-Send:" + ServiceMethodEnum.SEND_LOGIN_TOKEN + "  data=2");

                }

                deviceApiFeignClient.callService(CallServiceRequest.builder().method(ServiceMethodEnum.NETWORK_INFO).appId(platDeviceVo.getAppId()).deviceId(masterDevice.getMasterDeviceId()).params(JSON.toJSON(MqttOtaDto.builder().details("WIFI").build())).productId(masterDevice.getMasterProductId()).build());
            }
        }).start();

        userDeviceService.update(UserDevice.builder().status(true).statusTime(LocalDateTime.now()).build(), new QueryWrapper<>(UserDevice.builder().build()).eq("master_device_id", masterDevice.getDeviceId()));
        List<String> deviceIdList = userDeviceService.list(new QueryWrapper<>(UserDevice.builder().masterDeviceId(masterDevice.getDeviceId()).build())).stream().map(UserDevice::getDeviceId).collect(Collectors.toList());
        WsUtils.publishAllMemberByHomeId(RedisTopicConstant.TOPIC_CHANNEL_DEVICE_ONLINE, masterDevice.getHomeId(), deviceIdList);
        WsUtils.publishAllMemberByHomeId(RedisTopicConstant.TOPIC_CHANNEL_DEVICE_ONLINE_SUBSIDIARY, masterDevice.getHomeId(), masterDevice.getMasterDeviceId());
    }

    /**
     * 主控设备离线
     *
     * @param platDeviceVo
     */
    public void eventSYSDisConnected(PlatDeviceVo platDeviceVo) {
        String topicDeviceId = platDeviceVo.getTopicDeviceId();

        //判断是不是锁
        UserDevice ifLock = userDeviceService.getOne(new QueryWrapper<>(UserDevice.builder().deviceId(platDeviceVo.getTopicDeviceId()).build()));
        if (ifLock != null) {
            if (ifLock.getProductId().equals("9337719") | ifLock.getProductId().equals("9337720")) {
                //特殊处理
                List<UserDevice> deviceId = userDeviceService.list(new QueryWrapper<>(UserDevice.builder().masterDeviceId(ifLock.getMasterDeviceId()).build()));
                //状态同步
                for (int i = 0; i < deviceId.size(); i++) {
                    //把子设备设置成主控的状态
                    UserDevice userDevice = deviceId.get(i);
                    userDevice.setStatus(false);
                    userDeviceService.updateById(userDevice);
                }
                return;
            }
        }

        //主控设备下的所有在线设备离线
        UserDevice masterDevice = userDeviceService.getById(topicDeviceId);

        List<String> deviceIdList = userDeviceService.list(new QueryWrapper<>(UserDevice.builder().masterDeviceId(masterDevice.getDeviceId()).build())).stream().filter(UserDevice::getStatus).map(UserDevice::getDeviceId).collect(Collectors.toList());

        if (deviceIdList.size() == 0) {
            return;
        }
        userDeviceService.update(UserDevice.builder().status(false).downTime(LocalDateTime.now()).build(), new QueryWrapper<>(UserDevice.builder().build()).in("device_id", deviceIdList));

        deviceApiFeignClient.updatePlateDeviceStatus(UpdatePlateDeviceStatusDto.builder().status(0).downTime(LocalDateTime.now()).deviceIds(deviceIdList).build());

        WsUtils.publishAllMemberByHomeId(RedisTopicConstant.TOPIC_CHANNEL_DEVICE_OFFLINE, masterDevice.getHomeId(), deviceIdList);
        WsUtils.publishAllMemberByHomeId(RedisTopicConstant.TOPIC_CHANNEL_DEVICE_OFFLINE_SUBSIDIARY, masterDevice.getHomeId(), masterDevice.getMasterDeviceId());
    }

    /**
     * 离线执行场景上报
     *
     * @param platDeviceVo
     */
    public void eventTriggerSuccess(PlatDeviceVo platDeviceVo) {
        log.info("EventTriggerSuccessHandler={}", platDeviceVo.getHandleMessage());
        long senceId = platDeviceVo.getHandleMessage().getLong("senceId");

        List<SceneDevice> list = sceneDeviceService.getBySceneId(senceId);
        for (SceneDevice scneDevice : list) {
            UserDevice userDevice = userDeviceService.getById(scneDevice.getDeviceId());

            if (userDevice == null) {
                continue;
            }
            userDeviceService.saveChangeThingModel(userDevice, scneDevice.getThingModel());
            deviceApiFeignClient.saveTogetherProperties(SaveTogetherPropertiesDto.builder().productId(userDevice.getProductId()).physicalDeviceId(userDevice.getPhysicalDeviceId()).thingmodel((JSONObject) JSON.toJSON(scneDevice.getThingModel())).build());
        }
    }

    /**
     * 主控上报闹钟消息
     *
     * @param platDeviceVo
     */
    public void serviceClockReply(PlatDeviceVo platDeviceVo) {
        log.info("闹钟消息接收", platDeviceVo.getHandleMessage());
        UserDevice userDevice = userDeviceService.getById(platDeviceVo.getTopicDeviceId());

        JSONObject body = platDeviceVo.getHandleMessage();
        if (ZERO.compareTo(body.getInteger("code")) != 0) {
            log.error("ServiceClockReplyTopicHandler.handle:闹钟回复失败");

            deviceApiFeignClient.callService(CallServiceRequest.builder().method(ServiceMethodEnum.TRIGGER_CLOCK).appId(platDeviceVo.getAppId()).deviceId(userDevice.getMasterDeviceId()).params(JSON.toJSON(new HashMap() {{
                put("id", platDeviceVo.getTopicDeviceId());
                put("enable", userDevice.getIsDel());
            }})).productId(userDevice.getMasterProductId()).build());
            return;
        }
        deviceApiFeignClient.callService(CallServiceRequest.builder().method(ServiceMethodEnum.TRIGGER_CLOCK).appId(platDeviceVo.getAppId()).deviceId(userDevice.getMasterDeviceId()).params(JSON.toJSON(new HashMap() {{
            put("id", platDeviceVo.getTopicDeviceId());
            put("enable", userDevice.getIsDel());
        }})).productId(userDevice.getMasterProductId()).build());
    }

    /**
     * 主控绑定设备回复
     *
     * @param platDeviceVo
     */
    public void serviceDeviceBindReply(PlatDeviceVo platDeviceVo) {
        UserDevice userDevice = userDeviceService.getById(platDeviceVo.getTopicDeviceId());

        JSONObject body = platDeviceVo.getHandleMessage();
        if (ZERO.compareTo(body.getInteger("code")) != 0) {
            log.error("ServiceDeviceBindReplyTopicHandler.handle:互联设备绑定失败");

            WsUtils.publishEditMemberByHomeIdFailure(RedisTopicConstant.TOPIC_DEVICE_BIND, userDevice.getHomeId(), body.get("data"));

            return;
        }
        userDeviceService.updateBindDevice(userDevice, platDeviceVo.getHandleMessage().get("data"));

        WsUtils.publishAllMemberByHomeId(RedisTopicConstant.TOPIC_DEVICE_BIND, userDevice.getHomeId(), body.get("data"));
    }

    /**
     * 主控锁上报
     *
     * @param platDeviceVo
     */
    public void serviceLock(PlatDeviceVo platDeviceVo) {
        log.info("ServiceLockTopicHandler.handle{}", JSON.toJSONString(platDeviceVo.getHandleMessage()));
        UserDevice userDevice = userDeviceService.getById(platDeviceVo.getTopicDeviceId());
        JSONObject paramJson = platDeviceVo.getHandleMessage();

        // 解锁类型
        int type = paramJson.getInteger("enable");

        // 解锁
        if (type == 0) {
            String key = "app" + RedisConstant.wait_lock_reply_device + "player_" + userDevice.getMasterDeviceId();

            log.info("解锁主控={}", key);
            cacheService.addSeconds(key, "1", 20);

            log.info("ServiceLockTopicHandler,key={},value={}", key, cacheService.get(key).toString());
        }

        UserDevice sceneDevice = userDeviceService.getOne(new QueryWrapper<>(UserDevice.builder().masterDeviceId(userDevice.getDeviceId()).productType("scene_card").build()));

        if (sceneDevice == null) {
            log.info("ServiceLockTopicHandler无插卡取电,deviceId={}", userDevice.getDeviceId());
            return;
        }

        String identifier = "powerstate";
        List<UserDeviceMeshKey> keyList = userDeviceMeshKeyService.list(new QueryWrapper<>(UserDeviceMeshKey.builder().deviceId(sceneDevice.getDeviceId()).identifier(identifier).value(type).build()));

        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    if (!keyList.isEmpty()) {

                        for (UserDeviceMeshKey key : keyList) {
                            if (key != null && key.getSceneId() != 0L) {
                                Thread.sleep(1000 * 18);
                                bizSceneService.trigger(key.getSceneId(), OperationEnum.S_S_C);
                                break;
                            }
                        }
                    }
                } catch (Exception e) {
                    throw new RuntimeException(e);
                }
            }
        }).start();
    }

    /**
     * token 回复
     *
     * @param platDeviceVo
     */
    public void serviceLoginTokenReply(PlatDeviceVo platDeviceVo) {
        UserDevice userDevice = userDeviceService.getOne(new QueryWrapper<>(UserDevice.builder().deviceId(platDeviceVo.getTopicDeviceId()).build()));
        HotelUserAccount user = hotelUserAccountService.getById(userDevice.getUserId());
        if (user != null) {
            String token = cacheService.get(AppPlatEnum.ENTERTAINMENT_APP_ID.getCode() + "_session:account:token:" + user.getMobile());
            JSONObject respJson = new JSONObject();

            respJson.put("account", user.getMobile());
            respJson.put("userInfo", user);
            respJson.put("token", token);
            respJson.put("params", userDevice.getHomeId());

            deviceApiFeignClient.callService(CallServiceRequest.builder().method(ServiceMethodEnum.SEND_LOGIN_TOKEN).appId(platDeviceVo.getAppId()).deviceId(userDevice.getMasterDeviceId()).params(respJson.toJSONString()).productId(userDevice.getMasterProductId()).build());

            log.info("Mqtt-Send:" + ServiceMethodEnum.SEND_LOGIN_TOKEN + "  data=3");
        }
    }

    /**
     * 配网状态蓝牙设备列表
     *
     * @param platDeviceVo
     */
    public void serviceMeshUnBindReply(PlatDeviceVo platDeviceVo) {
        UserDevice userDevice = userDeviceService.getById(platDeviceVo.getTopicDeviceId());

        JSONObject body = platDeviceVo.getHandleMessage();
        if (ZERO.compareTo(body.getInteger("code")) != 0) {
            log.error("ServiceMeshUnBindReplyTopicHandler.handle:互联设备绑定失败");

            WsUtils.publishEditMemberByHomeIdFailure(RedisTopicConstant.TOPIC_MESH_UNBIND_LIST, userDevice.getHomeId(), body.get("data"));
            return;
        }

        List<DeviceDto> deviceDtoList = JSON.parseArray(body.getString("data"), DeviceDto.class);
        List<UnBindMeshDeviceVo> list = new ArrayList<>();
        for (DeviceDto deviceDto : deviceDtoList) {
            if (userDeviceService.count(new QueryWrapper<>(UserDevice.builder().deviceId(deviceDto.getDeviceId()).build())) == 0) {
                CommonResultVo<DeviceInfoDto> device = deviceApiFeignClient.getDeviceInfo(deviceDto.getDeviceId());
                if (device == null) {
                    continue;
                }
                CommonResultVo<ProductDto> product = productApiFeignClient.productInfo(ProductDto.builder().productId(device.getData().getProductId()).build());
                if (product == null) {
                    continue;
                }

                list.add(UnBindMeshDeviceVo.builder().productId(product.getData().getProductId()).productName(product.getData().getProductName()).productCode(product.getData().getProductCode()).productType(product.getData().getProductType()).imagesUrl(product.getData().getImagesUrl()).deviceId(device.getData().getDeviceId()).build());
            }
        }
        WsUtils.publishAllMemberByHomeId(RedisTopicConstant.TOPIC_MESH_UNBIND_LIST, userDevice.getHomeId(), list);
    }

    /**
     * 下发控制回复
     *
     * @param platDeviceVo
     */
    public void servicePropertiesSetReply(PlatDeviceVo platDeviceVo) {
        Map<String, Object> map = platDeviceVo.getHandleMessage();

        UserDevice userDevice = userDeviceService.getOne(new QueryWrapper<>(UserDevice.builder().deviceId((String) map.get("deviceId")).masterDeviceId(platDeviceVo.getTopicDeviceId()).build()));

        ValidUtils.isNullThrow(userDevice, CommonCodeEnum.SUB_NOT_EXIST.getCode(), "设备不存在");


        JSONObject body = platDeviceVo.getHandleMessage();
        if (ZERO.compareTo(body.getInteger("code")) != 0) {
            log.error("PropertiesSetReplyTopicHandler.handle:设置属性值失败:{}", JSON.toJSONString(body));
            WsUtils.publishEditMemberByHomeIdFailure(RedisTopicConstant.TOPIC_CHANNEL_DEVICE_PROPERTIES_SET, userDevice.getHomeId(), body.get("data"));
            return;
        }

        userDevice.setAppId(platDeviceVo.getAppId());
        userDeviceService.saveTogetherProperties(userDevice, map);
        WsUtils.publishAllMemberByHomeId(RedisTopicConstant.TOPIC_CHANNEL_DEVICE_PROPERTIES_SET, userDevice.getHomeId(), RedisTopicConstant.TOPIC_CHANNEL_DEVICE_PROPERTIES_SET);
    }

    public void serviceSignalStudyReply(PlatDeviceVo platDeviceVo) {
        log.info("ServiceSignalStudyReplyTopicHandler.handle{}", JSON.toJSONString(platDeviceVo.getHandleMessage()));
        UserDevice userDevice = userDeviceService.getById(platDeviceVo.getTopicDeviceId());
        JSONObject body = platDeviceVo.getHandleMessage();

        final JSONObject codeData = (JSONObject) body.get("data");
        JSONArray codeValue = codeData.getJSONArray("value");

        List<UserDeviceRfKey> userDeviceRfKeys = userDeviceRfKeyService.list(new QueryWrapper<>(UserDeviceRfKey.builder().deviceId(codeData.getString("deviceId")).build()));
        Long modelId = codeData.getLong("modelId");
        CommonResultVo<RfModelDto> rfModel = rfModelApiFeignClient.rfModelInfo(RfModelDto.builder().id(modelId).build());
        if (ZERO.compareTo(body.getInteger("code")) != 0 || codeValue.size() <= 19 || userDeviceRfKeys.size() <= 0) {
            log.error("SignalStudyReplyTopicHandler.handle:学码失败");
            WsUtils.publishEditMemberByHomeIdFailure(RedisTopicConstant.TOPIC_CHANNEL_STUDY, userDevice.getHomeId(), body.get("data"));
            return;
        }
        for (UserDeviceRfKey udr : userDeviceRfKeys) {
            //风扇灯特殊处理
            if ("3000001000".equals(userDevice.getProductId())) {
                udr.setCodeData(StringUtils.join(codeValue, ","));
                continue;
            }
            if ("5".equals(codeValue.get(11))) {
                //杜亚设备
                codeValue.set(16, Integer.toHexString(udr.getKeyIdx()));
            } else if ("7".equals(codeValue.get(11)) && "F202".equals(rfModel.getData().getCodeType())) {
                codeValue.set(17, Integer.toHexString(udr.getKeyIdx()));
                String code = "";
                for (int i = 13; i < 18; i++) {
                    if (i == 13) {
                        code = codeValue.getString(i);
                    } else {
                        code = xorString(code, codeValue.getString(i));
                    }
                }
                codeValue.set(18, code);
            } else if ("7".equals(codeValue.get(11))) {
                codeValue.set(17, Integer.toHexString(udr.getKeyIdx()));
                String code = "";
                for (int i = 13; i < 18; i++) {
                    if (i == 13) {
                        code = codeValue.getString(i);
                    } else {
                        code = xorString(code, codeValue.getString(i));
                    }
                }
                codeValue.set(18, code);
            } else if ("8".equals(codeValue.get(11))) {
                codeValue.set(18, Integer.toHexString(udr.getKeyIdx()));
                Long a = Long.parseLong(codeValue.getString(18), 16) + Long.parseLong(codeValue.getString(13), 16) + Long.parseLong(codeValue.getString(14), 16) + Long.parseLong(codeValue.getString(15), 16) + Long.parseLong(codeValue.getString(16), 16) + Long.parseLong(codeValue.getString(17), 16);
                String s = Long.toHexString(a & 0xFF);
                codeValue.set(19, s);
            }
            udr.setCodeData(StringUtils.join(codeValue, ","));
        }
        userDeviceRfKeyService.saveOrUpdateBatch(userDeviceRfKeys);
        List<UserDevice> maUserDeviceList = userDeviceService.list(new QueryWrapper<>(UserDevice.builder().homeId(userDevice.getHomeId()).signalType(SignalEnum.MASTER.getCode()).build()));
        for (UserDevice masterDevice : maUserDeviceList) {
            deviceApiFeignClient.callService(CallServiceRequest.builder().method(ServiceMethodEnum.RF_KEY_CHANGE).appId(platDeviceVo.getAppId()).deviceId(masterDevice.getMasterDeviceId()).params(JSON.toJSON(userDeviceRfKeys)).productId(masterDevice.getMasterProductId()).build());
        }
        WsUtils.publishAllMemberByHomeId(RedisTopicConstant.TOPIC_CHANNEL_STUDY, userDevice.getHomeId(), userDeviceRfKeys);
    }

    private static String xorString(String strHex_X, String strHex_Y) {
        //将x、y转成二进制形式
        String anotherBinary = Integer.toBinaryString(Integer.valueOf(strHex_X, 16));
        String thisBinary = Integer.toBinaryString(Integer.valueOf(strHex_Y, 16));
        String result = "";
        //判断是否为8位二进制，否则左补零
        if (anotherBinary.length() != 8) {
            for (int i = anotherBinary.length(); i < 8; i++) {
                anotherBinary = "0" + anotherBinary;
            }
        }
        if (thisBinary.length() != 8) {
            for (int i = thisBinary.length(); i < 8; i++) {
                thisBinary = "0" + thisBinary;
            }
        }
        //异或运算
        for (int i = 0; i < anotherBinary.length(); i++) {
            //如果相同位置数相同，则补0，否则补1
            if (thisBinary.charAt(i) == anotherBinary.charAt(i)) {
                result += "0";
            } else {
                result += "1";
            }
        }
        return Integer.toHexString(Integer.parseInt(result, 2));
    }

    public void serviceTopologyAddReply(PlatDeviceVo platDeviceVo) {
        JSONObject body = platDeviceVo.getHandleMessage();
        log.debug("TopoAdd body:{}", body.toJSONString());

        //主控会推两条消息上来，防后台没收到。这里去重
        String key = "mqttAddDevice" + body.getString("id");
        Integer flag = cacheService.get(key);
        if (flag != null) {
            return;
        }
        cacheService.addSeconds(key, 1, 5);

        UserDevice masterUserDevice = userDeviceService.getOne(new QueryWrapper<>(UserDevice.builder().masterDeviceId(platDeviceVo.getMasterDeviceId()).signalType(SignalEnum.MASTER.getCode()).build()), true);
        Integer ZERO = Integer.parseInt("0");
        if (ZERO.compareTo(body.getInteger("code")) != 0) {
            log.error("BizUserDeviceServiceImpl.topologyAddDevice.设备添加失败：{}", JSON.toJSONString(body));
            WsUtils.publishEditMemberByHomeIdFailure(RedisTopicConstant.TOPIC_CHANNEL_DEVICE_ADD, masterUserDevice.getHomeId(), "");
            return;
        }

        JSONObject data = body.getJSONObject("data");
        String deviceId = data.getString("deviceId");

        masterUserDevice.setAppId(platDeviceVo.getAppId());

        //设备添加逻辑处理
        userDeviceService.addMesh(masterUserDevice, deviceId);
    }

    /**
     * 扫描设备回复
     *
     * @param platDeviceVo
     * @return
     */
    public void serviceTopologyDeviceHash(PlatDeviceVo platDeviceVo) {
        UserDevice masterDevice = userDeviceService.getById(platDeviceVo.getTopicDeviceId());
        if (!platDeviceVo.getStatus()) {
            WsUtils.publishAllMemberByHomeId(RedisTopicConstant.TOPIC_CHANNEL_DEVICE_SCAN, masterDevice.getHomeId(), masterDevice);
            return;
        }

        log.info("serviceTopologyDeviceHash,platDeviceVo={}", platDeviceVo);
        String productId = platDeviceVo.getHandleMessage().getString("productId");
        if (productId != null) {
            log.info("ServiceTopologyDeviceHashTopicHandler,productId={}", productId);
            if (productId.equals("9337720") | productId.equals("9337719")) {
                List<UserDevice> list = userDeviceService.list(new QueryWrapper<>(UserDevice.builder().masterProductId(masterDevice.getMasterProductId()).deviceId(masterDevice.getMasterDeviceId()).build()));
                log.info("ServiceTopologyDeviceHashTopicHandler,list={},masterP={},masterDevice={}", list.size(), masterDevice.getMasterProductId(), masterDevice.getMasterDeviceId());
                WsUtils.publishAllMemberByHomeId(RedisTopicConstant.TOPIC_CHANNEL_DEVICE_SCAN, list.get(0).getHomeId(), JSON.parseObject(platDeviceVo.getJsonParam()));
            } else {
                //不过滤
                List<UserDevice> list = userDeviceService.list(new QueryWrapper<>(UserDevice.builder().masterProductId(masterDevice.getMasterProductId()).deviceId(masterDevice.getMasterDeviceId()).build()));

                WsUtils.publishAllMemberByHomeId(RedisTopicConstant.TOPIC_CHANNEL_DEVICE_SCAN, list.get(0).getHomeId(), JSON.parseObject(platDeviceVo.getJsonParam()));
            }
        } else {
            //不过滤
            List<UserDevice> list = userDeviceService.list(new QueryWrapper<>(UserDevice.builder().masterProductId(masterDevice.getMasterProductId()).deviceId(masterDevice.getMasterDeviceId()).build()));
            WsUtils.publishAllMemberByHomeId(RedisTopicConstant.TOPIC_CHANNEL_DEVICE_SCAN, list.get(0).getHomeId(), JSON.parseObject(platDeviceVo.getJsonParam()));
        }
    }

    /**
     * 设备OTA回复
     *
     * @param platDeviceVo
     */
    public void serviceTopologyOtaReply(PlatDeviceVo platDeviceVo) {
        UserDevice userDevices = userDeviceService.getById(platDeviceVo.getTopicDeviceId());
        JSONObject message = platDeviceVo.getHandleMessage();

        String action = message.getString("action");
        String productId = message.getString("productId");
        String deviceId = message.getString("deviceId");
        Integer code = message.getInteger("code");

        //非对全禁止查询业务做处理
        if (code != 2) {
            String hardwareversion = message.getString("hardwareversion");
            String softwareversion = message.getString("softwareversion");
            String bluetoothversion = message.getString("bluetoothversion");
            log.info("message版本号=软件版本号={},硬件版本号={}", softwareversion, hardwareversion);

            // 设备存在则更新信息
            if (userDevices != null) {
                userDevices.setHardWareVersion(hardwareversion);
                userDevices.setSoftWareVersion(softwareversion);
                userDevices.setBluetoothVersion(bluetoothversion);
                userDeviceService.updateById(userDevices);

                deviceApiFeignClient.editPlatDevice(platDeviceVo.getAppId(), PlatDeviceDto.builder().deviceId(platDeviceVo.getDeviceId()).softWareVersion(softwareversion).hardWareVersion(hardwareversion).bluetoothVersion(bluetoothversion).build());
            }
            if (Boolean.valueOf(action)) {
                //主动请求，需要升级任务
                UpgradeRecord upgradeRecord = upgradeRecordService.findUpgradeRecordByNotSuccess(platDeviceVo.getTopicDeviceId(), softwareversion, hardwareversion);
                log.info("进入升级前校验deviceId={},sof={},hard={},升级={}", platDeviceVo.getTopicDeviceId(), softwareversion, hardwareversion, upgradeRecord);
                if (upgradeRecord != null) {

                    // 升级次数小于五次
                    if (upgradeRecord.getSuccessCount() <= 5) {
                        // 更新ota升级状态
                        upgradeRecord.setIsSuccess(1);
                        upgradeRecord.setSuccessCount(upgradeRecord.getSuccessCount() + 1);
                        upgradeRecord.setSuccessTime(LocalDateTime.now());

                        // 更新设备软件版本
                        userDevices.setSoftWareVersion(softwareversion);
                        userDeviceService.updateById(userDevices);

                        //版本不相同请求更新
                        MqttOtaDto mqttOtaDto = MqttOtaDto.builder().filepath(upgradeRecord.getFilePath()).hardwareversion(hardwareversion).softwareversion(upgradeRecord.getSoftWareVersion()).productId(productId).deviceId(deviceId).time(LocalDateTime.now()).build();

                        // send ota
                        deviceApiFeignClient.callService(CallServiceRequest.builder().method(ServiceMethodEnum.OTA_UPGRADE).appId(platDeviceVo.getAppId()).deviceId(platDeviceVo.getMasterDeviceId()).params(JSON.toJSON(mqttOtaDto)).productId(platDeviceVo.getMasterProductId()).build());


                        log.info("feignDeviceAPI-Mqtt-Send:" + ServiceMethodEnum.OTA_UPGRADE.getTopic() + "=" + JSON.toJSONString(mqttOtaDto));
                        UserDevice one = userDeviceService.getOne(new QueryWrapper<>(UserDevice.builder().deviceId(deviceId).build()));
                        Home byId = homeService.getById(one.getHomeId());
                        HomeRoom byId1 = homeRoomService.getById(one.getRoomId());
                        SystemMessages systemMessages = SystemMessages.builder().type(1).homeName(byId.getHomeName()).roomName(byId1.getRoomName()).readType(0).createTime(LocalDateTime.now()).updateTime(LocalDateTime.now()).userId(one.getUserId()).homeId(one.getHomeId().intValue()).messages("网关升级成：" + upgradeRecord.getSoftWareVersion()).inType("网关升级").build();
                        systemMessagesService.save(systemMessages);

                        WsUtils.publishAllMemberByHomeId(RedisTopicConstant.TOPIC_CHANNEL_OTA_UPDATE, userDevices.getHomeId(), userDevices);

                        upgradeRecordService.updateById(upgradeRecord);
                    } else {
                        String content = "OTA升级次数超时提醒:【" + upgradeRecord.getDeviceId() + "】时间：【" + LocalDateTime.now().toString() + "】";
                        JSONObject jsonObject = new JSONObject();
                        jsonObject.put("content", content);
                        JSONObject params = new JSONObject();
                        params.put("msgtype", "text");
                        params.put("text", jsonObject);
                        try {
                            OkHttpUtils.postJson("https://oapi.dingtalk.com/robot/send?access_token=7dd69f0d564356a1ec14396e4acd6c3a62b51c1b3adffe6dc91a0238a1d147f0", params);
                        } catch (Exception e) {
                        }
                    }
                }
            }
        }
    }

    public void eventDeviceHashTopic(PlatDeviceVo platDeviceVo) {
        UserDevice userDevice = userDeviceService.getOne(new LambdaQueryWrapper<UserDevice>().eq(UserDevice::getDeviceId, platDeviceVo.getTopicDeviceId()));
        DeviceWsVo data = Optional.ofNullable(userDeviceService.getDeviceWsData(platDeviceVo.getDeviceId())).orElse(DeviceWsVo.builder().deviceId(platDeviceVo.getDeviceId()).build());
        WsResultVo wsResultVo = WsResultVo.FAILURE(platDeviceVo.getAppId(), homeUserService.getEditMemberUserIdsByHomeId(userDevice.getHomeId()), userDevice.getHomeId(), RedisTopicConstant.TOPIC_CHANNEL_DEVICE_ADD, data, "设备已被绑定");
        wsFeignClient.send(wsResultVo);
    }

    public void eventPropertiesTopic(PlatDeviceVo platDeviceVo) {
        JSONObject handleMessage = platDeviceVo.getHandleMessage();
        UserDevice userDevice = userDeviceService.getOne(new QueryWrapper<>(UserDevice.builder().deviceId(platDeviceVo.getDeviceId()).masterDeviceId(platDeviceVo.getTopicDeviceId()).build()));

        // 麻将机特殊处理
        if ("mahjong_machine".equals(platDeviceVo.getProductType())) {
            String value = handleMessage.getJSONArray("properties").getJSONObject(0).getString("value");
            Integer data = MahjongMachineUtil.hexToInteger(value);

            handleMessage.getJSONArray("properties").getJSONObject(0).put("value", data);
            ThingModel changeThingModel = JSON.parseObject(handleMessage.toJSONString(), ThingModel.class);
            userDeviceService.saveChangeThingModel(userDevice, changeThingModel);
        } else {
            ThingModel changeThingModel = JSON.parseObject(handleMessage.toJSONString(), ThingModel.class);
            userDeviceService.saveChangeThingModel(userDevice, changeThingModel);
        }

        // 蓝牙设备
        if ("2".equals(handleMessage.getString("type")) && "MESH".equals(platDeviceVo.getSignalType())) {
            platDeviceVo.setMessageTime(LocalDateTime.now());
            userDeviceService.updateById(userDevice);
        }

        //情景面板相关设备如果是type类型为2表示主动触发，且有情景按钮 需要执行场景
        if ("2".equals(handleMessage.getString("type")) && userDeviceMeshKeyService.count(new QueryWrapper<>(UserDeviceMeshKey.builder().deviceId(userDevice.getDeviceId()).build())) > 0L) {
            ThingModel changeThingModel = JSON.parseObject(handleMessage.toJSONString(), ThingModel.class);
            String identifier = changeThingModel.getProperties().get(0).getIdentifier();
            String value = changeThingModel.getProperties().get(0).getValue().toString();
            List<UserDeviceMeshKey> keyList = userDeviceMeshKeyService.list(new QueryWrapper<>(UserDeviceMeshKey.builder().deviceId(userDevice.getDeviceId()).identifier(identifier).value(Integer.valueOf(value)).build()));
            if (!keyList.isEmpty()) {
                for (UserDeviceMeshKey key : keyList) {
                    if (key != null && key.getSceneId() != 0L) {


                        if ("scene_three".equals(userDevice.getProductType())) {
                            bizSceneService.triggerThree(key.getSceneId(), OperationEnum.S_S_C);
                        } else {
                            bizSceneService.trigger(key.getSceneId(), OperationEnum.S_S_C);
                        }
                    }
                }
            }
        }

        // TODO: 2023/3/16 给APP推数据,可能要判断用户
        WsUtils.publishAllMemberByHomeId(RedisTopicConstant.TOPIC_CHANNEL_DEVICE_PROPERTIES_POST, userDevice.getHomeId(), userDevice);
    }
}