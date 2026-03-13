package com.lj.iot.biz.db.smart.service.impl;


import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lj.iot.biz.db.smart.mapper.ProductUpgradeMapper;
import com.lj.iot.biz.hotel.dto.ProductPageDto;
import com.lj.iot.biz.db.smart.entity.ProductUpgrade;
import com.lj.iot.biz.db.smart.service.IProductUpgradeService;

import com.lj.iot.biz.db.smart.util.PageUtil;
import org.apache.commons.lang3.StringUtils;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;

/**
 * 产品升级表 服务实现类
 *
 * @author xm
 * @since 2022-07-21
 */

@Service
public class ProductUpgradeServiceImpl extends ServiceImpl<ProductUpgradeMapper, ProductUpgrade> implements IProductUpgradeService {

    @Resource
    private ProductUpgradeMapper mapper;

    @Override
    public PageUtil<ProductUpgrade> productUpgradePage(Integer pageIndex, Integer pageSize, ProductUpgrade req) {
        PageUtil<ProductUpgrade> pageUtil = new PageUtil<>();

        IPage<ProductUpgrade> pageRet = mapper.selectPage(new Page<>(pageIndex, pageSize),
                new LambdaQueryWrapper<ProductUpgrade>()
                        .eq(StringUtils.isNotBlank(req.getProductId()), ProductUpgrade::getProductId, req.getProductId())
                        .eq(StringUtils.isNotBlank(req.getHardWareVersion()), ProductUpgrade::getHardWareVersion, req.getHardWareVersion())
                        .ne(StringUtils.isBlank(req.getHardWareVersion()), ProductUpgrade::getHardWareVersion, "1.1")
                        .orderByDesc(ProductUpgrade::getCreateTime)
        );
        pageUtil.setRows(pageRet.getRecords());
        pageUtil.setTotal(pageRet.getTotal());

        return pageUtil;
    }

    @Override
    public List<String> findUpgradeGroup() {
        return mapper.findUpgradeGroup();
    }

    @Override
    public ProductUpgrade findNewUpgradeByProduct(String productId,String hardWareVersion, String softWareVersion) {
        return mapper.findNewUpgradeByProduct(productId,hardWareVersion,softWareVersion);
    }

    @Override
    public IPage<ProductUpgrade> newPage(IPage<ProductUpgrade> pageDto, ProductPageDto pDto) {
        return this.baseMapper.newPage(pageDto, pDto);
    }

    @Override
    public ProductUpgrade findByMaxId(String productId) {
        return this.baseMapper.findByMaxId(productId);
    }
}
