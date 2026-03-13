package com.lj.iot.biz.service;

import com.lj.iot.biz.hotel.dto.SubTempAccountAddDto;
import com.lj.iot.biz.hotel.dto.SubTempAccountEditDto;
import com.lj.iot.biz.db.smart.entity.HotelUserAccount;
import com.lj.iot.biz.db.smart.entity.UserDevice;
import com.lj.iot.common.base.vo.CommonResultVo;

public interface BizUserAccountService {

    CommonResultVo<String> sendTokenComment();

    void cancellation(String userId);

    HotelUserAccount addDeviceUserAccount(UserDevice userDevice);

    HotelUserAccount addTempUserAccount(SubTempAccountAddDto dto, String userId);

    HotelUserAccount freshTokenTempUserAccount(SubTempAccountEditDto dto, String actualUserId);

    HotelUserAccount editDeviceUserAccount(UserDevice userDevice, Boolean flag);
}
