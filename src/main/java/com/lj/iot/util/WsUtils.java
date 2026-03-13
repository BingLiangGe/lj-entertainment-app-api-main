package com.lj.iot.util;

import cn.hutool.extra.spring.SpringUtil;
import com.lj.iot.biz.service.BizHomeUserService;
import com.lj.iot.common.base.enums.AppPlatEnum;
import com.lj.iot.fegin.websocket.WsFeignClient;
import com.lj.iot.fegin.websocket.dto.WsResultVo;

import java.util.Collections;

/**
 * @author Administrator
 */
public class WsUtils {

    /**
     * 发送ws成功消息
     * @param topic
     * @param homeId
     * @param data
     */
    public static void publishAllMemberByHomeId(String topic, Long homeId, Object data){
        WsFeignClient wsFeignClient = SpringUtil.getBean(WsFeignClient.class);
        BizHomeUserService bizHomeUserService = SpringUtil.getBean(BizHomeUserService.class);
       WsResultVo wsResultVo = WsResultVo.SUCCESS(
               AppPlatEnum.ENTERTAINMENT_APP_ID.getCode(),
                bizHomeUserService.getMemberUserIdsByHomeId(homeId),
                homeId,
                topic,
                data);
        wsFeignClient.send(wsResultVo);
    }

    /**
     * ws推送错误消息
     * @param topic
     * @param homeId
     * @param data
     */
    public static void publishEditMemberByHomeIdFailure(String topic, Long homeId, Object data){
        WsFeignClient wsFeignClient = SpringUtil.getBean(WsFeignClient.class);
        BizHomeUserService bizHomeUserService = SpringUtil.getBean(BizHomeUserService.class);

        WsResultVo wsResultVo = WsResultVo.FAILURE(
                AppPlatEnum.ENTERTAINMENT_APP_ID.getCode(),
                bizHomeUserService.getMemberUserIdsByHomeId(homeId),
                homeId,
                topic,
                data);
        wsFeignClient.send(wsResultVo);
    }

    /**
     * ws推送自定义错误消息
     * @param topic
     * @param homeId
     * @param data
     * @param errorMsg
     */
    public static void publishEditMemberByHomeIdFailure(String topic, Long homeId, Object data, String errorMsg){
        WsFeignClient wsFeignClient = SpringUtil.getBean(WsFeignClient.class);
        BizHomeUserService bizHomeUserService = SpringUtil.getBean(BizHomeUserService.class);

        WsResultVo wsResultVo = WsResultVo.FAILURE(
                AppPlatEnum.ENTERTAINMENT_APP_ID.getCode(),
                bizHomeUserService.getMemberUserIdsByHomeId(homeId),
                homeId,
                topic,
                data,errorMsg);
        wsFeignClient.send(wsResultVo);
    }

    /**
     * ws消息推送
     * @param topic
     * @param homeId
     * @param data
     */
    public static void publishEditMemberByHomeId(String topic, Long homeId, Object data) {
        WsFeignClient wsFeignClient = SpringUtil.getBean(WsFeignClient.class);
        BizHomeUserService bizHomeUserService = SpringUtil.getBean(BizHomeUserService.class);

        WsResultVo wsResultVo = WsResultVo.SUCCESS(
                AppPlatEnum.ENTERTAINMENT_APP_ID.getCode(),
                bizHomeUserService.getEditMemberUserIdsByHomeId(homeId),
                homeId,
                topic,
                data);
        wsFeignClient.send(wsResultVo);
    }

    /**
     * ws消息推送
     * @param topic
     * @param homeId
     * @param data
     */
    public static void publishMember(String userId, String topic, Long homeId, Object data) {
        WsFeignClient wsFeignClient = SpringUtil.getBean(WsFeignClient.class);

        WsResultVo wsResultVo = WsResultVo.SUCCESS(
                AppPlatEnum.ENTERTAINMENT_APP_ID.getCode(),
                Collections.singletonList(userId),
                homeId,
                topic,
                data);
        wsFeignClient.send(wsResultVo);
    }


}
