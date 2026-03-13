package com.lj.iot.biz.service.impl;

import cn.hutool.core.collection.CollectionUtil;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.lj.iot.biz.db.smart.entity.RfDeviceType;
import com.lj.iot.biz.db.smart.service.IRfDeviceTypeService;
import com.lj.iot.biz.hotel.dto.IdDto;
import com.lj.iot.biz.hotel.dto.RfDeviceTypeAddDto;
import com.lj.iot.biz.hotel.dto.RfDeviceTypeEditDto;
import com.lj.iot.biz.service.BizRfDeviceTypeService;
import com.lj.iot.common.base.dto.PageDto;
import com.lj.iot.common.base.enums.AppPlatEnum;
import com.lj.iot.common.base.vo.CommonResultVo;
import com.lj.iot.feign.device.RfBrandTypeApiFeignClient;
import com.lj.iot.feign.device.dto.RfBrandTypeDto;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * @author mz
 * @Date 2022/8/15
 * @since 1.0.0
 */
@Service
public class BizRfDeviceTypeServiceImpl implements BizRfDeviceTypeService {

    @Resource
    private IRfDeviceTypeService rfDeviceTypeService;
    @Resource
    private RfBrandTypeApiFeignClient rfBrandTypeApiFeignClient;

    @Override
    public IPage<RfDeviceType> page(PageDto pageDto) {
        IPage<RfDeviceType> page = rfDeviceTypeService.page(new Page<>(pageDto.current, pageDto.size)
                , new QueryWrapper<RfDeviceType>()
                        .like("device_name", pageDto.getSearch()));
        List<RfDeviceType> rfDeviceTypeList = page.getRecords();
        for (RfDeviceType rfDeviceType : rfDeviceTypeList) {
            CommonResultVo<List<RfBrandTypeDto>> listRet = rfBrandTypeApiFeignClient.rfBrandTypeInfo(rfDeviceType.getId(), AppPlatEnum.ENTERTAINMENT_APP_ID.getCode());
            for (RfBrandTypeDto rfBrandType : listRet.getData()) {
                if (rfDeviceType.getBrandIds() == null) {
                    rfDeviceType.setBrandIds(new ArrayList<>());
                    rfDeviceType.setBrandNames(new ArrayList<>());
                }
                rfDeviceType.getBrandIds().add(rfBrandType.getBrandId());
                rfDeviceType.getBrandNames().add(rfBrandType.getBrandName());
            }
        }
        return page;
    }

    @Override
    public List<RfDeviceType> listByBrandId(Long brandId) {
        List<RfDeviceType> deviceTypeList = rfDeviceTypeService.list();
        CommonResultVo<List<RfBrandTypeDto>> listRet = rfBrandTypeApiFeignClient.rfBrandTypeList(brandId, AppPlatEnum.ENTERTAINMENT_APP_ID.getCode());

        if (CollectionUtil.isEmpty(listRet.getData())) {
            return deviceTypeList;
        }

        Set<Long> ids = new HashSet<>();
        for (RfBrandTypeDto rfBrandType : listRet.getData()) {
            ids.add(rfBrandType.getDeviceTypeId());
        }

        for (RfDeviceType rfDeviceType : deviceTypeList) {
            if (ids.contains(rfDeviceType.getId())) {
                rfDeviceType.setCheck(true);
            }
        }
        return deviceTypeList;
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public void add(RfDeviceTypeAddDto paramDto) {

//        long count = rfDeviceTypeService.count(new QueryWrapper<>(RfDeviceType.builder()
//                .deviceName(paramDto.getTypeName())
//                .build()));
//
//        ValidUtils.isFalseThrow(count == 0, "已存在该名字，请查证");
//
//        RfDeviceType deviceType = RfDeviceType.builder()
//                .deviceName(paramDto.getTypeName())
//                .build();
//        rfDeviceTypeService.save(deviceType);
//
//        if (paramDto.getBrandIds() != null) {
//            for (Long brandId : paramDto.getBrandIds()) {
//
//                BrandDto brand = iotplatManager.brandInfo(brandId);
//                ValidUtils.isNullThrow(brand, "品牌不存在");
//
//                rfBrandTypeService.save(RfBrandType.builder()
//                        .brandId(brand.getId())
//                        .brandName(brand.getBrandName())
//                        .firstLetter(PinyinUtil.getFirstLetter(brand.getBrandName().substring(0, 1), "").toUpperCase())
//                        .deviceTypeId(deviceType.getId())
//                        .build());
//            }
//        }
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public void edit(RfDeviceTypeEditDto paramDto) {

//        RfDeviceType deviceType = rfDeviceTypeService.getById(paramDto.getId());
//        ValidUtils.isNullThrow(deviceType, "设备类型不存在");
//
//        rfDeviceTypeService.updateById(RfDeviceType.builder()
//                .id(deviceType.getId())
//                .deviceName(paramDto.getTypeName())
//                .build());
//        if (paramDto.getBrandIds() != null) {
//            rfBrandTypeService.remove(new QueryWrapper<>(RfBrandType.builder()
//                    .deviceTypeId(deviceType.getId())
//                    .build()));
//            for (Long brandId : paramDto.getBrandIds()) {
//                RfBrand brand = rfBrandService.getById(brandId);
//                ValidUtils.isNullThrow(brand, "品牌不存在");
//                rfBrandTypeService.save(RfBrandType.builder()
//                        .brandId(brand.getId())
//                        .brandName(brand.getBrandName())
//                        .firstLetter(PinyinUtil.getFirstLetter(brand.getBrandName().substring(0, 1), "").toUpperCase())
//                        .deviceTypeId(deviceType.getId())
//                        .build());
//            }
//        }
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public void delete(IdDto paramDto) {

//        RfDeviceType deviceType = rfDeviceTypeService.getById(paramDto.getId());
//        ValidUtils.isNullThrow(deviceType, "设备类型不存在");
//
//        rfDeviceTypeService.removeById(deviceType.getId());
//
//        rfBrandTypeService.remove(new QueryWrapper<>(RfBrandType.builder()
//                .deviceTypeId(deviceType.getId())
//                .build()));
    }
}
