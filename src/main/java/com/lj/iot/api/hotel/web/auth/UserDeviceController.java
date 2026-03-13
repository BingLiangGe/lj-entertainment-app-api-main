package com.lj.iot.api.hotel.web.auth;

import cn.hutool.core.date.DateUtil;
import cn.hutool.core.util.IdUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.lj.iot.api.hotel.aop.CustomPermissions;
import com.lj.iot.biz.db.smart.entity.*;
import com.lj.iot.biz.db.smart.service.*;
import com.lj.iot.biz.hotel.dto.*;
import com.lj.iot.biz.hotel.vo.MasterDeviceDto;
import com.lj.iot.biz.hotel.vo.SceneAddDeviceListVo;
import com.lj.iot.biz.hotel.vo.UserDeviceBindVo;
import com.lj.iot.biz.hotel.vo.UserDeviceVo;
import com.lj.iot.biz.service.BizIrDeviceService;
import com.lj.iot.biz.service.BizRfDeviceService;
import com.lj.iot.biz.service.BizUserAccountService;
import com.lj.iot.biz.service.BizUserDeviceService;
import com.lj.iot.biz.service.mqtt.push.service.IMqttPushService;
import com.lj.iot.common.base.dto.SendDataDto;
import com.lj.iot.common.base.dto.UserDto;
import com.lj.iot.common.base.dto.mqtt.MqttMessageDto;
import com.lj.iot.common.base.enums.AppPlatEnum;
import com.lj.iot.common.base.enums.CommonCodeEnum;
import com.lj.iot.common.base.enums.OperationEnum;
import com.lj.iot.common.base.exception.CommonException;
import com.lj.iot.common.base.vo.CommonResultVo;
import com.lj.iot.common.base.vo.LoginVo;
import com.lj.iot.common.base.vo.PlatDeviceVo;
import com.lj.iot.common.sso.util.LoginUtils;
import com.lj.iot.common.util.ValidUtils;
import com.lj.iot.feign.device.DeviceApiFeignClient;
import com.lj.iot.feign.device.UpgradeRecordApiFeignClient;
import com.lj.iot.feign.device.dto.DeviceDto;
import com.lj.iot.feign.device.dto.PlatDeviceDto;
import com.lj.iot.feign.device.dto.UpgradeRecordDto;
import com.lj.iot.feign.device.enums.ServiceMethodEnum;
import com.lj.iot.feign.device.form.CallServiceRequest;
import io.swagger.annotations.Api;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import javax.annotation.Resource;
import javax.validation.Valid;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;

/**
 * 用户设备相关接口
 */
@Slf4j
@RestController
@RequestMapping("/api/auth/user_device")
@Api(tags = "用户设备相关接口")
public class UserDeviceController {

    @Resource
    private IUserDeviceService userDeviceService;

    @Resource
    private BizUserDeviceService bizUserDeviceService;

    @Resource
    private BizIrDeviceService bizIrDeviceService;

    @Resource
    private BizRfDeviceService bizRfDeviceService;

    @Resource
    private BizUserAccountService bizUserAccountService;

    @Resource
    private IMqttPushService mqttPushService;

    @Resource
    private IDeviceGroupService groupService;

    @Resource
    private IUserDeviceRfKeyService userDeviceRfKeyService;

    @Resource
    private IHotelUserAccountService hotelUserAccountService;

    @Resource
    private IUpgradeRecordService upgradeRecordService;

    @Resource
    private IProductUpgradeService productUpgradeService;

    @Resource
    private DeviceApiFeignClient deviceApiFeignClient;

    /**
     * 检查主控版本
     *
     * @param masterDeviceId
     * @return
     */
    @GetMapping("/checkMasterDeviceVersion")
    public CommonResultVo<String> checkMasterDeviceVersion(String masterDeviceId) {
        log.info("checkMasterDeviceVersion======deviceId={}", masterDeviceId);
        ValidUtils.isNullThrow(masterDeviceId, "masterDeviceId必传");

        UserDevice userDevice = userDeviceService.getById(masterDeviceId);

        ValidUtils.isNullThrow(userDevice, "主控不存在,或未绑定");

        String softWareVersion = userDevice.getSoftWareVersion();
        String headWareVersion = userDevice.getHardWareVersion();

        log.info("softWareVersion={},headWareVersion={},productId={}", softWareVersion, headWareVersion, userDevice.getProductId());

        // 存在软件版本号+ 硬件版本号
        if (softWareVersion != null && headWareVersion != null) {
//            ProductUpgrade productUpgrade = productUpgradeService.findNewUpgradeByProduct(userDevice.getProductId(), headWareVersion, softWareVersion);
//            if (productUpgrade != null) {
//                return CommonResultVo.SUCCESS();
//            }
        }
        return CommonResultVo.FAILURE_MSG("已是最新版本");
    }

