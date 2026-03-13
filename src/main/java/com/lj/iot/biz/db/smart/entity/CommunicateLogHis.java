package com.lj.iot.biz.db.smart.entity;

import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import com.fasterxml.jackson.annotation.JsonFormat;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 
 * 历史通话记录
 *
 *
 * @author wanyuli
 * @since 2022-07-19
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@TableName("communicate_log_his")
public class CommunicateLogHis implements Serializable {

    private static final long serialVersionUID = 1L;

    /**
     * 主键ID
     */
    @TableId(value = "id", type = IdType.AUTO)
    private Long id;

    /**
     * 家ID
     */
    private Long homeId;

    /**
     * 求救用户名称
     */
    private String homeName;

    /**
     * 求救状态，0成功，1失败
     */
    private String flag;

    /**
     * 设备名称
     */
    private String deviceName;

    /**
     * 用户ID
     */
    private String userId;

    /**
     * 创建时间
     */
    @JsonFormat(shape = JsonFormat.Shape.STRING, pattern = "yyyy-MM-dd HH:mm:ss", timezone = "GMT+8")
    private LocalDateTime createDate;

    /**
     * 联系人姓名
     */
    private String contactsName;

    /**
     * 房间名
     */
    private String roomName;

    /**
     * 调用信息
     */
    private String msg;

    /**
     * 返回码
     */
    private String code;
}
