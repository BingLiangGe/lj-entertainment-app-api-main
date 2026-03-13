package com.lj.iot.api.hotel.web.auth;

import com.lj.iot.api.hotel.aop.CustomPermissions;
import com.lj.iot.biz.hotel.dto.FloorIdDto;
import com.lj.iot.biz.hotel.dto.HotelFloorAddDto;
import com.lj.iot.biz.hotel.dto.HotelFloorEditDto;
import com.lj.iot.biz.hotel.vo.FloorVo;
import com.lj.iot.biz.db.smart.entity.HotelFloor;
import com.lj.iot.biz.service.BizHotelFloorService;
import com.lj.iot.common.base.dto.UserDto;
import com.lj.iot.common.base.vo.CommonResultVo;
import javax.annotation.Resource;

import com.lj.iot.common.sso.util.LoginUtils;
import io.swagger.annotations.Api;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;
import java.util.List;
import java.util.Map;

/**
 * 楼层
 */
@RestController
@RequestMapping("api/auth/hotel_floor")
@Api(tags = "楼层相关接口")
public class HotelFloorController {

    @Resource
    private BizHotelFloorService bizHotelFloorService;

    /**
     * 新增楼层
     */
    @CustomPermissions("hotel_floor:add")
    @PostMapping("add")
    public CommonResultVo<HotelFloor> add(@RequestBody @Valid HotelFloorAddDto dto) {
        return CommonResultVo.SUCCESS(bizHotelFloorService.add(dto,
                LoginUtils.getUser().getHotelId(),
                LoginUtils.getUser().getActualUserId()));
    }

    /**
     * 编辑
     */
    @CustomPermissions("hotel_floor:edit")
    @PostMapping("edit")
    public CommonResultVo<HotelFloor> edit(@RequestBody @Valid HotelFloorEditDto dto) {
        return CommonResultVo.SUCCESS(bizHotelFloorService.edit(dto,
                LoginUtils.getUser().getHotelId(),
                LoginUtils.getUser().getActualUserId()));
    }


    /**
     * 删除
     */
    @CustomPermissions("hotel_floor:delete")
    @PostMapping("delete")
    public CommonResultVo<String> delete(@RequestBody @Valid FloorIdDto dto) {
        bizHotelFloorService.delete(dto, LoginUtils.getUser().getHotelId(), LoginUtils.getUser().getActualUserId());
        return CommonResultVo.SUCCESS();
    }

    /**
     * nav
     */
    @CustomPermissions("hotel_floor:nav")
    @PostMapping("nav")
    public CommonResultVo<List<FloorVo>> nav() {
        return CommonResultVo.SUCCESS(bizHotelFloorService
                .listFloorHomeVo(LoginUtils.getUser().getHotelId(),
                        LoginUtils.getUser().getActualUserId()));
    }



    /**
     * 查询楼梯
     * @return
     */
    @GetMapping("find_hotel_floor")
    public CommonResultVo<List<HotelFloor>> findHotelFloor() {
        return CommonResultVo.SUCCESS(bizHotelFloorService.listFloor(LoginUtils.getUser().getHotelId(),LoginUtils.getUser().getActualUserId()));
    }

    /**
     * 根据楼层ID查询房间
     * @return
     */
    @GetMapping("find_hotel_floor_room")
    public CommonResultVo<List<Map>> findHotelFloorRoom(@Valid FloorIdDto dto) {
        return CommonResultVo.SUCCESS(bizHotelFloorService.findFloorRoom(dto.getFloorId(),LoginUtils.getUser().getActualUserId()));
    }
}