    /**
     * 主控重启
     *
     * @param masterDeviceId
     * @return
     */
    @RequestMapping("/masterDeviceReset")
    public CommonResultVo<String> masterDeviceReset(String masterDeviceId) {
        ValidUtils.isNullThrow(masterDeviceId, "masterDeviceId必传");
        UserDevice userDevice = userDeviceService.getById(masterDeviceId);
        ValidUtils.isNullThrow(userDevice, "主控不存在,或未绑定");
        deviceApiFeignClient.callService(CallServiceRequest.builder().method(ServiceMethodEnum.RESTART).appId(AppPlatEnum.ENTERTAINMENT_APP_ID.getCode()).deviceId(userDevice.getDeviceId()).params(MqttParamDto.builder().id(IdUtil.simpleUUID()).time(DateUtil.current()).data(new HashMap<String, Object>() {{
            put("productId", userDevice.getProductId());
            put("deviceId", userDevice.getDeviceId());
        }}).build()).productId(userDevice.getProductId()).build());
        return CommonResultVo.SUCCESS();
    }

    /**
     * 主控升级
     *
     * @param masterDeviceId
     * @return
     */
    @RequestMapping("/masterDeviceUpgradation")
    public CommonResultVo<String> masterDeviceUpgradation(String masterDeviceId) {
        ValidUtils.isNullThrow(masterDeviceId, "masterDeviceId必传");

        UserDevice userDevice = userDeviceService.getById(masterDeviceId);

        ValidUtils.isNullThrow(userDevice, "主控不存在,或未绑定");

        String softWareVersion = userDevice.getSoftWareVersion();
        String headWareVersion = userDevice.getHardWareVersion();

        // 存在软件版本号+ 硬件版本号
        if (softWareVersion != null && headWareVersion != null) {
            ProductUpgrade productUpgrade = productUpgradeService.findNewUpgradeByProduct(userDevice.getProductId(), headWareVersion, softWareVersion);
            log.info("进入升级前校验deviceId={},sof={},hard={},升级={}", masterDeviceId, softWareVersion, headWareVersion, productUpgrade);
            if (productUpgrade != null) {
                deviceApiFeignClient.callService(CallServiceRequest.builder().method(ServiceMethodEnum.RESTART).appId(AppPlatEnum.ENTERTAINMENT_APP_ID.getCode()).deviceId(userDevice.getDeviceId()).params(MqttParamDto.builder().id(IdUtil.simpleUUID()).time(DateUtil.current()).data(new HashMap<String, Object>() {{
                    put("productId", userDevice.getProductId());
                    put("deviceId", userDevice.getDeviceId());
                }}).build()).productId(userDevice.getProductId()).build());

                upgradeRecordService.save(UpgradeRecord.builder().deviceId(masterDeviceId).createTime(LocalDateTime.now()).filePath(productUpgrade.getVersionUrl()).softWareVersion(productUpgrade.getNewVersion()).hardWareVersion(productUpgrade.getHardWareVersion()).isSuccess(0).build());

                return CommonResultVo.SUCCESS();
            }
        }
        return CommonResultVo.FAILURE_MSG("无可升级的固件包");
    }

