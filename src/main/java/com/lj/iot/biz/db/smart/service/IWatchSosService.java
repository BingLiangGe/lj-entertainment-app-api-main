package com.lj.iot.biz.db.smart.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.lj.iot.biz.hotel.vo.WatchSosVo;
import com.lj.iot.biz.db.smart.entity.WatchSos;

import java.util.List;

/**
 * <p>
 * 手表sos记录 服务类
 * </p>
 *
 * @author tyj
 * @since 2023-10-25
 */
public interface IWatchSosService extends IService<WatchSos> {


     void daring(String deviceId, Integer type, String value);

    List<WatchSosVo> getSosList(String deviceId, String date, Integer type);
}
