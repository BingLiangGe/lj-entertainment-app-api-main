package com.lj.iot.biz.db.smart.service.impl;


import cn.hutool.core.util.NumberUtil;
import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.google.common.collect.Lists;
import com.lj.iot.biz.db.smart.entity.*;
import com.lj.iot.biz.db.smart.service.*;
import com.lj.iot.biz.hotel.dto.*;
import com.lj.iot.biz.hotel.enums.NoticeTypeEnum;
import com.lj.iot.biz.hotel.enums.SignalEnum;
import com.lj.iot.biz.db.smart.mapper.UserDeviceMapper;
import com.lj.iot.biz.db.smart.util.PageUtil;
import com.lj.iot.biz.hotel.vo.*;
import com.lj.iot.common.base.constant.RedisConstant;
import com.lj.iot.common.base.enums.AppPlatEnum;
import com.lj.iot.common.base.enums.FileTypeEnum;
import com.lj.iot.common.base.enums.ProductTypeEnum;
import com.lj.iot.common.base.exception.CommonException;
import com.lj.iot.common.base.vo.CommonResultVo;
import com.lj.iot.common.base.dto.UserDto;
import com.lj.iot.common.redis.service.ICacheService;
import com.lj.iot.common.sso.util.LoginUtils;
import com.lj.iot.common.util.OkHttpUtils;
import com.lj.iot.common.util.ValidUtils;
import com.lj.iot.common.base.dto.ThingModel;
import com.lj.iot.common.base.dto.ThingModelProperty;
import com.lj.iot.common.util.mahjong.HeatingTableUtil;
import com.lj.iot.feign.device.DeviceApiFeignClient;
import com.lj.iot.feign.device.IrModelApiFeignClient;
import com.lj.iot.feign.device.JDataApiFeignClient;
import com.lj.iot.feign.device.ProductApiFeignClient;
import com.lj.iot.feign.device.dto.*;
import com.lj.iot.feign.device.enums.ServiceMethodEnum;
import com.lj.iot.feign.device.form.CallServiceRequest;
import com.lj.iot.iotplat.IotplatManager;
import com.lj.iot.util.WsUtils;
import io.netty.util.NettyRuntime;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import javax.annotation.Resource;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

/**
 * 用户设备表 服务实现类
 *
 * @author xm
 * @since 2022-07-13
 */
@Slf4j
@Service
public class UserDeviceServiceImpl extends ServiceImpl<UserDeviceMapper, UserDevice> implements IUserDeviceService {

    @Resource
    private ICacheService cacheService;

    @Resource
    private IHomeRoomService homeRoomService;

    @Resource
    private IUserDeviceService userDeviceService;

    @Resource
    private IUserDeviceModeService userDeviceModeService;

    @Resource
    private UserDeviceMapper userDeviceMapper;

    @Resource
    private IotplatManager iotplatManager;

    @Resource
    private IHomeService homeService;

    @Resource
    private IHotelFloorHomeService hotelFloorHomeService;

    @Resource
    private INoticeService noticeService;

    @Resource
    private IrModelApiFeignClient irModelApiFeignClient;

    @Resource
    private ProductApiFeignClient productApiFeignClient;

    @Resource
    private DeviceApiFeignClient deviceApiFeignClient;

    @Resource
    private JDataApiFeignClient jDataApiFeignClient;

    @Resource
    private IDeviceGroupService deviceGroupService;

    @Resource
    private ISceneDeviceService sceneDeviceService;

    public ScheduledThreadPoolExecutor scheduledThreadPool = new ScheduledThreadPoolExecutor(NettyRuntime.availableProcessors());

    private UserDevice addMeshDevice(UserDevice masterUserDevice, String deviceId) {

        CommonResultVo<DeviceInfoDto> dto = deviceApiFeignClient.getDeviceInfo(deviceId);

        String productId = dto.getData().getProductId();

        //查询设备是否已经绑定
        ValidUtils.noNullThrow(getById(deviceId), "设备已经被绑定");


        CommonResultVo<ProductDto> product = productApiFeignClient.productInfo(ProductDto.builder()
                .productId(productId).build());
        ValidUtils.isNullThrow(product, "产品不存在");


        UserDevice userDevice = UserDevice.builder().
                userId(masterUserDevice.getUserId()).
                deviceId(deviceId).masterDeviceId(masterUserDevice.getDeviceId()).masterProductId(masterUserDevice.getProductId())
                .productId(product.getData().getProductId()).homeId(masterUserDevice.getHomeId()).
                roomId(masterUserDevice.getRoomId())
                .signalType(product.getData().getSignalType()).
                realProductType(product.getData().getProductType()).
                productType(product.getData().getProductType()).
                topProductType(masterUserDevice.getTopProductType())
                .physicalDeviceId(masterUserDevice.getMasterDeviceId()).status(true)
                .imagesUrl(product.getData().getImagesUrl()).deviceName(product.getData().getProductName())
                .customName("")
                .appId(masterUserDevice.getAppId())
                .statusTime(LocalDateTime.now()).isShowScene(product.getData().getIsShowScene()).thingModel(product.getData().getThingModel()).build();


        PlatDeviceDto platDeviceDto = PlatDeviceDto.builder()
                .masterDeviceId(userDevice.getMasterDeviceId())
                .masterProductId(userDevice.getMasterProductId())
                .topProductType(masterUserDevice.getTopProductType())
                .physicalDeviceId(userDevice.getPhysicalDeviceId())
                .productType(product.getData().getProductType())
                .productId(userDevice.getProductId())
                .customName("")
                .deviceName(product.getData().getProductName())
                .deviceId(deviceId)
                .parentId(userDevice.getDeviceId())
                .signalType(SignalEnum.INVENTED.getCode())
                .thingModel(product.getData().getThingModel())
                .imagesUrl(product.getData().getImagesUrl())
                .realProductType(userDevice.getProductType())
                .build();

        //添加设备
        addUserDevice(userDevice, platDeviceDto);

        //添加模式数据
        addUserDeviceMode(userDevice);

        //生成设备级按键【目前情景设备需要】
        if (product.getData().getIsAddKey()) {
            addUserDeviceMeshKey(userDevice);
        }
        return userDevice;
    }


    private void addUserDeviceMode(UserDevice userDevice) {
        CommonResultVo<List<ProductModeDto>> productModeList = productApiFeignClient.productModeList(ProductModeDto.builder()
                .productId(userDevice.getProductId())
                .build());

        if (productModeList.getData().size() == 0) {
            return;
        }

        for (ProductModeDto productMode : productModeList.getData()) {
            productApiFeignClient.saveDeviceModel(SaveDeviceModelDto.builder()
                    .userId(userDevice.getUserId()).deviceId(userDevice.getDeviceId()).productId(userDevice.getProductId()).modeCode(productMode.getModeCode()).modeName(productMode.getModeName()).thingModel(productMode.getThingModel())
                    .build());
        }

        //模式实体上传
        //bizUploadEntityService.uploadEntityUserLevel(userDevice.getUserId(), DynamicEntitiesNameEnum.Model);
    }


