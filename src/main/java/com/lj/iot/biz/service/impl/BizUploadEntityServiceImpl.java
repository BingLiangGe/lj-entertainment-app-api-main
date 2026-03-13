package com.lj.iot.biz.service.impl;

import com.alibaba.fastjson.JSON;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.lj.iot.api.hotel.config.LjIntelligenceProperties;
import com.lj.iot.biz.db.smart.entity.*;
import com.lj.iot.biz.db.smart.service.*;
import com.lj.iot.biz.hotel.enums.DynamicEntitiesNameEnum;
import com.lj.iot.biz.service.BizUploadEntityService;
import com.lj.iot.biz.service.aiui.dto.UploadEntityDto;
import com.lj.iot.biz.service.aiui.dto.UploadEntityItemDto;
import com.lj.iot.biz.service.enums.DeviceEntityTypeEnum;
import com.lj.iot.common.util.OkHttpUtils;
import com.lj.iot.feign.device.ProductApiFeignClient;
import com.lj.iot.feign.device.dto.ProductTypeDto;
import com.lj.iot.util.NumberUtil;
import jodd.util.StringUtil;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.compress.utils.Lists;
import org.apache.commons.lang3.StringUtils;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import javax.annotation.Resource;
import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
public class BizUploadEntityServiceImpl implements BizUploadEntityService {
    @Resource
    IUserDeviceService userDeviceService;

    @Resource
    IHomeRoomService homeRoomService;

    @Resource
    private IUserDeviceModeService userDeviceModeService;

    @Resource
    private ISceneService sceneService;

    @Resource
    private IUserGoodsService userGoodsService;

    @Resource
    private IEntityAliasService entityAliasService;
    @Resource
    private ProductApiFeignClient productApiFeignClient;

    @Resource
    private LjIntelligenceProperties ljIntelligenceProperties;

    private Integer limit = 3;

    @Async
    @Override
    public void uploadEntityUserLevel(String userId, DynamicEntitiesNameEnum nameEnum) {

        if (nameEnum == DynamicEntitiesNameEnum.DeviceName) {
            deviceNameUpdateByProductType(userId);
        }

        List<UploadEntityItemDto> UploadEntityItemList = getUploadEntity(userId, nameEnum);

        this.uploadCustomLevel(UploadEntityDto.builder().entityList(UploadEntityItemList).dynamicEntitiesName(nameEnum.getCode()).userId(userId).build());
    }

    public Boolean uploadCustomLevel(UploadEntityDto uploadEntityDto, Integer countTry) {
        if (countTry > limit) {
            return false;
        }

        try {
            //修改实体传输的post方法，之前问号后面接的方式会出现header过长的问题
            String result = OkHttpUtils.postJson(ljIntelligenceProperties.getLjSpeechUrl(), JSON.toJSONString(uploadEntityDto));
            log.info("BizUploadEntityService.uploadCustomLevel:{}，接口返回result：{}", JSON.toJSONString(uploadEntityDto), result);
        } catch (Exception e) {
            log.error("BizUploadEntityService.uploadCustomLevel", e);
            log.error("BizUploadEntityService.uploadCustomLevel:{}", JSON.toJSONString(uploadEntityDto));
        }
        return false;
    }

