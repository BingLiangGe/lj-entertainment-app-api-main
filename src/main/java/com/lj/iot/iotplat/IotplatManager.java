package com.lj.iot.iotplat;

import com.lj.iot.common.base.dto.PagingDto;
import com.lj.iot.common.base.enums.AppPlatEnum;
import com.lj.iot.common.base.exception.CommonException;
import com.lj.iot.common.base.vo.CommonResultVo;
import com.lj.iot.feign.device.*;
import com.lj.iot.feign.device.dto.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.util.List;

/**
 * @author ykl
 * @since 2024/3/4
 */
@Service
public class IotplatManager {

    @Resource
    private DeviceApiFeignClient deviceApiFeignClient;

    @Resource
    private ProductApiFeignClient productApiFeignClient;

    @Resource
    private JDataApiFeignClient jDataApiFeignClient;

    @Resource
    private IrModelApiFeignClient irModelApiFeignClient;
    @Resource
    private RfModelApiFeignClient rfModelApiFeignClient;
    @Resource
    private BrandApiFeignClient brandApiFeignClient;

    public DeviceDto deviceInfo(String id) {
        CommonResultVo<DeviceDto> ret = deviceApiFeignClient.deviceInfo(AppPlatEnum.ENTERTAINMENT_APP_ID.getCode(), id);
        if (ret.getCode() != 0 || ret.getData() == null) {
            throw CommonException.FAILURE("从设备获取设备信息失败! id=" + id);
        }
        return ret.getData();
    }

    public DeviceDto findBySecret(String secret) {
        CommonResultVo<DeviceDto> ret = deviceApiFeignClient.findBySecret(AppPlatEnum.ENTERTAINMENT_APP_ID.getCode(), secret);
        if (ret.getCode() != 0 || ret.getData() == null) {
            throw CommonException.FAILURE("从设备获取设备信息失败! secret=" + secret);
        }
        return ret.getData();
    }

    public ProductDto productInfo(String id) {
        CommonResultVo<ProductDto> ret = productApiFeignClient.productInfo(ProductDto.builder()
                .productId(id)
                .build());
        if (ret.getCode() != 0 || ret.getData() == null) {
            throw CommonException.FAILURE("从设备获取设备信息失败! id=" + id);
        }
        return ret.getData();
    }

    public PagingDto<JDatDto> page(Integer pageNum, Integer pageSize, String keyword) {
        CommonResultVo<PagingDto<JDatDto>> ret = jDataApiFeignClient.pageByTags(pageNum, pageSize, keyword);
        if (ret.getCode() != 0 || ret.getData() == null) {
            throw CommonException.FAILURE("获取红外码列表失败!");
        }
        return ret.getData();
    }

    public JDatDto getByTags(String tag) {
        CommonResultVo<JDatDto> ret = jDataApiFeignClient.getByTags(tag);
        if (ret.getCode() != 0 || ret.getData() == null) {
            throw CommonException.FAILURE("获取红外码失败 ! tag=" + tag);
        }
        return ret.getData();
    }

    public List<JDatDto> getByTagList(String tags) {
        CommonResultVo<List<JDatDto>> ret = jDataApiFeignClient.getByTagList(tags);
        if (ret.getCode() != 0 || ret.getData() == null) {
            throw CommonException.FAILURE("获取红外码失败 ! tags=" + tags);
        }
        return ret.getData();
    }

    public List<IrDataDto> irDataList(String fileId) {
        CommonResultVo<List<IrDataDto>> ret = jDataApiFeignClient.irDataList(fileId);
        if (ret.getCode() != 0 || ret.getData() == null) {
            throw CommonException.FAILURE("获取红外码列表失败 ! fileId=" + fileId);
        }
        return ret.getData();
    }

    public IrModelDto infoIrModel(Long modelId){
        CommonResultVo<IrModelDto> ret = irModelApiFeignClient.irModelInfo(IrModelDto.builder()
                .id(modelId)
                .build());
        if (ret.getCode() != 0 || ret.getData() == null) {
            throw CommonException.FAILURE("infoIrModel失败 ! modelId=" + modelId);
        }
        return ret.getData();
    }

    public RfModelDto infoRfModel(Long modelId){
        CommonResultVo<RfModelDto> ret = rfModelApiFeignClient.rfModelInfo(RfModelDto.builder()
                .appId(AppPlatEnum.ENTERTAINMENT_APP_ID.getCode())
                .id(modelId)
                .build());
        if (ret.getCode() != 0 || ret.getData() == null) {
            throw CommonException.FAILURE("infoRfModel失败 ! modelId=" + modelId);
        }
        return ret.getData();
    }

    public BrandDto brandInfo(Long brandId){
        CommonResultVo<BrandDto> ret = brandApiFeignClient.brandInfo(brandId);
        if (ret.getCode() != 0 || ret.getData() == null) {
            throw CommonException.FAILURE("brandInfo失败 ! brandId=" + brandId);
        }
        return ret.getData();
    }
}