    private void addUserDevice(UserDevice userDevice, PlatDeviceDto platDeviceDto) {

        CommonResultVo<List<ProductInventedDto>> productInventedList = productApiFeignClient.productInventedList(ProductInventedDto.builder()
                .productId(userDevice.getProductId()).build());

        List<UserDevice> userDeviceList = new ArrayList<>();

        List<PlatDeviceDto> platDeviceDtoList = Lists.newArrayList();

        //有虚设备，主设备不显示
        if (productInventedList.getData().size() != 0) {
            userDevice.setIsShow(false);
        }
        userDeviceList.add(userDevice);
        platDeviceDtoList.add(platDeviceDto);

        for (int i = 0; i < productInventedList.getData().size(); i++) {
            ProductInventedDto productInvented = productInventedList.getData().get(i);
            CommonResultVo<ProductTypeDto> productType = productApiFeignClient.getCacheProductType(productInvented.getProductType());

            CommonResultVo<ProductTypeDto> topProductType = productApiFeignClient.getTopProductType(productType.getData().getProductType());

            userDeviceList.add(UserDevice.builder()
                    .userId(userDevice.getUserId())
                    .deviceId(userDevice.getDeviceId() + "P" + i)
                    .productId(userDevice.getProductId())
                    .homeId(userDevice.getHomeId())
                    .roomId(userDevice.getRoomId())
                    .signalType(SignalEnum.INVENTED.getCode())
                    .masterDeviceId(userDevice.getMasterDeviceId()).
                    masterProductId(userDevice.getMasterProductId())
                    .parentId(userDevice.getDeviceId())
                    .physicalDeviceId(userDevice.getPhysicalDeviceId())
                    .realProductType(userDevice.getProductType())
                    .productType(productType.getData().getProductType())
                    .topProductType(topProductType.getData().getProductType())
                    .deviceName(productType.getData().getProductTypeName())
                    .customName("").thingModel(productInvented.getThingModel())
                    .imagesUrl(productType.getData().getImagesUrl())
                    .isShowScene(productInvented.getIsShowScene()).build());

            platDeviceDtoList.add(PlatDeviceDto.builder()
                    .masterDeviceId(userDevice.getMasterDeviceId())
                    .masterProductId(userDevice.getMasterProductId())
                    .topProductType(topProductType.getData().getProductType())
                    .physicalDeviceId(userDevice.getPhysicalDeviceId())
                    .productType(productType.getData().getProductType())
                    .productId(userDevice.getProductId())
                    .customName("")
                    .deviceName(productType.getData().getProductTypeName())
                    .deviceId(userDevice.getDeviceId() + "P" + i)
                    .parentId(userDevice.getDeviceId())
                    .signalType(SignalEnum.INVENTED.getCode())
                    .thingModel(productInvented.getThingModel())
                    .imagesUrl(productType.getData().getImagesUrl())
                    .realProductType(userDevice.getProductType())
                    .build());
        }


        saveBatch(userDeviceList);


        deviceApiFeignClient.addMasterDevice(AddMasterDto.builder()
                .appId(userDevice.getAppId())
                .platDeviceDtoList(platDeviceDtoList).build());

        //设备实体上传 新增的时候使用的是产品设备名。产品设备名在应用级时已经上传，所有可以去掉
        //bizUploadEntityService.uploadEntityUserLevel(userDevice.getUserId(), DynamicEntitiesNameEnum.DeviceName);

        //添加设备后推送所有主控
        for (UserDevice device : userDeviceList) {

            DeviceChangeDto param = DeviceChangeDto.builder().deviceId(device.getDeviceId()).productType(device.getProductType()).
                    topProductType(device.getTopProductType()).signalType(device.getSignalType()).build();

            deviceApiFeignClient.callService(CallServiceRequest.builder()
                    .method(ServiceMethodEnum.HOME_CHANGE)
                    .appId(userDevice.getAppId())
                    .deviceId(device.getMasterDeviceId())
                    .params(JSON.toJSONString(param))
                    .productId(device.getMasterProductId()).build());
        }
    }

    private void addUserDeviceMeshKey(UserDevice userDevice) {
        //获取产品thingmodekey数据
        CommonResultVo<List<ProductThingModelKeyDto>> productThingModelKeys = productApiFeignClient.productThingModelKeyList(ProductThingModelKeyDto.builder()
                .productId(userDevice.getProductId())
                .modelId(userDevice.getModelId() == null ? 0L : userDevice.getModelId()).build());


        for (ProductThingModelKeyDto productThingModelKey : productThingModelKeys.getData()) {
            productApiFeignClient.saveDeviceMeshKey(SaveDeviceMethKeyDto.builder()
                    .productKeyId(productThingModelKey.getId())
                    .userId(userDevice.getUserId())
                    .deviceId(userDevice.getDeviceId())
                    .keyName(productThingModelKey.getKeyName())
                    .identifier(productThingModelKey.getIdentifier())
                    .productId(userDevice.getProductId())
                    .value(productThingModelKey.getStep()).build());
        }
    }

