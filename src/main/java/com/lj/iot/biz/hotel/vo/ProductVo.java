package com.lj.iot.biz.hotel.vo;

import lombok.Builder;
import lombok.Data;
import lombok.ToString;

import java.io.Serializable;

@Data
@ToString
@Builder
public class ProductVo implements Serializable {
    private static final long serialVersionUID = 1L;

    private String productId;

    private String productName;
}
