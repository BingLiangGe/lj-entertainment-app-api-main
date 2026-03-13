package com.lj.iot.biz.db.smart.service;

import com.lj.iot.biz.hotel.dto.LoginDto;
import com.lj.iot.biz.db.smart.entity.HotelUserAccount;

public interface BizHotelUserAccountService {

    HotelUserAccount register(LoginDto loginDto);
}
