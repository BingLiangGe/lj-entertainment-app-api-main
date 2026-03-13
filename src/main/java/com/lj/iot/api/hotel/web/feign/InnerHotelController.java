package com.lj.iot.api.hotel.web.feign;

import com.lj.iot.biz.service.BizUserDeviceService;
import com.lj.iot.common.base.enums.AppPlatEnum;
import com.lj.iot.common.base.vo.CommonResultVo;
import com.lj.iot.common.redis.service.ICacheService;
import com.lj.iot.feign.hotel.HotelApiFeignClient;
import com.lj.iot.feign.hotel.dto.LockMasterDeviceDto;
import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.RestController;

import javax.annotation.Resource;
import javax.validation.Valid;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.TimeUnit;

/**
 * 内部接口，控制硬件使用
 */
@Slf4j
@RestController
public class InnerHotelController implements HotelApiFeignClient {
    @Resource
    private BizUserDeviceService bizUserDeviceService;

    @Resource(name = "asyncDelayServiceExecutor")
    private ScheduledThreadPoolExecutor scheduledThreadPoolExecutor;

    @Resource
    private ICacheService cacheService;

    private static final String SUCCESS = "success";

 /*   @Override
    public CommonResultVo<String> sendData(@Valid SendDataDto dto) {

        long needSleepTimeMs = getNeedSleepTimeMs(dto.getDeviceId(),"sendData",1);
        if( needSleepTimeMs <=0){
            log.info("sendData call {}",dto);
            bizUserDeviceService.sendData(dto, OperationEnum.APP_C);
            cacheService.addSeconds(getCacheKey(dto.getDeviceId(),"sendData"),System.currentTimeMillis(),1);
        }else{
            scheduledThreadPoolExecutor.schedule(()->{
                log.info("sendData call {}",dto);
                bizUserDeviceService.sendData(dto, OperationEnum.APP_C);
                cacheService.addSeconds(getCacheKey(dto.getDeviceId(),"sendData"),System.currentTimeMillis(),1);
            },needSleepTimeMs, TimeUnit.MILLISECONDS);
        }

        return CommonResultVo.SUCCESS(SUCCESS);
    }

    @Override
    public CommonResultVo<String> sendVoice(@Valid SendVoiceDto dto) {
        long needSleepTimeMs = getNeedSleepTimeMs(dto.getMasterDeviceId(),"sendVoice",10);
        if( needSleepTimeMs <=0){
            log.info("sendVoice call {}",dto);
            bizUserDeviceService.sendVoice(dto);
            cacheService.addSeconds(getCacheKey(dto.getMasterDeviceId(),"sendVoice"),System.currentTimeMillis(),10);
        }else{
            scheduledThreadPoolExecutor.schedule(()->{
                log.info("sendVoice call {}",dto);
                bizUserDeviceService.sendVoice(dto);
                cacheService.addSeconds(getCacheKey(dto.getMasterDeviceId(),"sendVoice"),System.currentTimeMillis(),10);
            },needSleepTimeMs, TimeUnit.MILLISECONDS);
        }
        return CommonResultVo.SUCCESS(SUCCESS);
    }*/

    @Override
    public CommonResultVo<String> sendData(com.lj.iot.common.base.dto.@Valid SendDataDto dto) {
        return null;
    }

    @Override
    public CommonResultVo<String> sendVoice(com.lj.iot.common.base.dto.@Valid SendVoiceDto dto) {
        return null;
    }

    @Override
    public CommonResultVo<String> lockMasterDevice(@Valid LockMasterDeviceDto dto) {
        long needSleepTimeMs = getNeedSleepTimeMs(String.valueOf(dto.getHomeId()), "lockMasterDevice", 1);
        if (needSleepTimeMs <= 0) {
            log.info("lockMasterDevice call {}", dto);
            bizUserDeviceService.lockMasterDevice(dto);
            cacheService.addSeconds(getCacheKey(String.valueOf(dto.getHomeId()), "lockMasterDevice"), System.currentTimeMillis(), 1);
        } else {
            scheduledThreadPoolExecutor.schedule(() -> {
                log.info("lockMasterDevice call {}", dto);
                bizUserDeviceService.lockMasterDevice(dto);
                cacheService.addSeconds(getCacheKey(String.valueOf(dto.getHomeId()), "lockMasterDevice"), System.currentTimeMillis(), 1);
            }, needSleepTimeMs, TimeUnit.MILLISECONDS);
        }
        return CommonResultVo.SUCCESS(SUCCESS);
    }

    private String getCacheKey(String deviceId, String action) {
        return String.format("%s:%s:%s", AppPlatEnum.ENTERTAINMENT_APP_ID.getCode(), action, deviceId);
    }

    //计算需要休眠的时间,单位ms
    private long getNeedSleepTimeMs(String deviceId, String action, long timeoutSecond) {

        Long lastControlTime = cacheService.get(getCacheKey(deviceId, action));
        if (lastControlTime == null) {
            //已超出redis缓存时间，说明当前可以直接发起控制请求
            return 0;
        }
        //redis缓存还有，但是间隔超出了超时间隔要求，一般不会出现这种情形,如果出现，说明redis还没来得及清除掉这个缓存key
        if (System.currentTimeMillis() - lastControlTime > timeoutSecond * 1000) {
            return 0;
        }

        return timeoutSecond * 1000 - (System.currentTimeMillis() - lastControlTime);
    }
}