    @Override
    public UserDevice addMesh(UserDevice masterUserDevice, String deviceId) {
        //添加设备数据
        UserDevice userDevice = new UserDevice();


        JSONObject dw = new JSONObject();

        if (getDeviceWsData(deviceId) != null) {
            dw.put("deviceId", deviceId);
        }

        try {
            userDevice = addMeshDevice(masterUserDevice, deviceId);

            log.info("发送连接====>userDevice={}", userDevice);
            // 发送连接
            if ("heating_table".equals(userDevice.getProductType())) {
                UserDevice finalUserDevice = userDevice;
                UserDevice masterDevice = getById(userDevice.getMasterDeviceId());
                UserDevice finalUserDevice2 = userDevice;
                new Thread(new Runnable() {
                    @Override
                    public void run() {
                        try {
                            log.info("取暖桌进入等待={}", finalUserDevice);
                            Thread.sleep(1000 * 30L);

                            for (int i = 0; i < 2; i++) {
                                String commend = HeatingTableUtil.sendMachineData("connection");
                                JSONObject identifierJSON = new JSONObject();

                                identifierJSON.put("value", commend.split(","));
                                identifierJSON.put("identifier", "warmCode");

                                JSONArray propertiesJson = new JSONArray();
                                propertiesJson.add(identifierJSON);

                                Map<String, Object> data = new HashMap<>();
                                data.put("productId", finalUserDevice2.getProductId());
                                data.put("deviceId", finalUserDevice2.getDeviceId());
                                data.put("properties", propertiesJson);

                                deviceApiFeignClient.callService(CallServiceRequest.builder()
                                        .method(ServiceMethodEnum.SET_PROPERTIES)
                                        .appId(masterUserDevice.getAppId())
                                        .deviceId(finalUserDevice2.getMasterDeviceId())
                                        .params(JSON.toJSONString(data))
                                        .productId(finalUserDevice.getMasterProductId()).build());
                            }
                        } catch (Exception e) {
                            throw new RuntimeException(e);
                        }
                    }
                }).start();
            }

            if ("room_lock".equals(userDevice.getProductType())) {
                UserDevice finalUserDevice1 = userDevice;
                new Thread(new Runnable() {
                    @Override
                    public void run() {
                        try {
                            log.info("进入门锁控制等待={}");
                            Thread.sleep(1000 * 5);

                            ThingModel lockThingModel = finalUserDevice1.getThingModel();

                            lockThingModel.getProperties().get(0).setValue(1);

                            Map<String, Object> data = new HashMap<>();
                            data.put("productId", finalUserDevice1.getProductId());
                            data.put("deviceId", finalUserDevice1.getPhysicalDeviceId());
                            data.put("properties", lockThingModel);

                            deviceApiFeignClient.callService(CallServiceRequest.builder()
                                    .method(ServiceMethodEnum.SET_PROPERTIES)
                                    .appId(masterUserDevice.getAppId())
                                    .deviceId(finalUserDevice1.getMasterDeviceId())
                                    .params(JSON.toJSONString(data))
                                    .productId(finalUserDevice1.getMasterProductId()).build());
                        } catch (Exception e) {
                            throw new RuntimeException(e);
                        }
                    }
                }).start();
            }
        } catch (CommonException e) {
            log.error("BizUserDeviceServiceImpl.topologyAddDevice.设备添加失败：{}", JSON.toJSONString(e.getMessage()));

            WsUtils.publishEditMemberByHomeIdFailure(com.lj.iot.common.base.constant.RedisTopicConstant.TOPIC_CHANNEL_DEVICE_ADD,
                    masterUserDevice.getHomeId(), dw, e.getMessage());

            throw e;
        }
        WsUtils.publishEditMemberByHomeIdFailure(com.lj.iot.common.base.constant.RedisTopicConstant.TOPIC_CHANNEL_DEVICE_ADD,
                masterUserDevice.getHomeId(), dw);
        return userDevice;
    }

    @Override
    public void saveTogetherProperties(UserDevice userDevice, Map<String, Object> map) {
        ThingModel changeThingModel = JSON.parseObject(JSON.toJSONString(map), ThingModel.class);
        saveChangeThingModel(userDevice, changeThingModel);

        deviceApiFeignClient.saveTogetherProperties(SaveTogetherPropertiesDto.builder()
                .productId(userDevice.getProductId())
                .physicalDeviceId(userDevice.getPhysicalDeviceId())
                .thingmodel(new JSONObject(map)).build());
    }

    @Override
    public void updateBindDevice(UserDevice userDevice, Object data) {
        Map<String, Object> deviceData = (Map<String, Object>) data;
        String groupId = (String) deviceData.get("groupId");

        DeviceGroup deviceGroup = new DeviceGroup();
        deviceGroup.setGroupId(groupId);
        List<DeviceGroup> groupList = deviceGroupService.list(new QueryWrapper<>(DeviceGroup.builder().userId(userDevice.getUserId()).build()).groupBy("group_id"));

        List<DeviceGroup> delGroupList = deviceGroupService.list(new QueryWrapper<>(DeviceGroup.builder().groupId(groupId).build()));
        for (int i = 0; i < delGroupList.size(); i++) {
            sceneDeviceService.remove(new QueryWrapper<>(SceneDevice.builder().deviceId(delGroupList.get(i).getDeviceId()).build()));

        }
        //让用户设备表同步
        if (delGroupList.size() == 0) {
            List<UserDevice> list = list(new QueryWrapper<>(UserDevice.builder().groupId(groupId).build()));
            for (int i = 0; i < list.size(); i++) {
                UserDevice user = list.get(i);
                user.setGroupId("");
                updateById(user);
            }
        }

        //删除旧有的数据
        deviceGroupService.remove(new QueryWrapper<>(deviceGroup));
        update(UserDevice.builder().groupId("").build(), new UpdateWrapper<UserDevice>().eq("group_Id", groupId));
        if (deviceData.get("deviceList") != null) {
            List<DeviceGroup> deviceList = new ArrayList<DeviceGroup>();
            List<Map<String, String>> deviceLists = (List<Map<String, String>>) deviceData.get("deviceList");
            for (int i = 0; i < deviceLists.size(); i++) {
                Map<String, String> stringStringLinkedHashMap = deviceLists.get(i);
                String physicalDeviceId = stringStringLinkedHashMap.get("physicalDeviceId");
                String identifier = stringStringLinkedHashMap.get("identifier");
                UserDevice us = matchUserDevice(physicalDeviceId, identifier);
                if (us != null) {
                    DeviceGroup build = DeviceGroup.builder().deviceId(us.getDeviceId()).groupId(groupId).createTime(LocalDateTime.now()).updateTime(LocalDateTime.now()).userId(userDevice.getUserId())
                            //.groupName("分组"+(groupList.size()+1))
                            .groupName("分组").build();
                    deviceList.add(build);
                }
            }
            if (deviceList.size() > 1) {
                //多练多控新增或者删除
                for (int i = 0; i < deviceList.size(); i++) {
                    //更新用户设备的组信息
                    updateById(UserDevice.builder().groupId(groupId).deviceId(deviceList.get(i).getDeviceId()).build());
                }
                //保存新的组信息
                deviceGroupService.saveBatch(deviceList);
                //新增动作可以删除场景
                for (int i = 0; i < deviceList.size(); i++) {
                    sceneDeviceService.remove(new QueryWrapper<>(SceneDevice.builder().deviceId(deviceList.get(i).getDeviceId()).build()));
                }
            }
        }
    }

    @Override
    public String getIrData(String productType, IrModelDto irModel, ThingModel thingModel, Integer keyIndex) {
        String dataIndex = getDataIndex(productType, irModel, thingModel, keyIndex);
        String data = cacheService.get("IR_CODE:" + irModel.getFileId() + ":" + dataIndex);
        if (data != null) {
            return data;
        }

        // 自学码
        if (checkSelfStudyCode(irModel.getFileId())) {
            CommonResultVo<JDatDto> jDat = null;
            if ("010003".equals(irModel.getFileId())) {
                jDat = jDataApiFeignClient.getByTags(irModel.getFileId() + "_" + "X-X-X-X-X-" + dataIndex);
            } else {
                jDat = jDataApiFeignClient.getByTags(irModel.getFileId() + "_" + dataIndex);
            }
            return jDat.getData().getDats();
        }
        //通过接口获取码[解码,保存,返回]
        data = syncData(irModel.getFileId(), dataIndex);
        ValidUtils.isNullThrow(data, "当前遥控器无此按键");
        cacheService.addSeconds("IR_CODE:" + irModel.getFileId() + ":" + dataIndex, data, 300);

        return data;
    }

