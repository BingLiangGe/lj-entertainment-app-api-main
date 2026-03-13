package com.lj.iot.api.hotel.web.auth;

/**
 * @author ykl
 * @since 2024/2/27
 */
//@RestController
//@Slf4j
//@Api(tags = "设备相关上行消息相关接口")
//public class MqttMessageHandlerController {
//
//
//    @PostMapping("/api/open/mqtt/message/handler")
//    @ApiOperation("处理酒店业务线设备相关上行消息处理")
//    public CommonResultVo handleMessage(@RequestBody HandleMessageDto message) {
//
//        SubTopicEnum subTopicEnum = SubTopicEnum.parse(message.getTopic());
//        Map<String, ITopicHandler> handlers = SpringUtil.getBeansOfType(ITopicHandler.class);
//        boolean dealFlag = false;
//
//        for (Map.Entry<String, ITopicHandler> entry : handlers.entrySet()) {
//            final ITopicHandler handler = entry.getValue();
//            if (handler.isSupport(subTopicEnum)) {
//                dealFlag = true;
//                handler.entrance(message);
//                //消费完就可以退出了
//                break;
//            }
//        }
//        if(!dealFlag){
//            log.warn("handleMessage mqtt消息未处理,没有合适的handler处理!");
//        }
//        return  CommonResultVo.SUCCESS();
//    }
//
//}
