package com.lj.iot.api.hotel.web.auth;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.lj.iot.api.hotel.aop.CustomPermissions;
import com.lj.iot.biz.hotel.dto.IdDto;
import com.lj.iot.biz.hotel.dto.UserGoodsAddDto;
import com.lj.iot.biz.hotel.dto.UserGoodsEditDto;
import com.lj.iot.biz.hotel.vo.SeachDeviceVo;
import com.lj.iot.biz.db.smart.entity.UserGoods;
import com.lj.iot.biz.service.BizUserGoodsService;
import com.lj.iot.common.base.dto.PageDto;
import com.lj.iot.common.base.dto.UserDto;
import com.lj.iot.common.base.vo.CommonResultVo;
import javax.annotation.Resource;

import com.lj.iot.common.sso.util.LoginUtils;
import io.swagger.annotations.Api;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;

/**
 * 商品库存
 */
@RestController
@RequestMapping("api/auth/user_goods")
@Api(tags = "商品库存相关接口")
public class UserGoodsController {

    @Resource
    private BizUserGoodsService bizUserGoodsService;

    /**
     * 分页
     */
    @GetMapping("page")
    @CustomPermissions("user_goods:page")
    public CommonResultVo<IPage<UserGoods>> page(@Valid PageDto dto) {
        return CommonResultVo.SUCCESS(bizUserGoodsService.customPage(dto, LoginUtils.getUser().getHotelId(), LoginUtils.getUser().getActualUserId()));
    }

    @GetMapping("pageDevice")
    public CommonResultVo<IPage<SeachDeviceVo>> pageDevice(@Valid PageDto dto) {
        return CommonResultVo.SUCCESS(bizUserGoodsService.customPageUserDevice(dto));
    }

    /**
     * 添加
     */
    @PostMapping("add")
    @CustomPermissions("user_goods:add")
    public CommonResultVo<String> add(@RequestBody @Valid UserGoodsAddDto dto) {
        bizUserGoodsService.add(dto, LoginUtils.getUser().getHotelId(), LoginUtils.getUser().getActualUserId());
        return CommonResultVo.SUCCESS();
    }

    /**
     * 编辑
     */
    @PostMapping("edit")
    @CustomPermissions("user_goods:edit")
    public CommonResultVo<String> edit(@RequestBody @Valid UserGoodsEditDto dto) {
        bizUserGoodsService.edit(dto, LoginUtils.getUser().getHotelId(),LoginUtils.getUser().getActualUserId());
        return CommonResultVo.SUCCESS();
    }

    /**
     * 删除
     *
     * @param dto
     * @return
     */
    @PostMapping("delete")
    @CustomPermissions("user_goods:delete")
    public CommonResultVo deleteHomeById(@RequestBody @Valid IdDto dto) {
        bizUserGoodsService.delete(dto, LoginUtils.getUser().getActualUserId());
        return CommonResultVo.SUCCESS();
    }
}