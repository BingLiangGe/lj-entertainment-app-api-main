package com.lj.iot.util;

import cn.hutool.crypto.SecureUtil;

/**
 * @author ykl
 * @since 2024/3/4
 */
public class LjUtils {

    public static  String sha256(String productId,String deviceId,String secret) {

        //产品ID 8位16进制   不够8位前面补零
        String productIdHex = String.format("%08x", Long.parseLong(productId));
        return SecureUtil.sha256(productIdHex + "," + deviceId + "," + secret).substring(0, 32);
    }

}
