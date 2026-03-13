package com.lj.iot.api.hotel.web.auth;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.lj.iot.api.hotel.aop.CustomPermissions;
import com.lj.iot.biz.hotel.dto.IdDto;
import com.lj.iot.biz.hotel.dto.NoticePageDto;
import com.lj.iot.biz.hotel.vo.NoticeVo;
import com.lj.iot.biz.db.smart.entity.Notice;
import com.lj.iot.biz.db.smart.service.INoticeService;
import com.lj.iot.biz.service.BizNoticeService;
import com.lj.iot.common.base.dto.UserDto;
import com.lj.iot.common.base.vo.CommonResultVo;
import javax.annotation.Resource;

import com.lj.iot.common.sso.util.LoginUtils;
import io.swagger.annotations.Api;
import org.springframework.web.bind.annotation.*;

import javax.validation.Valid;

/**
 * 消息
 */
@RestController
@RequestMapping("api/auth/notice")
@Api(tags = "系统通知相关接口")
public class NoticeController {

    @Resource
    private INoticeService noticeService;

    @Resource
    private BizNoticeService bizNoticeService;

    /**
     * 分页
     */
    @GetMapping("page")
    @CustomPermissions("notice:page")
    public CommonResultVo<NoticeVo<Notice>> page(@Valid NoticePageDto dto) {
        System.out.println("homeId:"+dto.getHomeId());
        IPage<Notice> page = noticeService.customPage(dto, LoginUtils.getUser().getHotelId()
                , LoginUtils.getUser().getActualUserId());

        long unHandle = noticeService.unHandle(dto, LoginUtils.getUser().getHotelId()
                , LoginUtils.getUser().getActualUserId());

        return CommonResultVo.SUCCESS(NoticeVo.<Notice>builder()
                .unHandle(unHandle)
                .page(page)
                .build());
    }

    /**
     * 处理
     */
    @PostMapping("handle")
    @CustomPermissions("notice:handle")
    public CommonResultVo<String> handle(@RequestBody @Valid IdDto dto) {
        bizNoticeService.handle(dto, LoginUtils.getUser().getActualUserId());
        return CommonResultVo.SUCCESS();
    }
}