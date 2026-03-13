package com.lj.iot.biz.db.smart.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * <p>
 * 手表sos记录
 * </p>
 *
 * @author tyj
 * @since 2023-10-25
 */
@Builder
@Getter
@Setter
@TableName("watch_sos")
public class WatchSos implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键
     */
    @TableId(value = "sos_id", type = IdType.AUTO)
    private Integer sosId;

    /**
     * 设备号
     */
    private String deviceId;

    /**
     * 拨打的电话号
     */
    private String sosMobile;

    /**
     * 创建时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime createTime;


    private Integer sosType;
}
