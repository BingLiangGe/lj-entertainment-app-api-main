package com.lj.iot.api.hotel.web.open;

import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.IdUtil;
import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.lj.iot.biz.db.smart.entity.HotelDeviceTime;
import com.lj.iot.biz.db.smart.entity.HotelFloor;
import com.lj.iot.biz.db.smart.entity.UserDevice;
import com.lj.iot.biz.db.smart.service.IHotelDeviceTimeService;
import com.lj.iot.biz.db.smart.service.IHotelFloorHomeService;
import com.lj.iot.biz.db.smart.service.IHotelFloorService;
import com.lj.iot.biz.db.smart.service.IUserDeviceService;
import com.lj.iot.biz.hotel.dto.DeviceIdDto;
import com.lj.iot.biz.hotel.dto.DeviceVolumeVo;
import com.lj.iot.biz.hotel.dto.MqttParamDto;
import com.lj.iot.biz.hotel.vo.FloorHomeVo;
import com.lj.iot.biz.service.BizUserDeviceService;
import com.lj.iot.common.base.dto.SendDataDto;
import com.lj.iot.common.base.dto.ThingModel;
import com.lj.iot.common.base.dto.ThingModelProperty;
import com.lj.iot.common.base.enums.AppPlatEnum;
import com.lj.iot.common.base.enums.OperationEnum;
import com.lj.iot.common.base.vo.CommonResultVo;
import com.lj.iot.common.util.ValidUtils;
import com.lj.iot.feign.device.DeviceApiFeignClient;
import com.lj.iot.feign.device.dto.IrDataDto;
import com.lj.iot.feign.device.dto.PlatDeviceDto;
import com.lj.iot.feign.device.enums.ServiceMethodEnum;
import com.lj.iot.feign.device.form.CallServiceRequest;
import com.lj.iot.iotplat.IotplatManager;
import io.swagger.annotations.Api;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Slf4j
@RestController
@RequestMapping("api/open/lingJie")
@Api(tags = "岭捷设备控制相关接口")
public class lingJieController {
    @Resource
    IUserDeviceService userDeviceService;
    @Resource
    BizUserDeviceService bizUserDeviceService;
    @Resource
    IHotelFloorService hotelFloorService;
    @Resource
    IHotelFloorHomeService hotelFloorHomeService;
    @Resource
    IHotelDeviceTimeService hotelDeviceTimeService;
    @Resource
    private IotplatManager iotplatManager;

    @Resource
    private DeviceApiFeignClient deviceApiFeignClient;


    /**
     * 发送音频文件
     * <p>
     * 45: 四个朋友 - 欢迎光临
     * 46:四个朋友-订单结束
     * 47:四个朋友-剩余15分钟提疆
     * 48:通用版-订单结束
     * 49:通用版-欢迎光临
     * 50:通用版-剩余15分钟提醒
     * 51:四个朋友-5分钟提醒
     * 52:通用版-5分钟提醒
     *
     * @return
     */
    @RequestMapping("/audioFrequency")
    public CommonResultVo<String> sendVolmn(String masterDeviceId, String code) {

        ValidUtils.isNullThrow(masterDeviceId, "masterDeviceId必传");
        ValidUtils.isNullThrow(code, "code必传");

        UserDevice userDevice = userDeviceService.getById(masterDeviceId);
        ValidUtils.isNullThrow(userDevice, "设备不存在");

        String url = "https://img.lj-smarthome.com/MP3/" + code + ".mp3";

        String result = "操作完成";

        deviceApiFeignClient.callService(CallServiceRequest.builder().method(ServiceMethodEnum.OTA_UPGRADE).appId(AppPlatEnum.ENTERTAINMENT_APP_ID.getCode()).deviceId(userDevice.getDeviceId()).params(new HashMap<String, Object>() {{
            put("id", masterDeviceId);
            put("url", url);
            put("code", code);
        }}).productId(userDevice.getProductId()).build());
        return CommonResultVo.SUCCESS(result);
    }

