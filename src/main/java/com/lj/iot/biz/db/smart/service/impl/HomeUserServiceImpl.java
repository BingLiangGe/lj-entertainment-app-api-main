package com.lj.iot.biz.db.smart.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lj.iot.biz.db.smart.entity.HomeUser;
import com.lj.iot.biz.db.smart.mapper.HomeUserMapper;
import com.lj.iot.biz.db.smart.service.IHomeUserService;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.CachePut;
import org.springframework.stereotype.Service;

import java.util.List;

/**
 * 家和用户关联表 服务实现类
 *
 * @author xm
 * @since 2022-07-13
 */
@Service
public class HomeUserServiceImpl extends ServiceImpl<HomeUserMapper, HomeUser> implements IHomeUserService {

    @Override
    public List<String> getEditMemberUserIdsByHomeId(Long homeId) {
        return this.baseMapper.getEditMemberUserIdsByHomeId(homeId);
    }

    @CacheEvict(value = "common-cache", key = "'HomeUser:'+#homeUser.homeId+'.'+#homeUser.memberUserId")
    @Override
    public void deleteAndCache(HomeUser homeUser) {
        this.removeById(homeUser.getId());
    }

    @CachePut(value = "common-cache", key = "'HomeUser:'+#homeUser.homeId+'.'+#homeUser.memberUserId", unless = "#result == null")
    @Override
    public HomeUser addAndCache(HomeUser homeUser) {
        this.save(homeUser);
        return this.getById(homeUser.getId());
    }

    @CachePut(value = "common-cache", key = "'HomeUser:'+#homeUser.homeId+'.'+#homeUser.memberUserId", unless = "#result == null")
    @Override
    public HomeUser editAndCache(HomeUser homeUser, String type) {
        this.updateById(HomeUser.builder()
                .id(homeUser.getId())
                .type(type)
                .build());
        return this.getById(homeUser.getId());
    }

    //@Cacheable(value = "common-cache", key = "'HomeUser:'+#homeId+'.'+#memberUserId", unless = "#result == null")
    @Override
    public HomeUser getOneCache(Long homeId, String memberUserId) {
        return this.getOne(new QueryWrapper<>(HomeUser.builder()
                .homeId(homeId)
                .memberUserId(memberUserId)
                .build()));
    }

}