    /**
     * 射频窗帘调转
     *
     * @return
     */
    @RequestMapping("/curtainRfCodeReset")
    public CommonResultVo<String> curtainRfCodeReset(String deviceId) {
        //查询主控是否存在，不存在则绑定，同时发送token给主控
        UserDevice userDevice = userDeviceService.getOne(new QueryWrapper<>(UserDevice.builder().deviceId(deviceId).build()));

        ValidUtils.isNullThrow(userDevice, "设备数据不存在");

        UserDeviceRfKey openRf = userDeviceRfKeyService.findByDeviceIdAndCode(deviceId, "open");
        UserDeviceRfKey closeRf = userDeviceRfKeyService.findByDeviceIdAndCode(deviceId, "close");

        ValidUtils.isNullThrow(openRf, "'打开'射频码不存在");
        ValidUtils.isNullThrow(closeRf, "'关闭'射频码不存在");

        String openCode = openRf.getCodeData();
        String closeCode = closeRf.getCodeData();

        openRf.setCodeData(closeCode);
        closeRf.setCodeData(openCode);

        userDeviceRfKeyService.updateById(openRf);
        userDeviceRfKeyService.updateById(closeRf);

        return CommonResultVo.SUCCESS();
    }

    /**
     * 查询家下面的主控设备列表
     *
     * @param dto
     * @return
     */
    @GetMapping("master_list")
    @CustomPermissions("user_device:master_list")
    public CommonResultVo<List<UserDevice>> masterList(@Valid HomeIdDto dto) {
        return CommonResultVo.SUCCESS(userDeviceService.masterHotelList(dto));
    }

    /**
     * 查询家下首页显示设备列表
     *
     * @param dto
     * @return
     */
    @GetMapping("page")
    @CustomPermissions("user_device:page")
    public CommonResultVo<IPage<UserDeviceVo>> page(@Valid HomeIdRoomIdPageDto dto) {
        IPage<UserDeviceVo> userDeviceVoIPage = userDeviceService.customShowPage(dto);
        HomeStatus homeStatus = new HomeStatus();
        if (userDeviceVoIPage.getSize() > 0) {
            long onLine = userDeviceService.findBySumStatus(dto.getHomeId());
            long total = userDeviceVoIPage.getTotal();
            long offLine = total - onLine;
            homeStatus = HomeStatus.builder().offLine(offLine).onLine(onLine).temperature("22").build();
        }
        return CommonResultVo.HOTELSTATUSSUCCESS(userDeviceVoIPage, homeStatus);
    }

    /**
     * 查询多联多控可绑定的设备列表
     *
     * @param dto
     * @return
     */
    @RequestMapping("show_bind_list")
    @CustomPermissions("user_device:show_bind_list")
    public CommonResultVo<List<UserDeviceBindVo>> showBindList(@Valid UserDeviceBindDto dto) {
        return CommonResultVo.SUCCESS(bizUserDeviceService.showBindList(dto, LoginUtils.getUser().getActualUserId()));
    }

    @GetMapping("showBindGroupList")
    public CommonResultVo<List<DeviceGroup>> showBindGroupList(String groupId) {
        List<DeviceGroup> list = groupService.list(new QueryWrapper<>(DeviceGroup.builder().groupId(groupId).build()));

        list.forEach(group -> {
            UserDevice userDevice = userDeviceService.getById(group.getDeviceId());
            if (userDevice != null) {
                group.setCustomName(userDevice.getCustomName());
            }
        });

        return CommonResultVo.SUCCESS(list);
    }

    /**
     * 多联多控设备绑定
     *
     * @param dto
     * @return
     */
    @PostMapping("bind_device")
    @CustomPermissions("user_device:bind_device")
    public CommonResultVo<List<UserDeviceBindVo>> delBindDevice(@RequestBody @Valid DeviceBindDto dto) {
        bizUserDeviceService.bindDevice(dto, LoginUtils.getUser().getActualUserId());
        return CommonResultVo.SUCCESS();
    }

    /**
     * 一键解除多联多控设备绑定
     *
     * @param dto
     * @return
     */
    @PostMapping("del_bind_device")
    @CustomPermissions("user_device:del_bind_device")
    public CommonResultVo<List<UserDeviceBindVo>> delBindDevice(@RequestBody @Valid DelDeviceBindDto dto) {
        bizUserDeviceService.delBindDevice(dto, LoginUtils.getUser().getActualUserId());
        return CommonResultVo.SUCCESS();
    }