    public String syncData(String fileId, String dataIndex) {
        try {
            Map<String, String> map = new HashMap<>();
            map.put("mac", "ff92e0f2cd6d30a5");

            if (dataIndex.indexOf("-") == -1) {
                map.put("keyid", dataIndex);
            } else {
                map.put("par", dataIndex);
            }
            map.put("kfid", fileId);
            String result = OkHttpUtils.get("http://47.100.238.205/ljwl/keyevent.php", map);
            JSONObject jsonObject = JSON.parseObject(result);
            String data = jsonObject.getString("irdata");

            ValidUtils.isNullThrow(data, "不支持该品牌型号");
            //解码
            return decode(data);

        } catch (Exception e) {
            log.error("BizIrDataServiceImpl.syncData", e);
            throw CommonException.FAILURE("不支持该品牌型号");
        }
    }

    static char pwda[] = {
            0x88, 0x9E, 0xA3, 0x31, 0x72, 0xEE, 0xDC, 0x50, 0x0E, 0xA7, 0x94, 0xEB, 0x34, 0x7A, 0xB9, 0x12,
            0x8F, 0xAB, 0x87, 0xCE, 0x20, 0xC2, 0x7E, 0x85, 0x11, 0x6B, 0xC7, 0x62, 0x2F, 0x73, 0x06, 0xDD,
            0x69, 0x6A, 0x4D, 0x84, 0xE3, 0x29, 0x17, 0x25, 0x10, 0x0F, 0x08, 0x3E, 0x4F, 0xE9, 0x36, 0x38,
            0x0D, 0x82, 0xA6, 0xB4, 0x7F, 0x04, 0x63, 0xC9, 0x22, 0x66, 0x6F, 0x86, 0x3F, 0x59, 0xDE, 0x47,
            0x77, 0xDB, 0xC6, 0x58, 0x7B, 0x8C, 0x9A, 0xC5, 0x83, 0x23, 0xD4, 0xB1, 0xA8, 0xAF, 0xFA, 0xAE,
            0x43, 0x1E, 0xF0, 0xEF, 0xC0, 0x26, 0x07, 0x79, 0x75, 0x2A, 0xBD, 0x27, 0xD7, 0xDA, 0xAC, 0xAA,
            0xE1, 0xE6, 0xDF, 0x89, 0xC4, 0x92, 0x6E, 0xE8, 0xF9, 0x56, 0xB3, 0xA2, 0x44, 0xD5, 0xCC, 0x1D,
            0x71, 0xCD, 0x45, 0x70, 0x51, 0x68, 0xFB, 0x4B, 0x97, 0x65, 0x2C, 0x6C, 0x0A, 0xC3, 0xFC, 0xD3,
            0x09, 0x46, 0x95, 0xED, 0xE0, 0x8A, 0xB6, 0x2E, 0xE7, 0x7D, 0x42, 0xCA, 0x53, 0x5C, 0x4C, 0x93,
            0xD8, 0x49, 0x96, 0xF2, 0xD6, 0x6D, 0x1C, 0x14, 0x91, 0x35, 0x3D, 0xD9, 0x21, 0xE4, 0x8B, 0x18,
            0x40, 0x98, 0x37, 0xFD, 0x9B, 0xF7, 0xA1, 0x2D, 0xBC, 0x55, 0x4A, 0x33, 0x9D, 0x24, 0xF6, 0xB7,
            0x39, 0x99, 0x8E, 0x5E, 0xBF, 0x41, 0xFF, 0x19, 0x02, 0xCF, 0xBA, 0x3C, 0x28, 0xE5, 0x15, 0x5D,
            0x30, 0x5B, 0xD2, 0xEA, 0xA9, 0x81, 0xB8, 0x61, 0x05, 0x2B, 0x13, 0xD0, 0xAD, 0x3B, 0xF4, 0x01,
            0x0B, 0xA0, 0x90, 0xFE, 0x1B, 0x64, 0x1A, 0x16, 0xC1, 0x67, 0x5F, 0xF1, 0xF8, 0x48, 0x3A, 0x60,
            0x54, 0xB0, 0xCB, 0x8D, 0x9C, 0xA4, 0xB2, 0x0C, 0xF5, 0xF3, 0x00, 0x32, 0xC8, 0x57, 0xEC, 0x74,
            0x4E, 0x7C, 0x76, 0xBE, 0x80, 0xA5, 0xB5, 0xE2, 0x9F, 0x1F, 0xD1, 0x5A, 0x52, 0xBB, 0x03, 0x78
    };

    static char pwdb[] = {
            0x89, 0x9A, 0xB0, 0x09, 0xE9, 0x84, 0x26, 0x7E, 0x7C, 0x55, 0x92, 0xF3, 0x1E, 0xBA, 0xEC, 0x6C,
            0x72, 0x11, 0x76, 0x14, 0x73, 0xB7, 0xA0, 0x1F, 0xF5, 0x12, 0xA8, 0xBE, 0xE2, 0x21, 0xEF, 0xA5,
            0x33, 0x2E, 0xFF, 0x29, 0x38, 0x70, 0x8A, 0xF4, 0xB9, 0xE1, 0x82, 0xE4, 0xDB, 0xEB, 0x1D, 0x52,
            0xFD, 0x98, 0x64, 0xAD, 0x93, 0x36, 0x4E, 0x3E, 0x5B, 0x3D, 0x04, 0xA4, 0xA9, 0x17, 0x1B, 0xA7,
            0xD8, 0x78, 0x71, 0x99, 0x19, 0x01, 0x6F, 0x8B, 0x79, 0xA3, 0x77, 0x24, 0xF2, 0x85, 0xC6, 0x31,
            0x9B, 0xC3, 0x8D, 0x37, 0xA6, 0xD2, 0x35, 0x83, 0xFE, 0x6D, 0xFA, 0x4A, 0x62, 0xF1, 0x69, 0x03,
            0x6A, 0x0F, 0x42, 0x97, 0x43, 0x4B, 0x53, 0x91, 0xCB, 0x5E, 0xD7, 0x68, 0x34, 0x8E, 0x7D, 0xCD,
            0x57, 0x95, 0x39, 0x2A, 0x49, 0x06, 0x1A, 0x63, 0xE5, 0x0D, 0x66, 0x5F, 0x32, 0xB4, 0x54, 0xD3,
            0x44, 0x65, 0x9C, 0xD9, 0x9F, 0xD1, 0x60, 0x05, 0x3B, 0x13, 0xC5, 0x46, 0x41, 0xF6, 0xC0, 0xBD,
            0xCA, 0x08, 0xFC, 0x9D, 0x0A, 0xD0, 0xBF, 0x6B, 0x67, 0x27, 0xAC, 0x61, 0x9E, 0x59, 0x7B, 0x0B,
            0x5A, 0xC7, 0x15, 0x86, 0xEE, 0x48, 0x1C, 0xE3, 0x47, 0xEA, 0x8F, 0x2F, 0xC8, 0x2B, 0x87, 0xC1,
            0x22, 0xF7, 0x5D, 0x07, 0x56, 0xC4, 0xF8, 0xE0, 0x10, 0xAF, 0x8C, 0xCF, 0x00, 0x02, 0xF9, 0x16,
            0xD6, 0x23, 0x4F, 0x58, 0x75, 0x7F, 0x0C, 0xD4, 0x2D, 0xE7, 0xE8, 0x0E, 0x7A, 0xAE, 0xB8, 0x88,
            0x30, 0x90, 0x45, 0xB2, 0x40, 0xE6, 0x74, 0xAA, 0xB3, 0x5C, 0xED, 0xBB, 0xDE, 0x4C, 0xB5, 0x3A,
            0x51, 0x3C, 0xC2, 0x50, 0xB6, 0xA2, 0x3F, 0xF0, 0x2C, 0xDC, 0xDA, 0x94, 0xDF, 0xAB, 0x28, 0x81,
            0xBC, 0xFB, 0x25, 0xB1, 0xCC, 0xA1, 0xD5, 0x18, 0x80, 0x96, 0xC9, 0xCE, 0x20, 0x6E, 0x4D, 0xDD
    };

