package com.lj.iot.api.hotel.web.auth;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.lj.iot.api.hotel.aop.CustomPermissions;
import com.lj.iot.biz.db.smart.entity.HotelUserAccount;
import com.lj.iot.biz.db.smart.entity.UserDevice;
import com.lj.iot.biz.db.smart.mapper.HotelUserAccountMapper;
import com.lj.iot.biz.db.smart.service.IUserDeviceService;
import com.lj.iot.biz.hotel.dto.IdStrDto;
import com.lj.iot.biz.hotel.dto.SubDeviceAccountEditDto;
import com.lj.iot.biz.hotel.dto.SubTempAccountAddDto;
import com.lj.iot.biz.hotel.dto.SubTempAccountEditDto;
import com.lj.iot.biz.hotel.enums.AccountTypeEnum;
import com.lj.iot.biz.service.BizUserAccountService;
import com.lj.iot.common.base.dto.UserDto;
import com.lj.iot.common.base.enums.AppPlatEnum;
import com.lj.iot.common.base.vo.CommonResultVo;
import com.lj.iot.common.base.vo.LoginVo;
import com.lj.iot.common.sso.util.LoginUtils;
import com.lj.iot.common.util.ValidUtils;
import io.swagger.annotations.Api;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.validation.Valid;

/**
 * 子账号
 */
@RestController
@RequestMapping("/api/auth/sub/user_account")
@Api(tags = "酒店子账号相关接口")
public class AuthSubUserAccountController {

    @Resource
    private IUserDeviceService userDeviceService;

    @Resource
    private BizUserAccountService bizUserAccountService;
    @Resource
    private HotelUserAccountMapper hotelUserAccountMapper;

    /**
     * 切换账户类型[主控设备]
     *
     * @param dto
     * @return
     */
    @PostMapping("edit")
    @CustomPermissions("sub:user_account:edit")
    public CommonResultVo<String> edit(@RequestBody @Valid SubDeviceAccountEditDto dto) {
        UserDevice userDevice = userDeviceService.masterStatus(dto.getDeviceId(), LoginUtils.getUser().getActualUserId());
        HotelUserAccount user = bizUserAccountService.editDeviceUserAccount(userDevice, dto.getEditFlag());

        //刷新token
        LoginUtils.fresh(UserDto.builder().platform(AppPlatEnum.ENTERTAINMENT_APP_ID.getCode()).uId(user.getId()).account(user.getMobile()).actualUserId(user.getActualUserId()).build());

        return CommonResultVo.SUCCESS();
    }

    /**
     * 新增子账号[酒店账号]
     *
     * @param dto
     * @return
     */
    @PostMapping("add")
    @CustomPermissions("sub:user_account:add")
    public CommonResultVo<LoginVo<HotelUserAccount>> add(@RequestBody @Valid SubTempAccountAddDto dto) {
        HotelUserAccount user = bizUserAccountService.addTempUserAccount(dto, LoginUtils.getUser().getActualUserId());

        //登录token 缓存token
        String token = LoginUtils.login(UserDto.builder().platform(AppPlatEnum.ENTERTAINMENT_APP_ID.getCode()).uId(user.getId()).account(user.getMobile()).actualUserId(user.getActualUserId()).build());

        return CommonResultVo.SUCCESS(LoginVo.<HotelUserAccount>builder().account(user.getMobile()).userInfo(user).token(token).build());
    }

    /**
     * 刷新TOKEN[酒店账号]
     *
     * @param dto
     * @return
     */
    @PostMapping("fresh_token")
    @CustomPermissions("sub:user_account:fresh_token")
    public CommonResultVo<LoginVo<HotelUserAccount>> freshToken(@RequestBody @Valid SubTempAccountEditDto dto) {
        HotelUserAccount user = bizUserAccountService.freshTokenTempUserAccount(dto, LoginUtils.getUser().getActualUserId());

        //刷新token
        LoginUtils.fresh(UserDto.builder().platform(AppPlatEnum.ENTERTAINMENT_APP_ID.getCode()).uId(user.getId()).account(user.getMobile()).actualUserId(user.getActualUserId()).build());

        return CommonResultVo.SUCCESS();
    }

    /**
     * 删除子账号[酒店账号]
     *
     * @param dto
     * @return
     */
    @PostMapping("delete")
    @CustomPermissions("sub:user_account:delete")
    public CommonResultVo<LoginVo<HotelUserAccount>> delete(@RequestBody @Valid IdStrDto dto) {
        HotelUserAccount user = hotelUserAccountMapper.selectOne(new QueryWrapper<>(HotelUserAccount.builder().id(dto.getId()).actualUserId(LoginUtils.getUser().getActualUserId()).type(AccountTypeEnum.HOTEL_SUB_TEMP.getCode()).build()));

        ValidUtils.isNullThrow(user, "数据不存在");

        bizUserAccountService.cancellation(user.getId());

        LoginUtils.logout(UserDto.builder().platform(AppPlatEnum.ENTERTAINMENT_APP_ID.getCode()).uId(user.getId()).account(user.getMobile()).actualUserId(user.getActualUserId()).build());

        return CommonResultVo.SUCCESS();
    }
}