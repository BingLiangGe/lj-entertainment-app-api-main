package com.lj.iot.api.hotel.web.open;


import com.alibaba.fastjson2.JSON;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.lj.iot.biz.db.smart.entity.AppUpgrade;
import com.lj.iot.biz.db.smart.entity.ProductUpgrade;
import com.lj.iot.biz.db.smart.entity.UpgradeRecord;
import com.lj.iot.biz.db.smart.entity.UserDevice;
import com.lj.iot.biz.db.smart.service.IProductUpgradeService;
import com.lj.iot.biz.db.smart.service.IUpgradeRecordService;
import com.lj.iot.biz.db.smart.service.IUserDeviceService;
import com.lj.iot.biz.hotel.dto.MqttOtaDto;
import com.lj.iot.biz.hotel.dto.UserDeviceAddDto;
import com.lj.iot.biz.service.BizAppUpgradeService;
import com.lj.iot.common.base.enums.AppPlatEnum;
import com.lj.iot.common.base.vo.CommonResultVo;
import com.lj.iot.common.util.ValidUtils;
import com.lj.iot.feign.device.DeviceApiFeignClient;
import com.lj.iot.feign.device.enums.ServiceMethodEnum;
import com.lj.iot.feign.device.form.CallServiceRequest;
import io.swagger.annotations.Api;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.validation.Valid;

/**
 * OTA
 *
 * @author hao
 * @Date 2023/2/17
 * @since 1.0.0
 */
@Slf4j
@RestController
@RequestMapping("/api/open/ota")
@Api(tags = "OTA升级相关开放接口")
public class OtaController {
    @Resource
    private BizAppUpgradeService bizAppUpgradeService;

    @Resource
    private IUserDeviceService userDeviceService;

    @Resource
    private IProductUpgradeService productUpgradeService;

    @Resource
    private IUpgradeRecordService upgradeRecordService;
    @Resource
    private DeviceApiFeignClient deviceApiFeignClient;

    /**
     * APP软件升级
     *
     * @param versionCode
     * @return
     */
    @GetMapping("/findUrl")
    public CommonResultVo<AppUpgrade> findUrl(long versionCode) {
        AppUpgrade appUpgrade = bizAppUpgradeService.findByVersionCode(versionCode, 1);

        if (appUpgrade == null) {
            return CommonResultVo.SUCCESS();
        }

        //目前版本最新
        if (versionCode == appUpgrade.getVersionCode()) {
            return CommonResultVo.SUCCESS();
        } else {
            return CommonResultVo.SUCCESS(appUpgrade);
        }
    }

    /**
     * 3326
     *
     * @param versionCode
     * @return
     */
    @GetMapping("/findMasterControlUrl")
    public CommonResultVo<AppUpgrade> findMasterControlUrl(long versionCode) {
        AppUpgrade appUpgrade = bizAppUpgradeService.findMasterControlUrl(versionCode);
        //目前版本最新
        if (versionCode == appUpgrade.getVersionCode()) {
            return CommonResultVo.SUCCESS();
        } else {
            return CommonResultVo.SUCCESS(appUpgrade);
        }
    }

    @GetMapping("/update_version")
    public CommonResultVo<String> updateVersion(@Valid UserDeviceAddDto dto) {
        //查询用户下的所有UserDevice
        log.info("update_version->userDeviceId={}", dto.getMasterDeviceId());
        UserDevice userDevice = userDeviceService.getById(dto.getMasterDeviceId());
        ValidUtils.isNullThrow(userDevice, "设备不存在");

        UpdateWrapper<UpgradeRecord> updateWrapper = new UpdateWrapper<>();

        updateWrapper.eq("hard_ware_version", userDevice.getHardWareVersion());
        updateWrapper.set("success_count", 1);

        upgradeRecordService.update(updateWrapper);

        ProductUpgrade byMaxId = productUpgradeService.findNewUpgradeByProduct(dto.getProductId(), userDevice.getHardWareVersion(), userDevice.getSoftWareVersion());


        ValidUtils.isNullThrow(byMaxId, "当前产品没有升级包");
        //数据库找最新版本
        MqttOtaDto mqttOtaDto = MqttOtaDto.builder().filepath(byMaxId.getVersionUrl()).hardwareversion(byMaxId.getHardWareVersion()).productId(byMaxId.getProductId()).softwareversion(byMaxId.getNewVersion()).deviceId(dto.getDeviceId()).build();

        deviceApiFeignClient.callService(CallServiceRequest.builder().method(ServiceMethodEnum.OTA_UPGRADE).appId(AppPlatEnum.ENTERTAINMENT_APP_ID.getCode()).deviceId(userDevice.getDeviceId()).params(JSON.toJSON(mqttOtaDto)).productId(userDevice.getProductId()).build());
        return CommonResultVo.SUCCESS();
    }

    /**
     * 查询OTA升级
     *
     * @param dto
     * @return
     */
    @GetMapping("/check_version")
    public CommonResultVo<String> checkVersion(@Valid UserDeviceAddDto dto) {
        String masterDeviceId = dto.getMasterDeviceId();
        UserDevice byId = userDeviceService.getById(masterDeviceId);
        ValidUtils.isNullThrow(byId, "主控不存在!");
        //当前设备版本
        String hardWareVersion = byId.getHardWareVersion();
        //查询数据库最新的版本
        ProductUpgrade byMaxId = productUpgradeService.findByMaxId(dto.getProductId());
        ValidUtils.isNullThrow(byMaxId, "当前产品没有升级包!");
        if (byMaxId.getHardWareVersion().equals(hardWareVersion)) {
            //有最新版本
            return CommonResultVo.SUCCESS("yes");
        } else {
            //
            return CommonResultVo.SUCCESS("no");
        }
    }
}