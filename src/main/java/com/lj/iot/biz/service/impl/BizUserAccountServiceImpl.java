package com.lj.iot.biz.service.impl;


import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.lj.iot.biz.db.smart.entity.*;
import com.lj.iot.biz.db.smart.mapper.HotelUserAccountMapper;
import com.lj.iot.biz.db.smart.service.*;
import com.lj.iot.biz.hotel.dto.SubTempAccountAddDto;
import com.lj.iot.biz.hotel.dto.SubTempAccountEditDto;
import com.lj.iot.biz.hotel.enums.AccountTypeEnum;
import com.lj.iot.biz.service.BizUserAccountService;
import com.lj.iot.biz.service.mqtt.push.service.IMqttPushService;
import com.lj.iot.common.base.dto.mqtt.MqttMessageDto;
import com.lj.iot.common.base.enums.AppPlatEnum;
import com.lj.iot.common.base.vo.CommonResultVo;
import com.lj.iot.common.base.vo.LoginVo;
import com.lj.iot.common.base.vo.PlatDeviceVo;
import com.lj.iot.common.util.IdUtils;
import com.lj.iot.common.util.RandomGeneratorUtils;
import com.lj.iot.common.util.ValidUtils;
import com.lj.iot.feign.device.DeviceApiFeignClient;
import com.lj.iot.feign.device.dto.DeviceDto;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.collections4.CollectionUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
public class BizUserAccountServiceImpl implements BizUserAccountService {

    @Resource
    private IHomeService homeService;

    @Resource
    private IHomeUserService homeUserService;

    @Resource
    private IHomeUserJoinService homeUserJoinService;

    @Resource
    private IHomeRoomService homeRoomService;

    @Resource
    private IUserDeviceService userDeviceService;

    @Resource
    private HotelUserAccountMapper hotelUserAccountMapper;

    @Resource
    private IHotelUserAccountService hotelUserAccountService;

    @Resource
    private IMqttPushService mqttPushService;

    @Resource
    private DeviceApiFeignClient deviceApiFeignClient;

