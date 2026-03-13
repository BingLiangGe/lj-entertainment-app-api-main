package com.lj.iot.api.hotel.web.open;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.lj.iot.biz.db.smart.entity.UserDevice;
import com.lj.iot.biz.db.smart.service.IUserDeviceService;
import com.lj.iot.biz.hotel.dto.DeviceIdDto;
import com.lj.iot.biz.service.BizUserDeviceService;
import com.lj.iot.common.base.dto.SendDataDto;
import com.lj.iot.common.base.enums.OperationEnum;
import com.lj.iot.common.base.vo.CommonResultVo;
import com.lj.iot.common.util.ValidUtils;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import javax.validation.Valid;

/**
 * 用户设备相关接口
 */
@Slf4j
@RestController
@RequestMapping("/api/open/user_device")
@Api(tags = "用户设备相关开放接口")
public class OpenUserDeviceController {

    @Resource
    BizUserDeviceService bizUserDeviceService;

    @Resource
    IUserDeviceService userDeviceService;

    /**
     * @param deviceId
     * @return
     */
    @ResponseBody
    @RequestMapping("/unBindDevice")
    public CommonResultVo<String> unBindDevice(String deviceId) {
        UserDevice selectUserDevice = userDeviceService.getOne(new QueryWrapper<>(UserDevice.builder().deviceId(deviceId).build()));

        ValidUtils.isNullThrow(selectUserDevice, "设备数据不存在");

        // 主控
        UserDevice masterDevice = userDeviceService.getOne(new QueryWrapper<>(UserDevice.builder().deviceId(selectUserDevice.getMasterDeviceId()).build()));

        ValidUtils.isNullThrow(masterDevice, "主控不存在操作!");

        if (selectUserDevice.getDeviceId().equals(masterDevice.getDeviceId())) {
            ValidUtils.isFalseThrow(false, "主控设备不允许删除!");
        }

        // 无权操作其他酒店设备
        if (!"1.3".equals(masterDevice.getHardWareVersion()) || masterDevice.getHardWareVersion() == null) {
            ValidUtils.isFalseThrow(false, "越权操作!");
        }

        DeviceIdDto dto = DeviceIdDto.builder().deviceId(deviceId).build();

        UserDevice userDevice = bizUserDeviceService.delete(dto, selectUserDevice.getUserId());

        ValidUtils.isNullThrow(userDevice, "设备不存在");

        // 主控删除升级队列
//        if ("MASTER".equals(userDevice.getSignalType())) {
//            upgradeRecordService.remove(new QueryWrapper<>(UpgradeRecord.builder().deviceId(userDevice.getDeviceId()).build()));
//        }
        return CommonResultVo.SUCCESS();
    }

    /**
     * 发送数据
     *
     * @param dto
     * @return
     */
    @PostMapping("send_data")
    public CommonResultVo<String> sendData(@RequestBody @Valid SendDataDto dto) {
        bizUserDeviceService.sendData(dto, OperationEnum.APP_C);
        return CommonResultVo.SUCCESS();
    }

    @ApiOperation("同步用户设备表数据")
    @PostMapping("synch-user-device")
    public CommonResultVo<String> synchUserDevice(@RequestBody String body) {
        String message = bizUserDeviceService.synchUserDevice(body);
        if (StringUtils.isBlank(message)) {
            return CommonResultVo.SUCCESS();
        } else {
            return CommonResultVo.FAILURE_MSG(message);
        }
    }
}