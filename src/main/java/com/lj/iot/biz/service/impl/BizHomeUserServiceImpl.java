package com.lj.iot.biz.service.impl;


import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.lj.iot.biz.hotel.vo.HomeInfoVo;
import com.lj.iot.biz.db.smart.entity.Home;
import com.lj.iot.biz.db.smart.entity.HomeUser;
import com.lj.iot.biz.db.smart.service.IHomeService;
import com.lj.iot.biz.db.smart.service.IHomeUserService;
import com.lj.iot.biz.service.BizHomeUserService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;
import java.util.stream.Collectors;

/**
 * 房屋-成员
 *
 * @author mz
 * @Date 2022/7/18
 * @since 1.0.0
 */
@Slf4j
@Service
public class BizHomeUserServiceImpl implements BizHomeUserService {

    @Resource
    private IHomeUserService homeUserService;

    @Resource
    private IHomeService homeService;

    @Override
    public HomeInfoVo info(Long homeId, String userId) {
        Home home = homeService.getById(homeId);
        return HomeInfoVo.builder()
                .homeId(home.getId())
                .isMain(home.getUserId().equals(userId))
                .isDefaultHome(home.getIsDefaultHome())
                .homeName(home.getHomeName())
                .address(home.getAddress())
                .country(home.getCountry())
                .province(home.getProvince())
                .city(home.getCity())
                .district(home.getDistrict())
                .lat(home.getLat())
                .lng(home.getLng())
                .build();
    }

    @Override
    public List<String> getMemberUserIdsByHomeId(Long homeId) {
        return homeUserService.list(new LambdaQueryWrapper<HomeUser>().eq(HomeUser::getHomeId,homeId))
                .stream().map(HomeUser::getMemberUserId).distinct().collect(Collectors.toList());
    }

    @Override
    public List<String> getEditMemberUserIdsByHomeId(Long homeId) {
        return homeUserService.getEditMemberUserIdsByHomeId(homeId);
    }
}