    static char pwdc[] = {
            0x80, 0x54, 0xA3, 0xCE, 0xB2, 0xCB, 0x6B, 0x4A, 0x3E, 0xB1, 0x96, 0x8C, 0x7A, 0x08, 0x99, 0x18,
            0x0E, 0x33, 0x30, 0x8D, 0x15, 0x13, 0x51, 0xB4, 0x3B, 0x7E, 0xAD, 0x59, 0x65, 0x60, 0x4E, 0x6E,
            0xF2, 0x3A, 0xF7, 0xCC, 0x27, 0x52, 0x26, 0xF3, 0xD8, 0x35, 0x24, 0xEB, 0xDF, 0x90, 0x86, 0x9D,
            0x38, 0xF9, 0x31, 0x0D, 0x5F, 0x87, 0x3F, 0xE8, 0xD1, 0xE9, 0x8E, 0xA6, 0xBA, 0xEA, 0xC8, 0x36,
            0xA7, 0xC1, 0x6D, 0x5E, 0x82, 0xEC, 0x4C, 0xB0, 0xDB, 0xA8, 0x00, 0x17, 0x4B, 0x32, 0x37, 0xA2,
            0x91, 0xA0, 0x34, 0x58, 0x92, 0x03, 0xE6, 0x8B, 0xFA, 0xE0, 0x5D, 0xC4, 0xDA, 0x95, 0xEE, 0x45,
            0xD0, 0xDD, 0x70, 0xFC, 0xB8, 0x0C, 0xCA, 0xCF, 0xBF, 0x3D, 0x5A, 0xC3, 0xC0, 0xF8, 0x76, 0xAB,
            0xFB, 0x40, 0x44, 0xB6, 0x71, 0xD7, 0xE7, 0x3C, 0x8F, 0x79, 0x84, 0xC7, 0x66, 0x22, 0x20, 0x41,
            0x25, 0x9C, 0x2F, 0x74, 0xC9, 0x9F, 0x29, 0x1E, 0x7C, 0xED, 0x55, 0x63, 0xDE, 0x2C, 0x16, 0x19,
            0x6F, 0x05, 0xE3, 0x6C, 0xA1, 0x0B, 0x4F, 0x53, 0x2E, 0x09, 0x46, 0xC2, 0x85, 0x62, 0xF4, 0x88,
            0x9B, 0x69, 0xB9, 0x1A, 0x68, 0x81, 0xBE, 0xD2, 0xB3, 0x93, 0xF0, 0x39, 0x4D, 0x5C, 0x1C, 0x67,
            0x1B, 0x56, 0x47, 0x7D, 0x61, 0x97, 0x49, 0x7B, 0xC5, 0xCD, 0xAE, 0x06, 0xFE, 0x2D, 0xA4, 0x50,
            0x94, 0x8A, 0x73, 0x04, 0xA9, 0x64, 0x98, 0xD4, 0xAA, 0xB5, 0x43, 0x57, 0x1D, 0xF1, 0x78, 0xC6,
            0xE5, 0x89, 0xE2, 0x0F, 0x07, 0x7F, 0x83, 0xAC, 0x42, 0xFD, 0x0A, 0x28, 0xAF, 0xBD, 0x12, 0xDC,
            0x23, 0x2B, 0xF6, 0xEF, 0xD5, 0xB7, 0x9A, 0xD6, 0x75, 0xF5, 0x72, 0x21, 0xA5, 0x1F, 0x6A, 0x5B,
            0x2A, 0xE4, 0x01, 0x14, 0x9E, 0x48, 0x77, 0xBB, 0x10, 0xFF, 0xE1, 0xD9, 0xD3, 0x02, 0xBC, 0x11
    };

    public static String decode(String srcDataHis) {
        log.info("decode start srcDataHis={}", srcDataHis);
        if (StringUtils.isBlank(srcDataHis)) {
            return null;
        }
        String[] split = srcDataHis.split(",");
        byte[] srcData = new byte[split.length];
        int dataLen = srcData.length;
        for (int i = 0; i < split.length; i++) {
            String s = split[i].replaceAll(" ", "").replaceAll("\n", "").trim();
            if (StringUtils.isBlank(s)) {
                dataLen--;
                continue;
            }
            srcData[i] = (byte) Integer.parseInt(s, 16);
            //System.out.print(srcData[i]+" ");
        }
        //System.out.println();
        byte[] dstData = new byte[256];
        int K1, K2, K3, pv;
        int scnt = 0;
        K1 = srcData[0];
        K2 = (dataLen - 1);
        dstData[0] = (byte) K2;

        for (K3 = 1; K3 < dataLen; K3++) {
            if (K1 < 0) {
                K1 += 256;
            }
            pv = (pwda[K3] + pwdb[K2] - pwdc[K1]) % 256;
            dstData[K3] = (byte) (srcData[K3] ^ pv);
        }

        if (dstData[3] != 0) {
            scnt++;
            if (scnt % 2 != 0) {
                if (!"ff".equalsIgnoreCase(byteToHex(dstData[3]))) {
                    int tempIndex = dstData[3];
                    if (tempIndex < 0) {
                        tempIndex += 256;
                    }
                    dstData[tempIndex] = (byte) (dstData[tempIndex] ^ dstData[4]);
                } else {
                    K1 = dstData[26];
                    K2 = dstData[27];
                    K3 = dstData[28];
                    dstData[26] = dstData[29];
                    dstData[27] = dstData[30];
                    dstData[28] = dstData[31];
                    dstData[29] = dstData[32];
                    dstData[30] = (byte) K1;
                    dstData[31] = (byte) K2;
                    dstData[32] = (byte) K3;
                }
            }
        }

        int realLenth = dstData.length;
        for (int i = dstData.length - 1; i >= 0; i--) {
            if ((int) dstData[i] != 0) {
                realLenth = i + 2;//加一个后缀0
                break;
            }
        }
        String[] result = new String[realLenth];
        for (int i = 0; i < realLenth; i++) {
            result[i] = byteToHex1(dstData[i]);
        }
        String ret = String.join(",", result);
        log.info("decode end ret={}", ret);
        return ret;
    }

