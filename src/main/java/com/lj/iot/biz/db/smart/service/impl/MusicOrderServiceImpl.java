package com.lj.iot.biz.db.smart.service.impl;


import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lj.iot.biz.hotel.dto.MusicOrderPageDto;
import com.lj.iot.biz.hotel.vo.MusicOrderPageVo;
import com.lj.iot.biz.db.smart.entity.MusicOrder;
import com.lj.iot.biz.db.smart.mapper.MusicOrderMapper;
import com.lj.iot.biz.db.smart.service.IMusicOrderService;
import org.springframework.stereotype.Service;

/**
 * 
 * 音乐畅听卡订单表 服务实现类
 * 
 *
 * @author xm
 * @since 2022-07-13
 */

@Service
public class MusicOrderServiceImpl extends ServiceImpl<MusicOrderMapper, MusicOrder> implements IMusicOrderService {

    @Override
    public IPage<MusicOrderPageVo> customPage(MusicOrderPageDto pageDto) {
        return this.baseMapper.customPage(new Page<>(pageDto.current,pageDto.size), pageDto);
    }
}
