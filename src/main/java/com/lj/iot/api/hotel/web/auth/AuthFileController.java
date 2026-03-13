package com.lj.iot.api.hotel.web.auth;

import cn.hutool.core.lang.UUID;
import com.lj.iot.api.hotel.aop.CustomPermissions;
import com.lj.iot.common.base.vo.CommonResultVo;
import com.lj.iot.common.storage.StorageService;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

import javax.annotation.Resource;

/**
 * 文件管理
 *
 * @author mz
 * @Date 2022/7/18
 * @since 1.0.0
 */
@RestController
@RequestMapping("/api/auth/file")
@Api(tags = "文件管理相关接口")
public class AuthFileController {

    @Resource
    private StorageService storageService;


    /**
     * 文件上传
     *
     * @return
     */
    @CustomPermissions("file:upload")
    @PostMapping("/upload")
    @ApiOperation(value = "文件上传",notes = "文件管理")
    public CommonResultVo<String> upload(@RequestParam("file") MultipartFile file) {
        String filename = UUID.randomUUID().toString(true) + "_" + file.getOriginalFilename();
        return CommonResultVo.SUCCESS(storageService.uploadFile(file, filename).getUrl());
    }

}
