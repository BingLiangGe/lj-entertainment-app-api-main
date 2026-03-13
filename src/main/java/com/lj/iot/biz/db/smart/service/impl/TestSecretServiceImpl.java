package com.lj.iot.biz.db.smart.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.lj.iot.biz.db.smart.entity.TestSecret;
import com.lj.iot.biz.db.smart.mapper.TestSecretMapper;
import com.lj.iot.biz.db.smart.service.ITestSecretService;
import org.springframework.stereotype.Service;

/**
 * <p>
 *  服务实现类
 * </p>
 *
 * @author tyj
 * @since 2023-08-02
 */
@Service
public class TestSecretServiceImpl extends ServiceImpl<TestSecretMapper, TestSecret> implements ITestSecretService {

}
