package com.lj.iot.biz.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lj.iot.biz.db.smart.entity.ProductUpgrade;
import com.lj.iot.biz.db.smart.service.IProductUpgradeService;
import com.lj.iot.biz.hotel.dto.ProductPageDto;
import com.lj.iot.biz.hotel.dto.ProductUpgradeAddDto;
import com.lj.iot.biz.hotel.dto.ProductUpgradeEditDto;
import com.lj.iot.biz.service.BizProductUpgrade;
import com.lj.iot.common.base.dto.PageDto;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;

/**
 * 产品升级管理
 *
 * @author mz
 * @Date 2022/7/21
 * @since 1.0.0
 */
@Service
public class BizProductUpgradeImpl implements BizProductUpgrade {

    @Resource
    private IProductUpgradeService productUpgradeService;

    @Override
    public IPage<ProductUpgrade> customPage(PageDto pageDto) {
        return productUpgradeService.page(new Page<>(pageDto.current,pageDto.size));
    }

    @Override
    public void add(ProductUpgradeAddDto paramDto) {

        productUpgradeService.save(ProductUpgrade.builder()
                .productId(paramDto.getProductId())
                .versionUrl(paramDto.getVersionUrl())
                .oldVersion(paramDto.getOldVersion())
                .newVersion(paramDto.getNewVersion())
                .updePackageName(paramDto.getUpdePackageName())
                .updePackageDetails(paramDto.getUpdePackageDetails())
                .hardWareVersion(paramDto.getHardWareVersion())
                .build());
    }

    @Override
    public void edit(ProductUpgradeEditDto paramDto) {
        productUpgradeService.updateById(ProductUpgrade.builder()
                .id(paramDto.getId())
                .versionUrl(paramDto.getVersionUrl())
                .oldVersion(paramDto.getOldVersion())
                .newVersion(paramDto.getNewVersion())
                .updePackageName(paramDto.getUpdePackageName())
                .updePackageDetails(paramDto.getUpdePackageDetails())
                .hardWareVersion(paramDto.getHardWareVersion())
                .valid(paramDto.getValid())
                .build());
    }

    @Override
    public IPage<ProductUpgrade> newCustomPage(ProductPageDto pageDto) {
        IPage<ProductUpgrade> page = new Page<>(pageDto.current,pageDto.size);
        return productUpgradeService.newPage(page,pageDto);

    }

    @Override
    public ProductUpgrade findByMaxId(String productId) {
        return productUpgradeService.findByMaxId(productId);
    }
}