    /**
     * 重启主控
     *
     * @param deviceId
     * @return
     */
    @RequestMapping("/resetMasterDevice")
    public CommonResultVo<String> resetMasterDevice(@RequestBody DeviceIdDto deviceId) {
        UserDevice userDevice = userDeviceService.getById(deviceId.getDeviceId());

        ValidUtils.isNullThrow(userDevice, "设备不存在");
        deviceApiFeignClient.callService(CallServiceRequest.builder().method(ServiceMethodEnum.RESTART).appId(AppPlatEnum.ENTERTAINMENT_APP_ID.getCode()).deviceId(userDevice.getDeviceId()).params(MqttParamDto.builder().id(IdUtil.simpleUUID()).time(DateUtil.current()).data(new HashMap<String, Object>() {{
            put("productId", userDevice.getProductId());
            put("deviceId", userDevice.getDeviceId());
        }}).build()).productId(userDevice.getProductId()).build());
        return CommonResultVo.SUCCESS();
    }

    /**
     * 设置音量
     *
     * @return
     */
    @RequestMapping("/settingVolume")
    public CommonResultVo<String> settingVolume(@RequestBody DeviceVolumeVo vo) {
        log.info("deviceId={},value={}", vo.getDeviceId(), vo.getValue());

        UserDevice userDevice = userDeviceService.getById(vo.getDeviceId());

        ValidUtils.isNullThrow(userDevice, "设备不存在");


        if (vo.getValue() < 0 || vo.getValue() > 100) {
            ValidUtils.isNullThrow(null, "音量仅支持0-100范围调节");
        }

        if (!userDevice.getMasterDeviceId().equals(vo.getDeviceId())) {
            ValidUtils.isNullThrow(null, "非主控不可执行该操作");
        }

        deviceApiFeignClient.callService(CallServiceRequest.builder().method(ServiceMethodEnum.NETWORK_INFO).appId(AppPlatEnum.ENTERTAINMENT_APP_ID.getCode()).deviceId(userDevice.getDeviceId()).params(new HashMap<String, Object>() {{
            put("vol", vo.getValue());
        }}).productId(userDevice.getProductId()).build());

        userDeviceService.updateById(UserDevice.builder().deviceId(userDevice.getDeviceId()).volume(vo.getValue()).build());
        PlatDeviceDto platDeviceDto = new PlatDeviceDto();
        BeanUtils.copyProperties(userDevice,platDeviceDto);
        platDeviceDto.setVolume(vo.getValue());
        deviceApiFeignClient.editPlatDevice(AppPlatEnum.ENTERTAINMENT_APP_ID.getCode(), platDeviceDto);
        return CommonResultVo.SUCCESS();
    }

    @RequestMapping("device_list")
    public CommonResultVo<List<Map>> getDeviceList(@RequestParam("userId") String userId) {
        List<Map> listResult = new ArrayList<>();
        QueryWrapper<UserDevice> objectQueryWrapper = new QueryWrapper<>(UserDevice.builder().userId(userId).build()).select("master_device_id").groupBy("master_device_id");
        List<UserDevice> userDevices = userDeviceService.list(objectQueryWrapper);
        Map masterMap = new HashMap();
        //每个主控查询下面的子设备列表
        for (UserDevice userDevice : userDevices) {
            QueryWrapper<UserDevice> wrapper = new QueryWrapper<>();
            wrapper.eq("master_device_id", userDevice.getMasterDeviceId());
            List<UserDevice> ls1 = userDeviceService.list(wrapper);
            masterMap.put(userDevice.getMasterDeviceId(), ls1);
        }
        listResult.add(masterMap);

        return CommonResultVo.SUCCESS(listResult);
    }

