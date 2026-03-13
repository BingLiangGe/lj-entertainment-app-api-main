package com.lj.iot.api.hotel.web.auth;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.lj.iot.common.base.dto.PagingDto;
import com.lj.iot.common.base.enums.AppPlatEnum;
import com.lj.iot.common.base.vo.CommonResultVo;
import com.lj.iot.feign.device.IrModelApiFeignClient;
import com.lj.iot.feign.device.JDataApiFeignClient;
import com.lj.iot.feign.device.dto.IrModelDto;
import com.lj.iot.feign.device.dto.JDatDto;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import io.swagger.annotations.ApiParam;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.validation.Valid;
import java.util.List;

/**
 * 红外模型
 *
 * @author xm
 * @since 2022-07-23
 */
@RestController
@RequestMapping("/api/auth/ir_model")
@Api(tags = "红外模型相关接口")
public class IrModelController {

    @Resource
    private IrModelApiFeignClient irModelApiFeignClient;

    @Resource
    private JDataApiFeignClient jDataApiFeignClient;

    /**
     * 查询红外设备型号列表
     *
     * @param dto
     * @return
     */
    @GetMapping("list")
    public CommonResultVo<List<IrModelDto>> list(@Valid IrModelDto dto) {
        return irModelApiFeignClient.irModelList(AppPlatEnum.ENTERTAINMENT_APP_ID.getCode(), IrModelDto.builder()
                .deviceTypeId(dto.getDeviceTypeId())
                .brandId(dto.getBrandId())
                .build());
    }

    /**
     * 根据红外码组id查对应码
     *
     * @param kfid
     * @return
     */
    @ApiOperation("根据红外码组id查对应码")
    @RequestMapping("getIrDatalist")
    public CommonResultVo<PagingDto<JDatDto>> list(@ApiParam("IPage") IPage page, @ApiParam("kfid") @RequestParam("kfid") String kfid) {
        return jDataApiFeignClient.pageByTags(Integer.parseInt(String.valueOf(page.getCurrent())), Integer.parseInt(String.valueOf(page.getPages())), kfid);
    }
}