    private final static String[] hexArray = {"0", "1", "2", "3", "4", "5", "6", "7", "8", "9", "A", "B", "C", "D", "E", "F"};

    public static String byteToHex1(byte n) {
        try {
            return byteToHex(n & 0xFF);
        } catch (Exception e) {
            e.printStackTrace();
            System.out.println(n);
        }
        return "";
    }

    public static String byteToHex(int n) {
        if (n < 0) {
            n = n + 256;
        }
        int d1 = n / 16;
        int d2 = n % 16;
        return hexArray[d1] + hexArray[d2];
    }

    public boolean checkSelfStudyCode(String fileId) {
        String[] saleStudys = {"999991", "999992", "999998", "999981", "999980", "999970", "999999", "9999991"
                , "9999992", "9999993", "9999994", "9999995", "9999996", "9999997", "9999998", "9999999", "99999910"
                , "99999911", "99999912", "99999913", "99999914", "99999915", "99999916", "99999917", "99999918", "99999919"
                , "99999920", "99999921", "99999922", "99999923", "99999924", "70000000"};

        for (String code : saleStudys
        ) {
            // 为自学码
            if (code.equals(fileId)) {
                return true;
            }
        }
        return false;
    }

    public String getDataIndex(String productType, IrModelDto irModel, ThingModel thingModel, Integer keyIndex) {
        String dataIndex = keyIndex + "";

        //空调的需要特殊处理(空调全属性控制)
        if (ProductTypeEnum.AC.getCode().equals(productType)) {
            Map<String, ThingModelProperty> thingModelMap = thingModel.thingModel2Map();
            try {
                int i = 0;
                int powerstate = NumberUtil.parseInt(thingModelMap.get("powerstate").getValue() + "");
                if (powerstate == 0) {
                    i = 1;
                }
                //dataIndex = NumberUtil.parseInt(thingModelMap.get("powerstate").getValue()+"") +
                dataIndex = NumberUtil.parseInt(i + "") +
                        "-" + NumberUtil.parseInt(thingModelMap.get("workmode").getValue() + "") +
                        "-" + (NumberUtil.parseInt(thingModelMap.get("temperature").getValue() + "") - 16) +
                        "-" + NumberUtil.parseInt(thingModelMap.get("fanspeed").getValue() + "") +
                        "-" + NumberUtil.parseInt(thingModelMap.get("airdirection").getValue() + "") +
                        "-";
            } catch (Exception e) {
                log.error("BizIrDataServiceImpl.getDataIndex", e);
                throw CommonException.FAILURE("空调设备物模型数据有误");
            }
            if (FileTypeEnum.SIX_X.getCode().equals(irModel.getFileType())) {
                dataIndex += "X";
            } else if (FileTypeEnum.SIX_N.getCode().equals(irModel.getFileType())) {
                dataIndex += keyIndex;
            } else if (FileTypeEnum.KEY_3.getCode().equals(irModel.getFileType())) {
                dataIndex = keyIndex + "";
            } else {
                throw CommonException.FAILURE("红外码类型不正确,联系管理员处理");
            }
        }
        return dataIndex;
    }

    @Override
    public void sendIrData(UserDevice userDevice, ThingModel changeThingModel, String keyCode) {
        String key = "send_ir" + RedisConstant.wait_device + "_" + keyCode + ":" + userDevice.getDeviceId();

        UserDevice masterUserDevice = masterStatus(userDevice.getMasterDeviceId());

        if (cacheService.get(key) != null && "213350486".equals(masterUserDevice.getProductId())) {
            log.info("空调触发指定时间不发送码,deviceId={}", userDevice.getMasterDeviceId());
            return;
        }

        CommonResultVo<IrModelDto> irModel = irModelApiFeignClient.irModelInfo(IrModelDto.builder()
                .id(userDevice.getModelId()).build());
        ValidUtils.isNullThrow(irModel.getData(), "红外设备模型数据不存在");

        List<ThingModelProperty> changeThingModelProperties = changeThingModel.getProperties();
        ValidUtils.isNullThrow(changeThingModelProperties, "属性数据不能为空");

        CommonResultVo<ProductThingModelKeyDto> productThingModelKeyDto = productApiFeignClient.getProductThingModelKey(ProductThingModelKeyDto.builder()
                .modelId(userDevice.getModelId())
                .productId(userDevice.getProductId())
                .keyCode(keyCode)
                .build());

        ProductThingModelKeyDto productThingModelKey = productThingModelKeyDto.getData();

        //获取红外码
        String irData = getIrData(userDevice.getRealProductType(), irModel.getData(), changeThingModel, productThingModelKey.getKeyIdx());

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

            scheduledThreadPool.schedule(() -> {
                Map<String, Object> data = new HashMap<>();
                data.put("signalType", com.lj.iot.common.base.enums.SignalEnum.IR.getCode());
                data.put("signal", irData.split(","));
                data.put("extendData", extend);

                deviceApiFeignClient.callService(CallServiceRequest.builder()
                        .method(ServiceMethodEnum.SEND_IR_CODE)
                        .appId(userDevice.getAppId())
                        .deviceId(masterUserDevice.getMasterDeviceId())
                        .params(JSON.toJSONString(data))
                        .productId(masterUserDevice.getMasterProductId()).build());

            }, (long) productThingModelKey.getDelay() * t, TimeUnit.MILLISECONDS);

            cacheService.add(key, "1", 8500, TimeUnit.MILLISECONDS);
        }