    @Override
    public CommonResultVo<String> sendTokenComment() {
        List<UserDevice> list = userDeviceService.list(new QueryWrapper<>(UserDevice.builder().productType("gatway_872").productId("213350486").hardWareVersion("1.3").status(true).build()));

        list.forEach(masterDevice -> {
            CommonResultVo<PlatDeviceVo> resultVo = deviceApiFeignClient.platDeviceInfo(DeviceDto.builder().deviceId(masterDevice.getDeviceId()).appId(AppPlatEnum.ENTERTAINMENT_APP_ID.getCode()).build());
            PlatDeviceVo platDeviceVo = resultVo.getData();
            MqttMessageDto mqttMessageDto = MqttMessageDto.builder().deviceId(platDeviceVo.getDeviceId()).productId(platDeviceVo.getProductId()).hardWareVersion(platDeviceVo.getHardWareVersion()).build();

            log.info("下发send,size={}", list.size());
            HotelUserAccount user = hotelUserAccountMapper.selectById(masterDevice.getUserId());

            if (user != null) {
                //把token mqtt推送到硬件设备
                mqttPushService.pushLoginToken(mqttMessageDto, LoginVo.<HotelUserAccount>builder().account(user.getMobile()).userInfo(user).token("").params(masterDevice.getHomeId()).build());
            } else {
                HotelUserAccount hotelUserAccount = hotelUserAccountService.getById(masterDevice.getUserId());
                if (hotelUserAccount != null) {
                    //把token mqtt推送到硬件设备
                    mqttPushService.pushLoginToken(mqttMessageDto, LoginVo.<HotelUserAccount>builder().account(hotelUserAccount.getMobile()).userInfo(hotelUserAccount).token("").params(masterDevice.getHomeId()).build());
                }
            }
        });
        return CommonResultVo.SUCCESS();
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public void cancellation(String userId) {
        long count = userDeviceService.count(new QueryWrapper<>(UserDevice.builder().userId(userId).build()));
        ValidUtils.isFalseThrow(count == 0, "注销前需要删除所有设备");

        List<HotelUserAccount> relAccountList = hotelUserAccountMapper.selectList(new QueryWrapper<>(HotelUserAccount.builder().actualUserId(userId).build()));
        if (CollectionUtils.isEmpty(relAccountList)) {
            return;
        }
        //移除当前主账号下所有子账号的关联关系
        List<String> userIds = relAccountList.stream().map(HotelUserAccount::getId).collect(Collectors.toList());
        //home home_room
        homeRoomService.remove(new LambdaQueryWrapper<HomeRoom>().in(HomeRoom::getUserId, userIds));
        homeService.remove(new LambdaQueryWrapper<Home>().in(Home::getUserId, userIds));

        List<HomeUser> homeUserList = homeUserService.list(new QueryWrapper<>(HomeUser.builder().memberUserId(userId).build()));
        for (HomeUser homeUser : homeUserList) {
            homeUserService.deleteAndCache(homeUser);
        }
        homeUserJoinService.remove(new LambdaQueryWrapper<HomeUserJoin>().in(HomeUserJoin::getMemberUserId, userIds));
        homeUserJoinService.remove(new LambdaQueryWrapper<HomeUserJoin>().in(HomeUserJoin::getUserId, userIds));
    }

    @Override
    public HotelUserAccount addDeviceUserAccount(UserDevice userDevice) {
        HotelUserAccount user = hotelUserAccountMapper.selectById(userDevice.getUserId());
        ValidUtils.isNullThrow(user, "用户不存在");

        //插入家和用户关系表数据
        HomeUser homeUser = HomeUser.builder().homeId(userDevice.getHomeId()).userId(userDevice.getUserId()).memberUserId(user.getId()).memberMobile(user.getMobile()).isDefaultHome(true).isMain(false).type(AccountTypeEnum.SUB_EDIT.getCode()).build();
        homeUserService.addAndCache(homeUser);

        return user;
    }

    @Override
    public HotelUserAccount addTempUserAccount(SubTempAccountAddDto dto, String userId) {
        ValidUtils.isFalseThrow(LocalDateTime.now().isBefore(dto.getExpires()), "过期时间要在当前时间之后");
        Home home = homeService.getOne(new QueryWrapper<>(Home.builder().id(dto.getHomeId()).userId(userId).build()));
        ValidUtils.isNullThrow(home, "家庭不存在");

        HotelUserAccount user = HotelUserAccount.builder().id(IdUtils.nextId()).actualUserId(userId).mobile(IdUtils.nextTimestamp() + "").nickname(home.getHomeName() + "_" + RandomGeneratorUtils.getCode(3)).type(AccountTypeEnum.HOTEL_SUB_TEMP.getCode()).build();

        hotelUserAccountMapper.insert(user);

        //插入家和用户关系表数据
        HomeUser homeUser = HomeUser.builder().homeId(home.getId()).userId(home.getUserId()).memberUserId(user.getId()).memberMobile(user.getMobile()).isDefaultHome(true).isMain(false).type(AccountTypeEnum.HOTEL_SUB_TEMP.getCode()).build();
        homeUserService.addAndCache(homeUser);
        return user;
    }

    @Override
    public HotelUserAccount freshTokenTempUserAccount(SubTempAccountEditDto dto, String actualUserId) {
        ValidUtils.isFalseThrow(LocalDateTime.now().isBefore(dto.getExpires()), "过期时间要在当前时间之后");

        HotelUserAccount user = hotelUserAccountMapper.selectOne(new QueryWrapper<>(HotelUserAccount.builder().id(dto.getId()).actualUserId(actualUserId).type(AccountTypeEnum.HOTEL_SUB_TEMP.getCode()).build()));
        ValidUtils.isNullThrow(user, "数据不存在");

        return user;
    }

    @Override
    public HotelUserAccount editDeviceUserAccount(UserDevice userDevice, Boolean flag) {
        HotelUserAccount user = hotelUserAccountMapper.selectById(userDevice.getUserId());
        ValidUtils.isNullThrow(user, "用户不存在");

        user.setType(flag ? AccountTypeEnum.SUB_EDIT.getCode() : AccountTypeEnum.SUB_UN_EDIT.getCode());
        hotelUserAccountMapper.updateById(user);


        //更新家和用户关系表数据
        HomeUser homeUser = homeUserService.getOneCache(userDevice.getHomeId(), user.getId());
        homeUserService.editAndCache(homeUser, flag ? AccountTypeEnum.SUB_EDIT.getCode() : AccountTypeEnum.SUB_UN_EDIT.getCode());
        return user;
    }
}