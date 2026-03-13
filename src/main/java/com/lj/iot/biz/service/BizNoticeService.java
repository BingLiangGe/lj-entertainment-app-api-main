package com.lj.iot.biz.service;

import com.lj.iot.biz.db.smart.entity.UserDevice;
import com.lj.iot.biz.hotel.dto.IdDto;
import com.lj.iot.biz.service.aiui.dto.IntentDto;

/**
 *
 */
public interface BizNoticeService {

    void callWaiter(UserDevice masterUserDevice, IntentDto intentDto);

    void order(UserDevice masterUserDevice, IntentDto intentDto);

    void sos(UserDevice masterUserDevice);

    void handle(IdDto dto, String userId);

    void forHelp(UserDevice masterUserDevice, IntentDto intentDto);
}
