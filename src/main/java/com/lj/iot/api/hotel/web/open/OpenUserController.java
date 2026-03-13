/**
 * Copyright (c) 2016-2019 人人开源 All rights reserved.
 * <p>
 * https://www.renren.io
 * <p>
 * 版权所有，侵权必究！
 */

package com.lj.iot.api.hotel.web.open;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.lj.iot.biz.db.smart.entity.HotelUserAccount;
import com.lj.iot.biz.db.smart.service.BizHotelUserAccountService;
import com.lj.iot.biz.db.smart.service.IHotelUserAccountService;
import com.lj.iot.biz.db.smart.service.IHotelUserService;
import com.lj.iot.biz.hotel.dto.LoginDto;
import com.lj.iot.biz.hotel.dto.LoginSmsDto;
import com.lj.iot.biz.hotel.vo.HotelDataVo;
import com.lj.iot.common.base.dto.UserDto;
import com.lj.iot.common.base.enums.AppPlatEnum;
import com.lj.iot.common.base.vo.CommonResultVo;
import com.lj.iot.common.base.vo.LoginVo;
import com.lj.iot.common.redis.service.ICacheService;
import com.lj.iot.common.sms.service.ISmsService;
import com.lj.iot.common.sso.constant.RedisConstant;
import com.lj.iot.common.sso.util.LoginUtils;
import com.lj.iot.common.util.ValidUtils;
import io.swagger.annotations.Api;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.validation.Valid;
import java.util.List;

/**
 * 登录相关
 */
@RequestMapping("api/open")
@RestController
@Api(tags = "酒店用户登录相关开放接口")
public class OpenUserController {

    @Resource
    private ICacheService cacheService;
    @Resource
    private IHotelUserAccountService hotelUserAccountService;
    @Resource(name = "SmsServiceImpl")
    private ISmsService smsService;

    @Resource
    private IHotelUserService hotelUserService;

    @Resource
    private BizHotelUserAccountService bizHotelUserAccountService;

    /**
     * 登录
     *
     * @param loginDto
     * @return
     */
    @PostMapping("login")
    public CommonResultVo<LoginVo<HotelUserAccount>> login(@RequestBody @Valid LoginDto loginDto) {

        check(loginDto);
        HotelUserAccount user = hotelUserAccountService.getOne(new QueryWrapper<>(HotelUserAccount.builder()
                .mobile(loginDto.getAccount())
                .build()));
        ValidUtils.isNullThrow(user, "数据不存在");

        //查询默认酒店
        HotelDataVo hotelDataVo = hotelUserService.defaultHotel(user.getId());
        ValidUtils.isNullThrow(hotelDataVo, "还没有酒店。账号异常");

        //获取权限
        List<String> perms = hotelUserService.permissions(hotelDataVo.getIsMain(), hotelDataVo.getHotelId(), hotelDataVo.getMemberUserId());

        //登录token 缓存token
        String token = LoginUtils.login(UserDto.builder()
                .platform(AppPlatEnum.ENTERTAINMENT_APP_ID.getCode())
                .uId(user.getId())
                .account(user.getMobile())
                .perms(perms)
                .actualUserId(user.getActualUserId())
                .isMain(hotelDataVo.getIsMain())
                .hotelId(hotelDataVo.getHotelId())
                .build());

        return CommonResultVo.SUCCESS(LoginVo.<HotelUserAccount>builder()
                .account(user.getMobile())
                .userInfo(user)
                .params(hotelDataVo.getHotelId())
                .token(token).build());
    }

    /**
     * 注册
     *
     * @param loginDto
     * @return
     */
    @PostMapping("register")
    public CommonResultVo<LoginVo<HotelUserAccount>> register(@RequestBody @Valid LoginDto loginDto) {
        check(loginDto);

        HotelUserAccount user = hotelUserAccountService.getOne(new QueryWrapper<>(HotelUserAccount.builder()
                .mobile(loginDto.getAccount())
                .build()));
        ValidUtils.noNullThrow(user, "账号已存在");

        user = bizHotelUserAccountService.register(loginDto);

        //查询默认酒店
        HotelDataVo hotelDataVo = hotelUserService.defaultHotel(user.getId());
        ValidUtils.isNullThrow(hotelDataVo, "还没有酒店。账号异常");

        //获取权限
        List<String> perms = hotelUserService.permissions(hotelDataVo.getIsMain(), hotelDataVo.getHotelId(), hotelDataVo.getMemberUserId());

        //登录token 缓存token
        String token = LoginUtils.login(UserDto.builder()
                .platform(AppPlatEnum.ENTERTAINMENT_APP_ID.getCode())
                .uId(user.getId())
                .account(user.getMobile())
                .perms(perms)
                .actualUserId(user.getActualUserId())
                .isMain(hotelDataVo.getIsMain())
                .hotelId(hotelDataVo.getHotelId())
                .build());

        return CommonResultVo.SUCCESS(LoginVo.<HotelUserAccount>builder()
                .account(user.getMobile())
                .userInfo(user)
                .token(token).build());
    }

    /**
     * 获取短信验证码
     *
     * @param loginDto
     * @return
     */
    @PostMapping("sms")
    public CommonResultVo<String> sms(@RequestBody @Valid LoginSmsDto loginDto) {
        sendSms(loginDto);
        return CommonResultVo.SUCCESS();
    }

    @PostMapping("smsQy")
    public CommonResultVo<String> smsQy(@RequestBody @Valid LoginSmsDto loginDto) {
        sendSmsQy(loginDto);
        return CommonResultVo.SUCCESS();
    }

    /**
     * 登录获取短信
     *
     * @param paramDto
     */
    private void sendSms(LoginSmsDto paramDto) {
        String key = AppPlatEnum.ENTERTAINMENT_APP_ID.getCode() + RedisConstant.code_check + paramDto.getAccount();
        String code = smsService.sendVerificationCode(paramDto.getAccount());
        cacheService.addSeconds(key, code, 60 * 5 * 1000L);
    }

    private void sendSmsQy(LoginSmsDto paramDto) {
        String key = AppPlatEnum.ENTERTAINMENT_APP_ID.getCode() + RedisConstant.code_check + paramDto.getAccount();
        String code = smsService.sendVerificationCodeQy(paramDto.getAccount());
        cacheService.addSeconds(key, code, 60 * 5 * 1000L);
    }

    private void check(LoginDto paramDto) {
        String key = AppPlatEnum.ENTERTAINMENT_APP_ID.getCode() + RedisConstant.code_check + paramDto.getAccount();
        String redisCode = cacheService.get(key);
        ValidUtils.isFalseThrow(paramDto.getCode().equals(redisCode), "验证码不正确，请查证后再试");
        cacheService.del(key);
    }
}