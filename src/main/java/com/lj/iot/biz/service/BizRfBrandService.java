package com.lj.iot.biz.service;

import com.lj.iot.biz.hotel.dto.IdDto;
import com.lj.iot.biz.hotel.dto.RfBrandAddDto;
import com.lj.iot.biz.hotel.dto.RfBrandEditDto;

/**
 * @author mz
 * @Date 2022/8/15
 * @since 1.0.0
 */
public interface BizRfBrandService {


    /**
     * 新增
     *
     * @param paramDto
     */
    void add(RfBrandAddDto paramDto);

    /**
     * 修改
     *
     * @param paramDto
     */
    void edit(RfBrandEditDto paramDto);

    /**
     * 删除
     *
     * @param paramDto
     */
    void delete(IdDto paramDto);
}
