package com.lj.iot.biz.db.smart.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.lj.iot.biz.db.smart.entity.HomeUser;

import java.util.List;

/**
 * 家和用户关联表 服务类
 *
 * @author xm
 * @since 2022-07-13
 */
public interface IHomeUserService extends IService<HomeUser> {

    /**
     * 根据房间id获取用户信息
     *
     * @param homeId
     * @return
     */
    List<String> getEditMemberUserIdsByHomeId(Long homeId);

    void deleteAndCache(HomeUser homeUser);

    HomeUser addAndCache(HomeUser homeUser);

    HomeUser editAndCache(HomeUser homeUser, String type);

    HomeUser getOneCache(Long homeId, String memberUserId);
}
