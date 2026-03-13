package com.lj.iot.biz.service;

import com.lj.iot.common.base.dto.ThingModel;
import com.lj.iot.feign.device.dto.IrModelDto;

public interface BizIrDataService {

    String getIrData(String productType, IrModelDto irModel, ThingModel thingModel, Integer keyIndex);

    String getDataIndex(String productType, IrModelDto irModel, ThingModel thingModel, Integer keyIndex);

    String syncData(String fileId, String dataIndex);
}
