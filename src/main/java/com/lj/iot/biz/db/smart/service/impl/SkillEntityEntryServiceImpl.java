package com.lj.iot.biz.db.smart.service.impl;


import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lj.iot.biz.hotel.dto.EntityEntryPageDto;
import com.lj.iot.biz.db.smart.entity.SkillEntityEntry;
import com.lj.iot.biz.db.smart.mapper.SkillEntityEntryMapper;
import com.lj.iot.biz.db.smart.service.ISkillEntityEntryService;

import org.springframework.stereotype.Service;

/**
 * <p>
 * 实体词条 服务实现类
 * </p>
 *
 * @author xm
 * @since 2022-09-06
 */

@Service
public class SkillEntityEntryServiceImpl extends ServiceImpl<SkillEntityEntryMapper, SkillEntityEntry> implements ISkillEntityEntryService {

    @Override
    public IPage<SkillEntityEntry> customPage(EntityEntryPageDto pageDto) {
        return this.baseMapper.customPage(new Page<>(pageDto.current,pageDto.size), pageDto);
    }
}
