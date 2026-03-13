package com.lj.iot.biz.db.smart.service.impl;

import com.lj.iot.biz.hotel.dto.LoginDto;
import com.lj.iot.biz.hotel.enums.AccountTypeEnum;
import com.lj.iot.biz.db.smart.entity.Hotel;
import com.lj.iot.biz.db.smart.entity.HotelUser;
import com.lj.iot.biz.db.smart.entity.HotelUserAccount;
import com.lj.iot.biz.db.smart.service.BizHotelUserAccountService;
import com.lj.iot.biz.db.smart.service.IHotelService;
import com.lj.iot.biz.db.smart.service.IHotelUserAccountService;
import com.lj.iot.biz.db.smart.service.IHotelUserService;
import com.lj.iot.common.util.IdUtils;
import javax.annotation.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class BizHotelUserAccountServiceImpl implements BizHotelUserAccountService {

    @Resource
    private IHotelUserAccountService hotelUserAccountService;

    @Resource
    private IHotelService hotelService;

    @Resource
    private IHotelUserService hotelUserService;

    @Transactional(rollbackFor = Exception.class)
    @Override
    public HotelUserAccount register(LoginDto loginDto) {

        String id = IdUtils.nextId();
        HotelUserAccount hotelUserAccount = HotelUserAccount.builder()
                .id(id)
                .actualUserId(id)
                .mobile(loginDto.getAccount())
                .nickname(loginDto.getAccount())
                .type(AccountTypeEnum.HOTEL.getCode())
                .build();
        hotelUserAccountService.save(hotelUserAccount);

        hotelUserAccount = hotelUserAccountService.getById(hotelUserAccount.getId());

        //创建一个酒店
        Hotel hotel = Hotel.builder()
                .hotelName("我的酒店")
                .hotelUserId(hotelUserAccount.getId())
                .build();
        hotelService.save(hotel);

        //酒店成员
        HotelUser hotelUser = HotelUser.builder()
                .hotelId(hotel.getId())
                .hotelUserId(hotelUserAccount.getId())
                .isMain(true)
                .isDefault(true)
                .memberUserId(hotelUserAccount.getId())
                .build();
        hotelUserService.save(hotelUser);

        return hotelUserAccount;
    }
}
