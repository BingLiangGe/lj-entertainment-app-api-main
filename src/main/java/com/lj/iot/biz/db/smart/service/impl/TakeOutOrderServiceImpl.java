package com.lj.iot.biz.db.smart.service.impl;


import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lj.iot.biz.db.smart.entity.TakeOutOrder;
import com.lj.iot.biz.db.smart.mapper.TakeOutOrderMapper;
import com.lj.iot.biz.db.smart.service.ITakeOutOrderService;
import org.springframework.stereotype.Service;

/**
 *
 * 外卖订单表 服务实现类
 * 
 *
 * @author xm
 * @since 2022-07-13
 */

@Service
public class TakeOutOrderServiceImpl extends ServiceImpl<TakeOutOrderMapper, TakeOutOrder> implements ITakeOutOrderService {

}
