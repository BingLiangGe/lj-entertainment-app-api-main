package com.lj.iot.biz.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lj.iot.biz.db.smart.entity.AppUpgrade;
import com.lj.iot.biz.db.smart.service.IAppUpgradeService;
import com.lj.iot.biz.service.BizAppUpgradeService;
import com.lj.iot.common.base.dto.PageDto;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.time.LocalDateTime;

/**
 * 产品升级管理
 *
 * @author mz
 * @Date 2022/7/21
 * @since 1.0.0
 */
@Service
public class BizAppUpgradeImpl implements BizAppUpgradeService {

    @Resource
    private IAppUpgradeService appUpgradeService;

    @Override
    public IPage<AppUpgrade> customPage(PageDto pageDto) {
        return appUpgradeService.page(new Page<>(pageDto.current,pageDto.size));
    }

    @Override
    public void add(AppUpgrade paramDto) {
        paramDto.setCreateTime(LocalDateTime.now());
        paramDto.setUpdateTime(LocalDateTime.now());
         appUpgradeService.save(paramDto);
    }

    @Override
    public void edit(AppUpgrade paramDto) {
        paramDto.setUpdateTime(LocalDateTime.now());
        appUpgradeService.updateById(paramDto);
    }

    @Override
    public void delete(AppUpgrade paramDto) {
        appUpgradeService.removeById(paramDto.getId());
    }

    @Override
    public AppUpgrade findByVersionCode(long versionCode, Integer type) {
        return appUpgradeService.findByVersionCode(versionCode,type);
    }

    @Override
    public AppUpgrade findMasterControlUrl(long versionCode) {
        return appUpgradeService.findMasterControlUrl(versionCode);
    }


}
