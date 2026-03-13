package com.lj.iot.biz.db.smart.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.lj.iot.biz.db.smart.entity.FenceNotice;

/**
 * <p>
 *  服务类
 * </p>
 *
 * @author tyj
 * @since 2023-10-23
 */
public interface IFenceNoticeService extends IService<FenceNotice> {

    Integer selectTodayNumber(String deviceId, Integer type);
}