    private static String httpPost(String url, Map<String, String> header, String body) {
        String result = "";
        BufferedReader in = null;
        OutputStreamWriter out = null;
        try {
            URL realUrl = new URL(url);
            HttpURLConnection connection = (HttpURLConnection) realUrl.openConnection();
            for (String key : header.keySet()) {
                connection.setRequestProperty(key, header.get(key));
            }
            connection.setRequestMethod("POST");
            connection.setDoOutput(true);
            connection.setDoInput(true);
            connection.setRequestProperty("Content-Type","application/json");

            //connection.setConnectTimeout(20000);
            //connection.setReadTimeout(20000);
            try {
                out = new OutputStreamWriter(connection.getOutputStream());
                out.write(body);
                out.flush();
                out.close();
            } catch (Exception e) {
                e.printStackTrace();
            }

            try {
                in = new BufferedReader(new InputStreamReader(connection.getInputStream()));
                String line;
                while ((line = in.readLine()) != null) {
                    result += line;
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return result;
    }

    private Boolean uploadCustomLevel(UploadEntityDto uploadEntityDto) {
        // 四个朋友不进行上传操作
        if ("20230505113219706830568884580352".equals(uploadEntityDto.getUserId())) {
            return false;
        }

        // 设备别名上传
        if ("dn".equals(uploadEntityDto.getDynamicEntitiesName())) {
            DeviceEntityTypeEnum titles[] = DeviceEntityTypeEnum.values();

            Map<String, String> paramMap = new HashMap<>();

            for (UploadEntityItemDto itemDto : uploadEntityDto.getEntityList()) {
                if (StringUtil.isBlank(itemDto.getAlias())) {
                    continue;
                }

                boolean flag = false;
                for (DeviceEntityTypeEnum title : titles) {
                    if (title.getCode().equals(itemDto.getProductType())) {
                        flag = true;
                        if (paramMap.get(title.getName()) == null) {
                            paramMap.put(title.getName(), itemDto.getAlias() + "|");
                        } else {
                            paramMap.put(title.getName(), paramMap.get(title.getName()) + itemDto.getAlias() + "|");
                        }
                    }
                }

                if (!flag) {
                    String newAlias = NumberUtil.outputArabNumberString(itemDto.getAlias());
                    if (!newAlias.equals(itemDto.getAlias())) {
                        paramMap.put(itemDto.getName(), newAlias + "|");
                    }
                    paramMap.put(itemDto.getName(), itemDto.getAlias());
                }
            }

            List<UploadEntityItemDto> entityList = Lists.newArrayList();

            for (String key : paramMap.keySet()) {
                String value = paramMap.get(key);

                if (value.contains("|")) {
                    value = weightlessnessReduction(value);
                    value = value.substring(0, value.length() - 1);
                }
                entityList.add(UploadEntityItemDto.builder().name(key).alias(value).build());
            }
            uploadEntityDto.setEntityList(entityList);
        }
        return uploadCustomLevel(uploadEntityDto, 1);
    }

    private String weightlessnessReduction(String values) {
        String newValue = "";
        List<String> newItems = Arrays.asList(values.split("\\|"));
        newItems = newItems.stream().distinct().collect(Collectors.toList());

        for (String value : newItems
        ) {
            String newAlias = NumberUtil.outputArabNumberString(value);

            if (!newAlias.equals(value)) {
                newValue += newAlias + "|";
            }
            newValue += value + "|";
        }
        return newValue;
    }

    @Override
    public void uploadDeviceNameUserLevel(String userId, Set<String> productTypeSet) {
        DynamicEntitiesNameEnum nameEnum = DynamicEntitiesNameEnum.DeviceName;

        deviceNameUpdateByProductType(userId, productTypeSet);

        List<UploadEntityItemDto> UploadEntityItemList = getUploadEntity(userId, nameEnum);
        this.uploadCustomLevel(UploadEntityDto.builder().entityList(UploadEntityItemList).dynamicEntitiesName(nameEnum.getCode()).userId(userId).build());
    }

    @Override
    public void uploadEntityAppLevel(DynamicEntitiesNameEnum nameEnum) {
        uploadEntityAppLevel(nameEnum, null);
    }

    @Override
    public void uploadEntityAppLevel(DynamicEntitiesNameEnum nameEnum, String type) {
        if (nameEnum == DynamicEntitiesNameEnum.RoomName) {
            List<EntityAlias> aliasList = entityAliasService.list(new QueryWrapper<>(EntityAlias.builder()
                    .attrType("room")
                    .build()));

            List<UploadEntityItemDto> uploadEntityItemDtoList = new ArrayList<>();
            for (EntityAlias entityAlias : aliasList) {
                uploadEntityItemDtoList.add(UploadEntityItemDto.builder()
                        .name(entityAlias.getEntityName())
                        .alias(entityAlias.getEntityName())
                        .build());
            }
            if (uploadEntityItemDtoList.size() != 0) {
                this.uploadAppLevel(UploadEntityDto.builder().entityList(uploadEntityItemDtoList)
                        .dynamicEntitiesName(nameEnum.getCode()).build(),1);
            }
        }
        if (nameEnum == DynamicEntitiesNameEnum.DeviceName) {

            List<ProductTypeDto> oneProductTypeList = productApiFeignClient.productTypes(ProductTypeDto.builder()
                    .parentId(0L).build()).getData();

            List<UploadEntityItemDto> uploadEntityItemDtoList = new ArrayList<>();
            for (ProductTypeDto productType : oneProductTypeList) {
                List<EntityAlias> aliasList = entityAliasService.list(new QueryWrapper<>(EntityAlias.builder()
                                .attrType("device")
                                .deviceType(productType.getProductType())
                                .build())).stream().sorted((a, b) -> b.getEntityName().length() - a.getEntityName().length())
                        .collect(Collectors.toList());
                StringBuilder alias = new StringBuilder();

                Set<String> stringSet = new HashSet<>();
                for (EntityAlias entityAlias : aliasList) {
                    if (!stringSet.contains(entityAlias.getEntityName())) {
                        stringSet.add(entityAlias.getEntityName());
                        alias.append("|").append(entityAlias.getEntityName());
                    }
                }
                if (!stringSet.contains(productType.getProductTypeName())) {
                    alias.append("|").append(productType.getProductTypeName());
                }

                String aliasStr = alias.toString().substring(1);
                uploadEntityItemDtoList.add(UploadEntityItemDto.builder()
                        .name(productType.getProductType())
                        .alias(aliasStr)
                        .build());

                //修改的具体类型更新
                List<UploadEntityItemDto> sub = new ArrayList<>();
                sub.add(UploadEntityItemDto.builder()
                        .name(productType.getProductType())
                        .alias(aliasStr)
                        .build());
                this.uploadAppLevel(UploadEntityDto.builder().entityList(sub)
                        .dynamicEntitiesName(productType.getProductType() + "_" + DynamicEntitiesNameEnum.DeviceName.getCode())
                        .build(),1);
            }

            //设备集合更新
            if (uploadEntityItemDtoList.size() != 0) {
                this.uploadAppLevel(UploadEntityDto.builder().entityList(uploadEntityItemDtoList)
                        .dynamicEntitiesName(nameEnum.getCode()).build(), 1);
            }
        }
    }

    private Boolean uploadAppLevel(UploadEntityDto uploadEntityDto, Integer countTry) {
        if (countTry > limit) {
            return false;
        }
        try {
            //修改实体传输的post方法，之前问号后面接的方式会出现header过长的问题
            String result = OkHttpUtils.postJson(ljIntelligenceProperties.getLjSpeechUrl(), JSON.toJSONString(uploadEntityDto));
            log.info("BizUploadEntityServiceImpl.uploadAppLevel:{}，{}", JSON.toJSONString(uploadEntityDto), result);
        } catch (Exception e) {
            log.error("BizUploadEntityServiceImpl.uploadAppLevel:{}", JSON.toJSONString(uploadEntityDto));
        }
        return false;
    }

    /**
     * 用户级别场景语料数据
     *
     * @return
     */
    List<UploadEntityItemDto> getUploadEntityOfSceneCorpus(String userId) {
        List<Scene> sceneList = sceneService.list(new QueryWrapper<>(Scene.builder()
                .userId(userId)
                .build()));

        Set<String> stringSet = new HashSet<>();
        for (Scene scene : sceneList) {
            stringSet.addAll(List.of(scene.getCommand().split(",")));
        }
        List<UploadEntityItemDto> uploadEntityItemDtoList = new ArrayList<>();
        for (String s : stringSet) {
            uploadEntityItemDtoList.add(UploadEntityItemDto.builder()
                    .name(s)
/*                    .alias(s)*/
                    .build());
        }
        return uploadEntityItemDtoList;
    }

    /**
     * 获取用户级别设备自定义
     *
     * @param userId
     * @return
     */
    List<UploadEntityItemDto> getUploadEntityOfDeviceName(String userId) {

        List<UserDevice> userDeviceList = userDeviceService.list(new QueryWrapper<>(UserDevice.builder()
                .userId(userId)
                .build()));
        List<UploadEntityItemDto> uploadEntityItemDtoList = new ArrayList<>();
        for (UserDevice userDevice : userDeviceList) {

            if (userDevice.getProductType().contains("switch") || userDevice.getProductType().contains("872")) {
                continue;
            }

            uploadEntityItemDtoList.add(UploadEntityItemDto.builder()
                    .name(userDevice.getDeviceName())
                    .alias(userDevice.getCustomName())
                    .productType(userDevice.getTopProductType())
                    .build());
        }
        return uploadEntityItemDtoList;
    }

    /**
     * 用户级别房间名
     *
     * @param userId
     * @return
     */
    List<UploadEntityItemDto> getUploadEntityOfRoomName(String userId) {

        List<HomeRoom> homeRoomList = homeRoomService.list(new QueryWrapper<>(HomeRoom.builder()
                .userId(userId)
                .build()));
        Set<String> stringSet = new HashSet<>();
        for (HomeRoom homeRoom : homeRoomList) {
            stringSet.add(homeRoom.getRoomName());
        }
        List<UploadEntityItemDto> uploadEntityItemDtoList = new ArrayList<>();
        for (String s : stringSet) {
            uploadEntityItemDtoList.add(UploadEntityItemDto.builder()
                    .name(s)
                    .alias(s)
                    .build());
        }
        return uploadEntityItemDtoList;
    }

    /**
     * 用户级别模式名称
     *
     * @param userId
     * @return
     */
    List<UploadEntityItemDto> getUploadEntityOfModel(String userId) {

        List<UserDeviceMode> userDeviceModeList = userDeviceModeService.list(new QueryWrapper<>(UserDeviceMode.builder()
                .userId(userId)
                .build()));

        Set<String> stringSet = new HashSet<>();
        for (UserDeviceMode userDeviceMode : userDeviceModeList) {
            stringSet.add(userDeviceMode.getModeName());
        }
        List<UploadEntityItemDto> uploadEntityItemDtoList = new ArrayList<>();
        for (String s : stringSet) {
            uploadEntityItemDtoList.add(UploadEntityItemDto.builder()
                    .name(s)
                    .alias(s)
                    .build());
        }
        return uploadEntityItemDtoList;
    }

    /**
     * 用户级别商品名称
     *
     * @param userId
     * @return
     */
    List<UploadEntityItemDto> getUploadEntityOfGoods(String userId) {

        List<UserGoods> list = userGoodsService.list(new QueryWrapper<>(UserGoods.builder()
                .userId(userId)
                .build()));

        List<UploadEntityItemDto> uploadEntityItemDtoList = new ArrayList<>();

        for (UserGoods item : list) {
            uploadEntityItemDtoList.add(UploadEntityItemDto.builder()
                    .name(item.getId() + "")
                    .alias(StringUtils.isBlank(item.getGoodsAlias()) ? item.getGoodsName() : item.getGoodsName() + "|" + item.getGoodsAlias())
                    .build());
        }
        return uploadEntityItemDtoList;
    }

    /**
     * 根据不同实体种类获取对应实体数据集合
     *
     * @param userId
     * @param nameEnum
     * @return
     */
    private List<UploadEntityItemDto> getUploadEntity(String userId, DynamicEntitiesNameEnum nameEnum) {
        switch (nameEnum) {
            case SceneCorpus:
                return getUploadEntityOfSceneCorpus(userId);
            case DeviceName:
                return getUploadEntityOfDeviceName(userId);
            case RoomName:
                return getUploadEntityOfRoomName(userId);
            case Model:
                return getUploadEntityOfModel(userId);
            case Goods:
                return getUploadEntityOfGoods(userId);
            default:
                return null;
        }
    }

    /**
     * 用户级产品名称
     *
     * @param userId
     */
    private void deviceNameUpdateByProductType(String userId) {

        //根据一级产品类型分类型
        List<ProductTypeDto> oneProductTypeList = productApiFeignClient.productTypes(ProductTypeDto.builder()
                .parentId(0L).build()).getData();

        for (ProductTypeDto oneProductType : oneProductTypeList) {
            //获取对应的子类
            List<String> subProductTypeList = productApiFeignClient.subTypeList(oneProductType.getProductTypeRay() + oneProductType.getId() + "|").getData();
            subProductTypeList.add(oneProductType.getProductType());

            List<UserDevice> userDevices = userDeviceService.listByUserIdAndProductTypes(userId, subProductTypeList);
            if (userDevices.size() != 0) {
                Set<String> stringSet = new HashSet<>();
                for (UserDevice userDevice : userDevices) {
                    stringSet.add(userDevice.getDeviceName());
                    stringSet.add(userDevice.getCustomName());
                }
                List<UploadEntityItemDto> uploadEntityItemList = new ArrayList<>();
                for (String s : stringSet) {
                    uploadEntityItemList.add(UploadEntityItemDto.builder()
                            .name(s)
                            .alias(s)
                            .build());
                }

                this.uploadCustomLevel(UploadEntityDto.builder().entityList(uploadEntityItemList)
                        .dynamicEntitiesName(oneProductType.getProductType() + "_" + DynamicEntitiesNameEnum.DeviceName.getCode())
                        .userId(userId).build());
            }
        }
    }

    /**
     * 用户级产品名称
     *
     * @param userId
     */
    private void deviceNameUpdateByProductType(String userId, Set<String> productTypeSet) {

        //根据一级产品类型分类型
        List<ProductTypeDto> oneProductTypeList = productApiFeignClient.productTypes(ProductTypeDto.builder()
                .parentId(0L).build()).getData();

        for (ProductTypeDto oneProductType : oneProductTypeList) {

            if (!productTypeSet.contains(oneProductType.getProductType())) {
                continue;
            }

            //获取对应的子类
            List<String> subProductTypeList = productApiFeignClient.subTypeList(oneProductType.getProductTypeRay() + oneProductType.getId() + "|").getData();
            subProductTypeList.add(oneProductType.getProductType());

            List<UserDevice> userDevices = userDeviceService.listByUserIdAndProductTypes(userId, subProductTypeList);
            if (userDevices.size() != 0) {
                Set<String> stringSet = new HashSet<>();
                for (UserDevice userDevice : userDevices) {
                    stringSet.add(userDevice.getDeviceName());
                    stringSet.add(userDevice.getCustomName());
                }
                List<UploadEntityItemDto> uploadEntityItemList = new ArrayList<>();
                for (String s : stringSet) {
                    uploadEntityItemList.add(UploadEntityItemDto.builder()
                            .name(s)
                            .alias(s)
                            .build());
                }

                this.uploadCustomLevel(UploadEntityDto.builder().entityList(uploadEntityItemList)
                        .dynamicEntitiesName(oneProductType.getProductType() + "_" + DynamicEntitiesNameEnum.DeviceName.getCode())
                        .userId(userId).build());
            }
        }
    }
}
