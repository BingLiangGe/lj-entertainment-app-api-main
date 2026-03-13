package com.lj.iot.api.hotel.web.auth;

import cn.hutool.core.collection.CollectionUtil;
import com.lj.iot.biz.hotel.dto.ProductIdDto;
import com.lj.iot.biz.hotel.vo.ProductListItemVo;
import com.lj.iot.biz.hotel.vo.ProductListVo;
import com.lj.iot.common.base.enums.AppPlatEnum;
import com.lj.iot.common.base.vo.CommonResultVo;
import com.lj.iot.feign.device.ProductApiFeignClient;
import com.lj.iot.feign.device.dto.ProductDto;
import com.lj.iot.iotplat.IotplatManager;
import io.swagger.annotations.Api;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 产品管理
 */
@RestController
@RequestMapping("api/auth/product")
@Api(tags = "产品管理相关接口")
public class ProductController {

    @Resource
    private IotplatManager iotplatManager;
    @Resource
    private ProductApiFeignClient productApiFeignClient;

    /**
     * 列表
     *
     * @return
     */
    @GetMapping("list")
    public CommonResultVo<List<ProductListVo>> list() {
        CommonResultVo<Map<String, List<ProductDto>>> listRet = productApiFeignClient.productListMap(AppPlatEnum.ENTERTAINMENT_APP_ID.getCode());
        if (CollectionUtil.isEmpty(listRet.getData())) {
            return CommonResultVo.SUCCESS(new ArrayList<>());
        }
        List<ProductListVo> retList = new ArrayList<>();
        for (String type : listRet.getData().keySet()) {
            List<ProductDto> productList = listRet.getData().get(type);
            if (CollectionUtil.isEmpty(productList)) {
                retList.add(ProductListVo.builder()
                        .type(type)
                        .data(new ArrayList<>())
                        .build());
            } else {
                retList.add(ProductListVo.builder()
                        .type(type)
                        .data(productList.stream().map(x -> {
                            return ProductListItemVo.builder()
                                    .productId(x.getProductId())
                                    .productName(x.getProductName())
                                    .productType(x.getProductType())
                                    .controlProductId(x.getControlProductId())
                                    .signalType(x.getSignalType())
                                    .relationDeviceTypeId(x.getRelationDeviceTypeId())
                                    .imagesUrl(x.getImagesUrl())
                                    .build();
                        }).collect(Collectors.toList()))
                        .build());
            }
        }
        return CommonResultVo.SUCCESS(retList);
    }

    /**
     * 详情
     *
     * @return
     */
    @GetMapping("info")
    public CommonResultVo<ProductDto> info(ProductIdDto dto) {
        return CommonResultVo.SUCCESS(iotplatManager.productInfo(dto.getProductId()));
    }
}