    /**
     * 主控设备添加
     *
     * @param dto
     * @return
     */
    @PostMapping("add_master")
    @CustomPermissions("user_device:add_master")
    public CommonResultVo<String> addMaster(@RequestBody @Valid MasterDeviceDto dto) {

        //查询主控是否存在，不存在则绑定，同时发送token给主控
        UserDevice userDevice = userDeviceService.getById(dto.getDeviceId());

        if (userDevice != null) {
            HotelUserAccount beforUser = hotelUserAccountService.getById(userDevice.getUserId());
            if (beforUser != null) {
                throw CommonException.INSTANCE(CommonCodeEnum.FAILURE.getCode(), "设备已被绑定,account:" + beforUser.getMobile() + ",deviceId:" + userDevice.getDeviceId());
            }
            //如果这个设备之前绑定的用户没找到，说明是无效数据，用户已经不存在了，用户-设备绑定存在的意义不在了，直接清除
            userDeviceService.removeById(dto.getDeviceId());
            deviceApiFeignClient.removeDevice(AppPlatEnum.ENTERTAINMENT_APP_ID.getCode(), dto.getDeviceId());
        }

        HotelUserAccount user = bizUserAccountService.addDeviceUserAccount(userDevice);
        //登录token 缓存token
        String token = LoginUtils.login(UserDto.builder().platform(AppPlatEnum.ENTERTAINMENT_APP_ID.getCode()).uId(user.getId()).account(user.getMobile()).actualUserId(user.getActualUserId()).build());
        CommonResultVo<PlatDeviceVo> resultVo = deviceApiFeignClient.platDeviceInfo(DeviceDto.builder().appId(AppPlatEnum.ENTERTAINMENT_APP_ID.getCode()).deviceId(userDevice.getDeviceId()).build());
        PlatDeviceVo platDeviceVo = resultVo.getData();
        //把token mqtt推送到硬件设备
        mqttPushService.pushLoginToken(MqttMessageDto.builder().hardWareVersion(platDeviceVo.getHardWareVersion()).deviceId(platDeviceVo.getDeviceId()).productId(platDeviceVo.getProductId()).build(), LoginVo.<HotelUserAccount>builder().account(user.getMobile()).userInfo(user).token(token).params(userDevice.getHomeId()).build());
        return CommonResultVo.SUCCESS(token);
    }

    /**
     * 新增设备
     *
     * @param dto
     * @return
     */
    @PostMapping("add")
    //@CustomPermissions("user_device:add")
    public CommonResultVo<UserDevice> add(@RequestBody @Valid UserDeviceAddDto dto) {
        return CommonResultVo.SUCCESS(bizUserDeviceService.hoteladd(dto, LoginUtils.getUser().getActualUserId()));
    }

    /**
     * 主控设备重启
     *
     * @param deviceIdDto
     * @return
     */
    @PostMapping("restart_master")
    @CustomPermissions("user_device:restart_master")
    public CommonResultVo restartMaster(@RequestBody @Valid DeviceIdDto deviceIdDto) {
        bizUserDeviceService.restartMasterDevice(deviceIdDto, LoginUtils.getUser().getActualUserId());
        return CommonResultVo.SUCCESS();
    }

    /**
     * 重置mesh
     *
     * @param deviceIdDto
     * @return
     */
    @PostMapping("reset_mesh")
    @CustomPermissions("user_device:reset_mesh")
    public CommonResultVo resetMesh(@RequestBody @Valid DeviceIdDto deviceIdDto) {
        bizUserDeviceService.resetMesh(deviceIdDto, LoginUtils.getUser().getActualUserId());
        return CommonResultVo.SUCCESS();
    }

    /**
     * 查询可绑定蓝牙设备列表
     *
     * @param dto
     * @return
     */
    @PostMapping("search_new_mesh")
    @CustomPermissions("user_device:search_new_mesh")
    public CommonResultVo<String> searchNewMesh(SearchMeshDeviceDto dto) {
        bizUserDeviceService.searchNewMesh(dto, LoginUtils.getUser().getActualUserId());
        return CommonResultVo.SUCCESS();
    }


    /**
     * 删除设备
     *
     * @param dto
     * @return
     */
    @PostMapping("delete")
    @CustomPermissions("user_device:delete")
    public CommonResultVo<String> delete(@RequestBody @Valid DeviceIdDto dto) {
        bizUserDeviceService.delete(dto, LoginUtils.getUser().getActualUserId());
        return CommonResultVo.SUCCESS();
    }

