package com.lj.iot.biz.service;

import com.lj.iot.biz.hotel.vo.HomeInfoVo;

import java.util.List;

/**
 * @author mz
 * @Date 2022/7/18
 * @since 1.0.0
 */
public interface BizHomeUserService {


    /**
     * 家庭信息
     *
     * @param homeId
     * @param userId
     * @return
     */
    HomeInfoVo info(Long homeId, String userId);

    /**
     * 根据homeId查询homeId下的所有用户
     *
     * @param homeId
     * @return
     */
    List<String> getMemberUserIdsByHomeId(Long homeId);

    List<String> getEditMemberUserIdsByHomeId(Long homeId);
}