        deviceApiFeignClient.saveTogetherProperties(SaveTogetherPropertiesDto.builder()
                .thingmodel((JSONObject) JSON.toJSON(changeThingModel))
                .physicalDeviceId(userDevice.getPhysicalDeviceId())
                .productId(userDevice.getProductId()).build());
    }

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

    @Override
    public void sos(UserDevice masterUserDevice) {
        Home home = homeService.getById(masterUserDevice.getHomeId());
        HomeRoom homeRoom = homeRoomService.getById(masterUserDevice.getRoomId());

        Notice notice = Notice.builder()
                .userId(masterUserDevice.getUserId())
                .deviceId(masterUserDevice.getDeviceId())
                .homeId(home.getId())
                .remarks(home.getHomeName() + "呼救")
                .roomId(homeRoom.getId())
                .type(NoticeTypeEnum.SOS.getCode())
                .build();

        //查询是否是酒店用户
        HotelFloorHome hotelFloorHome = hotelFloorHomeService.getOne(new QueryWrapper<>(HotelFloorHome.builder()
                .homeId(home.getId())
                .build()));
        if (hotelFloorHome != null) {
            notice.setHotelId(hotelFloorHome.getHotelId());
        }

        //保存数据
        noticeService.save(notice);

        WsUtils.publishAllMemberByHomeId(com.lj.iot.common.base.constant.RedisTopicConstant.TOPIC_SOS,
                masterUserDevice.getHomeId(), notice);
    }

    @Override
    public HotelCallVo getDeviceHotelCall(String masterDeviceId) {
        return userDeviceMapper.getDeviceHotelCall(masterDeviceId);
    }

    @Override
    public List<String> editDeviceContextStatus() {
        return userDeviceMapper.editDeviceContextStatus();
    }

    @Override
    public WatchInfoVo findWatchInfo(String deviceId) {
        return userDeviceMapper.findWatchInfo(deviceId);
    }

    @Override
    public CommonResultVo<String> sendTokenComment() {
        return CommonResultVo.SUCCESS();
    }

    @Override
    public PageUtil<UserDevice> findHotelDevicePage(Integer pageIndex, Integer pageSize, UserDevice userDevice) {
        PageUtil<UserDevice> page = new PageUtil<UserDevice>();

        page.setRows(userDeviceMapper.findHotelDevicePageLimit(pageIndex, pageSize, userDevice));
        page.setTotal(userDeviceMapper.findHotelDevicePageCount(userDevice));
        return page;
    }

    @Override
    public PageUtil<UserDevice> findUserDeviceWithOta(Integer pageIndex, Integer pageSize, UserDevice userDevice) {
        PageUtil<UserDevice> pageUtil = new PageUtil<UserDevice>();

        pageUtil.setRows(userDeviceMapper.findUserDeviceWithOtaLimit(pageIndex, pageSize, userDevice));
        pageUtil.setTotal(userDeviceMapper.findUserDeviceWithOtaLimitCount(userDevice));
        return pageUtil;
    }

    @Override
    public List<UserDevice> selectUserDeviceWith3326(Long homeId) {
        return this.list(new QueryWrapper<>(UserDevice.builder()
                .homeId(homeId)
                .productType("gatway_touch")
                .build()));
    }

    @Override
    public void updateUserDeviceStatusBatch(List<String> deviceIds) {
        UpdateWrapper<UserDevice> updateWrapper = new UpdateWrapper<>();

        updateWrapper.in("device_id", deviceIds);
        updateWrapper.set("status", 0);
        update(updateWrapper);
    }

    @Override
    public List<String> findMasterDeviceDownStatus() {
        return userDeviceMapper.findMasterDeviceDownStatus();
    }

    @Override
    public List<String> findWatchDeviceDownStatus() {
        return userDeviceMapper.findWatchDeviceDownStatus();
    }

    @Override
    public List<String> findUserDeviceChirStatus() {
        return userDeviceMapper.findUserDeviceChirStatus();
    }

    @Override
    public IPage<UserDevice> customPage(UserDevicePageDto pageDto) {
        return this.baseMapper.customPage(new Page<>(pageDto.current,pageDto.size), pageDto);
    }

    @Override
    public UserDeviceStatisticsVo statistics(UserDevicePageDto pageDto) {
        return UserDeviceStatisticsVo.builder()
                .online(this.baseMapper.online(pageDto))
                .offline(this.baseMapper.offline(pageDto))
                .build();
    }

    @Override
    public IPage<UserDeviceVo> customShowPage(HomeIdRoomIdPageDto pageDto) {
        return this.baseMapper.customShowPage(new Page<>(pageDto.current,pageDto.size), pageDto);
    }

    @Override
    public List<UserDevice> masterList(HomeIdDto dto) {
        List<UserDevice> list = this.list(new QueryWrapper<>(UserDevice.builder()
                .homeId(dto.getHomeId())
                .signalType(SignalEnum.MASTER.getCode())
                .build()));

        HomeRoom homeRoom;
        for (UserDevice userDevice : list) {
            homeRoom = homeRoomService.getById(userDevice.getRoomId());

            if (homeRoom == null) {
                continue;
            }

            int size = userDeviceService.list(new QueryWrapper<>(UserDevice.builder()
                    .masterDeviceId(userDevice.getDeviceId())
                    .build())
                    .ne("signal_type", SignalEnum.MASTER.getCode())
                    .ne("signal_type", SignalEnum.IR.getCode())
                    .notLike("product_type", "%switch%")
                    .ne("signal_type", SignalEnum.RF.getCode())).size();

            ProductDto product = iotplatManager.productInfo(userDevice.getProductId());

            if (product != null) {
                userDevice.setImagesUrl(product.getImagesUrl());
            }

            userDevice.setUserDeviceSize(size);

            userDevice.setRoomName(homeRoom.getRoomName());
        }
        return list;
    }

    @Override
    public List<UserDevice> masterHotelList(HomeIdDto dto) {
        List<UserDevice> list = this.list(new QueryWrapper<>(UserDevice.builder()
                .homeId(dto.getHomeId())
                .signalType(SignalEnum.MASTER.getCode())
                .build()));

        HomeRoom homeRoom;
        for (UserDevice userDevice : list) {
            homeRoom = homeRoomService.getById(userDevice.getRoomId());
            int size = userDeviceService.list(new QueryWrapper<>(UserDevice.builder()
                    .masterDeviceId(userDevice.getDeviceId())
                    .build())
                    .notLike("product_type", "%switch%")).size();
            userDevice.setUserDeviceSize(size);

            userDevice.setRoomName(homeRoom.getRoomName());
            ProductDto product = iotplatManager.productInfo(userDevice.getProductId());

            if (product != null) {
                userDevice.setImagesUrl(product.getImagesUrl());
            }
        }
        return list;
    }

    @Override
    public List<UserDeviceFilterVo> listBySetRoomId(Set<Long> roomIdSet) {
        return this.baseMapper.listBySetRoomId(roomIdSet);
    }

    @Override
    public List<UserDeviceFilterVo> listByMasterDeviceId(String masterDeviceId) {
        return this.baseMapper.listByMasterDeviceId(masterDeviceId);
    }

    @Override
    public List<UserDeviceFilterVo> listByHomeId(Long homeId) {
        return this.baseMapper.listByHomeId(homeId);
    }

    @Override
    public List<UserDeviceVo> showSceneList(HomeRoomIdDto dto) {
        return this.baseMapper.showSceneList(dto.getRoomId(), dto.getHomeId());
    }

    @Override
    public UserDevice findDeviceByDeviceIdAndUserId(String targetId, String userId) {
        return this.getOne(new QueryWrapper<>(UserDevice.builder()
                .deviceId(targetId)
                .userId(userId).build()));
    }

    @Override
    public List<UserDevice> listByUserIdAndProductTypes(String userId, List<String> productTypes) {

        return this.list(new QueryWrapper<>(UserDevice.builder()
                .userId(userId)
                .build()).in("product_type", productTypes));
    }

    @Override
    public List<UserDevice> listEnableBindDevice(String masterDeviceId) {
        return this.baseMapper.listEnableBindDevice(masterDeviceId, null, null);
    }

    @Override
    public List<UserDevice> listEnableBindDevice(List<String> deviceIds, String userId, String masterDeviceId) {
        return this.baseMapper.listEnableBindDevice(masterDeviceId, deviceIds, userId);
    }

    @Override
    public UserDevice masterStatus(String masterDeviceId) {
        return masterStatus(masterDeviceId, null);
    }

    @Override
    public UserDevice masterStatus(String masterDeviceId, String userId) {

        UserDevice masterDevice = cacheService.get(masterDeviceId);
        if (masterDevice == null) {
            masterDevice = this.getOne(new QueryWrapper<>(UserDevice.builder()
                    .deviceId(masterDeviceId)
                    .signalType(SignalEnum.MASTER.getCode())
                    .build()));
            ValidUtils.isNullThrow(masterDevice, "主控设备不存在");
            cacheService.addSeconds("userDevice:" + masterDeviceId, masterDevice, 10);
        }
        ValidUtils.isFalseThrow(masterDevice.getStatus(), "主控设备已离线,device_id=" + masterDevice.getDeviceId());
        if (userId != null) {
            ValidUtils.isFalseThrow(masterDevice.getUserId().equals(userId), "主控数据不存在");
        }
        return masterDevice;
    }

    /**
     * 红外、射频、蓝牙、主控修改物理模型
     *
     * @param userDevice
     * @param changeThingModel
     */
    @Override
    public void saveChangeThingModel(UserDevice userDevice, ThingModel changeThingModel) {
        List<UserDevice> userDeviceList = this.list(new QueryWrapper<>(UserDevice.builder()
                .physicalDeviceId(userDevice.getPhysicalDeviceId())
                .build()));
        //窗帘特殊处理
        if (userDevice.getProductId().equals("10623229")) {
            List<ThingModelProperty> properties = changeThingModel.getProperties();
            for (int i = 0; i < properties.size(); i++) {
                if (properties.get(i).getIdentifier().equals("powerstate")) {
                    if (properties.get(i).getValue().equals("2")) {
                        properties.get(i).setValue("0");
                    }
                }
            }
        }
        //实设备和虚设备都修改
        for (UserDevice device : userDeviceList) {
            ThingModel thingModel = device.getThingModel();

            if (ThingModel.thingModelPropertyCopy(changeThingModel, thingModel)) {
                try {
                    this.updateById(UserDevice.builder()
                            .deviceId(device.getDeviceId())
                            .thingModel(thingModel)
                            .build());
                    deviceApiFeignClient.editPlatDevice(AppPlatEnum.ENTERTAINMENT_APP_ID.getCode(), PlatDeviceDto.builder()
                            .deviceId(device.getDeviceId()).thingModel(thingModel).build());
                } catch (Exception e) {
                    e.printStackTrace();
                    log.error("UserDeviceServiceImpl.saveChangeThingModel error ", e);
                }
            }
        }
    }

    //@Cacheable(value = "common-cache", key = "'Userdevice:'+#deviceId", unless = "#result == null")
    @Override
    public UserDevice getOneByIdCache(String deviceId) {
        return this.getById(deviceId);
    }

    @CacheEvict(value = "common-cache", key = "'Userdevice:'+#deviceId")
    @Override
    public void deleteCacheById(String deviceId) {
    }

    @Override
    public Map<String, String> getGroupMapData(Long homeId, String userId) {
        return this.list(new QueryWrapper<>(UserDevice.builder().homeId(homeId).userId(userId).build())).stream()
                .collect(Collectors.toMap(UserDevice::getDeviceId, UserDevice::getGroupId));
    }

    @Override
    public void controlDeviceStatus(String controlDeviceId, String userId) {
        if (StringUtils.isNotEmpty(controlDeviceId)) {
            UserDevice userDevice = getById(controlDeviceId);
            ValidUtils.isEqualsThrow(userId, userDevice.getUserId(), "控制器权限不足");
            ValidUtils.isFalseThrow(userDevice.getStatus(), "控制器设备离线");
        }
    }

    @Override
    public List<UserDevice> listControlDevice(ControlDeviceto controlDeviceto) {
        return this.list(new QueryWrapper<>(UserDevice.builder()
                .homeId(controlDeviceto.getHomeId())
                .userId(LoginUtils.getUser().getUId())
                .productId(controlDeviceto.getControlProductId()).build()));
    }

    @Override
    public UserDevice queryInfo(DeviceIdDto dto) {
        UserDevice userDevice = getById(dto.getDeviceId());
        ValidUtils.isNullThrow(userDevice, "设备数据不存在");
        HomeRoom homeRoom = homeRoomService.getById(userDevice.getRoomId());
        userDevice.setRoomName(homeRoom == null ? "" : homeRoom.getRoomName());
        ProductDto product = iotplatManager.productInfo(userDevice.getProductId());
        userDevice.setRelationDeviceTypeId(product.getRelationDeviceTypeId());

        //查看是否有虚设备
        List<UserDevice> subUserDeviceList = this.list(new QueryWrapper<>(UserDevice.builder()
                .physicalDeviceId(userDevice.getDeviceId())
                .signalType(SignalEnum.INVENTED.getCode())
                .build()));
//        for (UserDevice device : subUserDeviceList) {
//            homeRoom = homeRoomService.getById(device.getRoomId());
//            userDevice.setRoomName(homeRoom == null ? "" : homeRoom.getRoomName());
//        }
        userDevice.setSubUserDeviceList(subUserDeviceList);

        //查看是否有模式
        List<UserDeviceMode> userDeviceModeList = userDeviceModeService.list(new QueryWrapper<>(UserDeviceMode.builder()
                .deviceId(userDevice.getDeviceId())
                .build()));
        userDevice.setUserDeviceModeList(userDeviceModeList);
        return userDevice;
    }

    @Override
    public UserDevice matchUserDevice(String physicalDeviceId, String identifier) {
        List<UserDevice> list = this.list(new QueryWrapper<>(UserDevice.builder()
                .physicalDeviceId(physicalDeviceId).build()));
        int size = list.size();
        if (list.size() == 1) {
            return list.get(0);
        }

        for (UserDevice us : list) {
            if (!SignalEnum.INVENTED.getCode().equals(us.getSignalType())) {
                continue;
            }
            Set<String> set = us.getThingModel().identifierSet();
            if (set.contains(identifier)) {
                return us;
            }
            if ((list.indexOf(us) + 1) == size) {
                return list.get(1);
            }
        }
        return null;
    }

    @Override
    public UserDevice findDeviceByDeviceIdAndRoomId(String deviceId) {
        return this.getOne(new QueryWrapper<>(UserDevice.builder()
                .deviceId(deviceId)
                .build()));
    }

    @Override
    public List<UserDevice> listByCondition(Long homeId, String deviceId) {
        //拼接查询条件
        QueryWrapper<UserDevice> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("home_id", homeId);
        if (null != deviceId && !deviceId.isEmpty()) {
            queryWrapper.eq("device_id", deviceId);
        }
        return this.baseMapper.selectList(queryWrapper);
    }

    @Override
    public DeviceWsVo getDeviceWsData(String deviceId) {
        return this.baseMapper.getDeviceWsData(deviceId);
    }

    @Override
    public long findBySumStatus(Long homeId) {
        return baseMapper.findBySumStatus(homeId);
    }

    @Override
    public List<UserDevice> findGroupId(String gatway) {
        return baseMapper.findGroupId(gatway);
    }
}