    /**
     * 编辑设备
     *
     * @param dto
     * @return
     */
    @PostMapping("edit")
    @CustomPermissions("user_device:edit")
    public CommonResultVo<String> edit(@RequestBody @Valid UserDeviceEditDto dto) {
        bizUserDeviceService.hotelEdit(Collections.singletonList(dto), LoginUtils.getUser().getActualUserId());
        return CommonResultVo.SUCCESS();
    }

    /**
     * 编辑设备
     *
     * @param dto
     * @return
     */
    @PostMapping("edit_batch")
    public CommonResultVo<String> editBatch(@RequestBody @Valid UserDeviceEditBatchDto dto) {
        bizUserDeviceService.edit(dto.getList(), LoginUtils.getUser().getActualUserId());
        return CommonResultVo.SUCCESS();
    }

    /**
     * 查询设备详情数据
     *
     * @param dto
     * @return
     */
    @GetMapping("info")
    @CustomPermissions("user_device:info")
    public CommonResultVo<UserDevice> info(@Valid DeviceIdDto dto) {
        return CommonResultVo.SUCCESS(userDeviceService.queryInfo(dto));
    }

    /**
     * 测试发送红外码
     *
     * @param dto
     * @return
     */
    @PostMapping("test_ir_data")
    @CustomPermissions("user_device:test_ir_data")
    public CommonResultVo<String> testIrData(@RequestBody TestIrDataDto dto) {
        bizIrDeviceService.testIrData(dto, LoginUtils.getUser().getActualUserId());
        return CommonResultVo.SUCCESS();
    }

    /**
     * 发送数据
     *
     * @param dto
     * @return
     */
    @PostMapping("send_data")
    @CustomPermissions("user_device:send_data")
    public CommonResultVo<String> sendData(@RequestBody @Valid SendDataDto dto) {
        bizUserDeviceService.sendData(dto, OperationEnum.APP_C);
        return CommonResultVo.SUCCESS();
    }

    /**
     * 学习射频码
     *
     * @param studyRfDataDto
     * @return
     */
    @PostMapping("study_rf_data")
    @CustomPermissions("user_device:study_rf_data")
    public CommonResultVo<String> studyRfData(@RequestBody StudyRfDataDto studyRfDataDto) {
        bizRfDeviceService.learnRfData(studyRfDataDto, LoginUtils.getUser().getActualUserId());
        return CommonResultVo.SUCCESS();
    }

    /**
     * 学习射频码2
     *
     * @param dto
     * @return
     */
    @PostMapping("study_rf_data2")
    @CustomPermissions("user_device:study_rf_data2")
    public CommonResultVo<String> studyRfData2(@RequestBody StudyRfData2Dto dto) {
        bizRfDeviceService.learnRfData(dto, LoginUtils.getUser().getActualUserId());
        return CommonResultVo.SUCCESS();
    }

    /**
     * 场景添加列表
     *
     * @param dto
     * @return
     */
    @RequestMapping("scene_add_device_list")
    @CustomPermissions("user_device:scene_add_device_list")
    public CommonResultVo<List<SceneAddDeviceListVo>> sceneAddDeviceList(SceneAddDeviceDto dto) {
        // authIsAdminUtil.checkHomeId(dto.getHomeId());
        return CommonResultVo.SUCCESS(bizUserDeviceService.sceneAddDeviceList(dto, LoginUtils.getUser().getActualUserId()));
    }

    /**
     * 获取控制器设备
     *
     * @param controlDeviceto
     * @return
     */
    @GetMapping("list_control_device")
    @CustomPermissions("user_device:list_control_device")
    public CommonResultVo<List<UserDevice>> listControlDevice(@RequestBody @Valid ControlDeviceto controlDeviceto) {
        return CommonResultVo.SUCCESS(userDeviceService.listControlDevice(controlDeviceto));
    }

    /**
     * 请求扫描
     *
     * @return
     */
    @PostMapping("scan_device")
    public CommonResultVo<String> scanDevice(@RequestBody UserDeviceAddDto userDeviceAddDto) {
        List<UserDevice> list = userDeviceService.list(new QueryWrapper<>(UserDevice.builder().masterDeviceId(userDeviceAddDto.getMasterDeviceId()).build()));
        mqttPushService.scanDevice(list.get(0).getMasterProductId(), userDeviceAddDto.getProductId(), userDeviceAddDto.getMasterDeviceId());
        return CommonResultVo.SUCCESS();
    }
}