    @RequestMapping("floor_device_list")
    public CommonResultVo<List<Map>> getFloorDeviceList(@RequestParam("userId") String userId) {
        List<Map> listResult = new ArrayList<>();
        //先查账号下的楼层
        List<HotelFloor> floorList = hotelFloorService.list(new QueryWrapper<>(HotelFloor.builder().hotelUserId(userId).build()));
        if (floorList.size() > 0) {
            for (HotelFloor hotelFloor : floorList) {
                Map floorMap = new HashMap();
                List<FloorHomeVo> floorHomeVos = hotelFloorHomeService.listFloorHomeByFloorId(hotelFloor.getId(), hotelFloor.getHotelUserId());
                List<Map> homeList = new ArrayList<>();
                //房间下面找设备列表
                for (FloorHomeVo floorHomeVo : floorHomeVos) {
                    Map homeMap = new HashMap();
                    List<UserDevice> deviceList = userDeviceService.list(new QueryWrapper<>(UserDevice.builder().homeId(floorHomeVo.getHomeId()).build()));
                    homeMap.put("homeName", floorHomeVo.getHomeName());
                    homeMap.put("homeId", floorHomeVo.getHomeId());
                    homeMap.put("list", deviceList);
                    homeList.add(homeMap);
                }
                floorMap.put("floorName", hotelFloor.getFloorName());
                floorMap.put("floorId", hotelFloor.getId());
                floorMap.put("list", homeList);
                listResult.add(floorMap);
            }
        } else {
            ValidUtils.isFalseThrow(false, "未查到该用户下的门店信息");
        }
        return CommonResultVo.SUCCESS(listResult);
    }

