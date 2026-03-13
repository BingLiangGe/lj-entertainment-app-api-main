package com.lj.iot.biz.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.lj.iot.biz.hotel.dto.IdDto;
import com.lj.iot.biz.hotel.dto.RfModelAddDto;
import com.lj.iot.biz.hotel.dto.RfModelEditDto;
import com.lj.iot.common.base.dto.PageDto;
import com.lj.iot.feign.device.dto.RfModelDto;

/**
 * @author mz
 * @Date 2022/8/15
 * @since 1.0.0
 */
public interface BizRfModelService {

    /**
     * 分页查询
     *
     * @param pageDto
     * @return
     */
    IPage<RfModelDto> page(PageDto pageDto);

    /**
     * 新增
     *
     * @param paramDto
     */
    void add(RfModelAddDto paramDto);

    /**
     * 修改
     *
     * @param paramDto
     */
    void edit(RfModelEditDto paramDto);

    /**
     * 删除
     *
     * @param paramDto
     */
    void delete(IdDto paramDto);
}
