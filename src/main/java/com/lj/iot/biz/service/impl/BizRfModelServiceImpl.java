package com.lj.iot.biz.service.impl;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.lj.iot.biz.hotel.dto.IdDto;
import com.lj.iot.biz.hotel.dto.RfModelAddDto;
import com.lj.iot.biz.hotel.dto.RfModelEditDto;
import com.lj.iot.biz.service.BizRfModelService;
import com.lj.iot.common.base.dto.PageDto;
import com.lj.iot.feign.device.dto.RfModelDto;
import org.springframework.stereotype.Service;

/**
 * @author mz
 * @Date 2022/8/16
 * @since 1.0.0
 */
@Service
public class BizRfModelServiceImpl implements BizRfModelService {


    @Override
    public IPage<RfModelDto> page(PageDto pageDto) {
        //功能转移到设备平台
        return null;
    }

    @Override
    public void add(RfModelAddDto paramDto) {
        //功能转移到设备平台
        return ;
    }

    @Override
    public void edit(RfModelEditDto paramDto) {

        //功能转移到设备平台
        return ;
    }

    @Override
    public void delete(IdDto paramDto) {
        //功能转移到设备平台
        return ;
    }
}