    @RequestMapping("device_control")
    public CommonResultVo<String> getDeviceList(@RequestParam("userId") String userId, @RequestParam("deviceId") String deviceId, @RequestParam("code") Integer code, @RequestParam("time") String time) {
        String result = "操作完成";
        UserDevice userDevice = userDeviceService.getById(deviceId);
        ValidUtils.isNullThrow(userDevice, "未查到该设备信息");
        ThingModel thingModel = userDevice.getThingModel();
        List<ThingModelProperty> properties = thingModel.getProperties();
        List<ThingModelProperty> onOffList = properties.stream().filter(it -> it.getIdentifier().contains("powerstate")).collect(Collectors.toList());
        SendDataDto sendDataDto = new SendDataDto();
        PlatDeviceDto platDeviceDto = new PlatDeviceDto();
        BeanUtils.copyProperties(userDevice,platDeviceDto);
        switch (code) {
            case 0: //关设备
                onOffList.get(0).setValue(0);
                sendDataDto.setDeviceId(deviceId);
                sendDataDto.setKeyCode("close");
                if (userDevice.getProductId().equals("2000000100")) { //空调特殊处理
                    onOffList.addAll(properties.subList(1, properties.size()));
                }
                if (userDevice.getProductId().equals("9337719") || userDevice.getProductId().equals("9337720")) {
                    result = "门锁不支持关命令！";
                }
                thingModel.setProperties(onOffList);
                sendDataDto.setThingModel(thingModel);
                bizUserDeviceService.sendData(sendDataDto, OperationEnum.THIRD_PARTY);
                break;
            case 1: //开设备
                onOffList.get(0).setValue(1);
                sendDataDto.setDeviceId(deviceId);
                sendDataDto.setKeyCode("open");
                if (userDevice.getProductId().equals("2000000100")) { //空调特殊处理
                    onOffList.addAll(properties.subList(1, properties.size()));
                }

                thingModel.setProperties(onOffList);
                sendDataDto.setThingModel(thingModel);
                bizUserDeviceService.sendData(sendDataDto, OperationEnum.THIRD_PARTY);
                break;
            case 2: //删除设备
                DeviceIdDto deviceIdDto = new DeviceIdDto();
                deviceIdDto.setDeviceId(deviceId);
                bizUserDeviceService.delete(deviceIdDto, userId);
                break;
            case 3: //主控全禁止
                userDeviceService.saveOrUpdate(UserDevice.builder().deviceId(deviceId).isDel(true).build());
                platDeviceDto.setIsDel(true);
                deviceApiFeignClient.editPlatDevice(AppPlatEnum.ENTERTAINMENT_APP_ID.getCode(), platDeviceDto);

                deviceApiFeignClient.callService(CallServiceRequest.builder().method(ServiceMethodEnum.OTA_UPGRADE).appId(AppPlatEnum.ENTERTAINMENT_APP_ID.getCode()).deviceId(userDevice.getDeviceId()).params(new HashMap<String, Object>() {{
                    put("id", deviceId);
                    put("enable", 1);
                }}).productId(userDevice.getProductId()).build());
                break;
            case 4: //主控全开启
                userDeviceService.saveOrUpdate(UserDevice.builder().deviceId(deviceId).isDel(false).build());
                platDeviceDto.setIsDel(false);
                deviceApiFeignClient.editPlatDevice(AppPlatEnum.ENTERTAINMENT_APP_ID.getCode(), platDeviceDto);
                deviceApiFeignClient.callService(CallServiceRequest.builder().method(ServiceMethodEnum.OTA_UPGRADE).appId(AppPlatEnum.ENTERTAINMENT_APP_ID.getCode()).deviceId(userDevice.getDeviceId()).params(new HashMap<String, Object>() {{
                    put("id", deviceId);
                    put("enable", 0);
                }}).productId(userDevice.getProductId()).build());
                break;
            case 5: //到期或者续费时间设置
                HotelDeviceTime hotelDeviceTime = HotelDeviceTime.builder().id(deviceId).datetime(LocalDateTime.parse(time, DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"))).build();
                hotelDeviceTimeService.saveOrUpdate(hotelDeviceTime);
                Duration duration = Duration.between(LocalDateTime.now(), LocalDateTime.parse(time, DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
                hotelDeviceTime.setLongDatetime(duration.toMillis());
                deviceApiFeignClient.callService(CallServiceRequest.builder().method(ServiceMethodEnum.OTA_UPGRADE).appId(AppPlatEnum.ENTERTAINMENT_APP_ID.getCode()).deviceId(userDevice.getDeviceId()).params(JSON.toJSON(hotelDeviceTime)).productId(userDevice.getProductId()).build());
                break;
            default:
                log.warn("getDeviceList unknown code : {}", code);
                break;
        }
        return CommonResultVo.SUCCESS(result);
    }

    @RequestMapping("sendFileCode")
    public CommonResultVo<String> sendFileCode(@RequestParam("userId") String userId, @RequestParam("deviceId") String deviceId, @RequestParam("code") Integer code) {
        String result = "操作完成";
        UserDevice userDevice = userDeviceService.getById(deviceId);
        deviceApiFeignClient.callService(CallServiceRequest.builder().method(ServiceMethodEnum.OTA_UPGRADE).appId(AppPlatEnum.ENTERTAINMENT_APP_ID.getCode()).deviceId(userDevice.getDeviceId()).params(new HashMap<String, Object>() {{
            put("id", deviceId);
            put("code", code);
        }}).productId(userDevice.getProductId()).build());
        return CommonResultVo.SUCCESS(result);
    }

    /**
     * 给设备端提供吸烟灯的控制码
     */
    @RequestMapping("getSmokingCode")
    public CommonResultVo<List<Map>> getSmokingCode() {
        List<Map> result = new ArrayList<>();
        List<IrDataDto> list = iotplatManager.irDataList("999970");
        Map map = new HashMap<>() {{
            put(0, "open/close");
            put(1, "stop");
            put(2, "lowSpeed");
            put(3, "middleSpeed");
            put(4, "highSpeed");
            put(5, "mute");
            put(6, "light");
            put(8, "up");
            put(9, "down");
        }};
        for (IrDataDto irData : list) {
            Map mapIr = new HashMap();
            mapIr.put("keyName", map.get(Integer.parseInt(irData.getDataIndex())));
            mapIr.put("code", irData.getIrData());
            result.add(mapIr);
        }
        return CommonResultVo.SUCCESS(result);
    }
}