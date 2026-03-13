package com.lj.iot.api.hotel.web.auth;

import com.lj.iot.api.hotel.aop.CustomPermissions;
import com.lj.iot.biz.hotel.dto.HomeIdDto;
import com.lj.iot.biz.hotel.dto.HotelFloorHomeAddDto;
import com.lj.iot.biz.hotel.dto.HotelFloorHomeEditDto;
import com.lj.iot.biz.hotel.vo.FloorHomeVo;
import com.lj.iot.biz.db.smart.entity.Home;
import com.lj.iot.biz.db.smart.service.IHotelFloorHomeService;
import com.lj.iot.biz.db.smart.service.IHotelFloorService;
import com.lj.iot.biz.service.BizHotelFloorHomeService;
import com.lj.iot.biz.service.BizHotelFloorService;
import com.lj.iot.common.base.dto.UserDto;
import com.lj.iot.common.base.vo.CommonResultVo;
import com.lj.iot.common.sso.util.LoginUtils;
import io.swagger.annotations.Api;
import lombok.extern.slf4j.Slf4j;
import javax.annotation.Resource;

import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 楼层家庭
 */
@Slf4j
@RestController
@RequestMapping("api/auth/hotel_floor_home")
@Api(tags = "楼层房间关联关系相关接口")
public class HotelFloorHomeController {

    @Resource
    private BizHotelFloorHomeService bizHotelFloorHomeService;

    @Resource
    private IHotelFloorHomeService hotelFloorHomeService;

    @GetMapping("/getHomeList")
    public CommonResultVo getHomeList() {
        Long hotelId= LoginUtils.getUser().getHotelId();
        String userId=LoginUtils.getUser().getActualUserId();

        List<FloorHomeVo> floorHomeVoList = hotelFloorHomeService.listFloorHomeVo(hotelId, userId);
        Map<Long, List<FloorHomeVo>> map = new HashMap<>();
        Map<Long, Long> mapOutLine = new HashMap<>();
        List<FloorHomeVo> subList = null;
        Long sumOutLine;
        for (FloorHomeVo floorHomeVo : floorHomeVoList) {
            subList = map.computeIfAbsent(floorHomeVo.getFloorId(), k -> new ArrayList<>());
            sumOutLine = mapOutLine.computeIfAbsent(floorHomeVo.getFloorId(), k -> 0L);
            subList.add(floorHomeVo);
            sumOutLine += floorHomeVo.getOutLine();
            mapOutLine.put(floorHomeVo.getFloorId(), sumOutLine);
        }

        return CommonResultVo.SUCCESS(subList);
    }

    /**
     * 新增楼层
     */
    @CustomPermissions("hotel_floor_home:add")
    @PostMapping("add")
    public CommonResultVo<Home> add(@RequestBody @Valid HotelFloorHomeAddDto dto) {
        return CommonResultVo.SUCCESS(bizHotelFloorHomeService.add(dto,
                LoginUtils.getUser().getHotelId(),
                LoginUtils.getUser().getActualUserId()));
    }

    /**
     * 编辑
     */
    @CustomPermissions("hotel_floor_home:edit")
    @PostMapping("edit")
    public CommonResultVo<Home> edit(@RequestBody @Valid HotelFloorHomeEditDto dto) {
        return CommonResultVo.SUCCESS(bizHotelFloorHomeService.edit(dto,
                LoginUtils.getUser().getHotelId(),
                LoginUtils.getUser().getActualUserId()));
    }

    /**
     * 删除
     */
    @CustomPermissions("hotel_floor_home:delete")
    @PostMapping("delete")
    public CommonResultVo<String> delete(@RequestBody @Valid HomeIdDto dto) {
        bizHotelFloorHomeService.delete(dto, LoginUtils.getUser().getHotelId(), LoginUtils.getUser().getActualUserId());
        return CommonResultVo.SUCCESS();
    }
}