package com.lj.iot.biz.db.smart.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lj.iot.biz.db.smart.entity.Hotel;
import com.lj.iot.biz.db.smart.entity.HotelUserAccount;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * <p>
 * 酒店用户账号表 Mapper 接口
 * </p>
 *
 * @author xm
 * @since 2022-12-02
 */
public interface HotelUserAccountMapper extends BaseMapper<HotelUserAccount> {


    List<Hotel> getHotelLimit(@Param("pageIndex") Integer pageIndex, @Param("pageSize") Integer pageSize, @Param("hotel") Hotel hotel);

    Integer getHotelLimitCount(@Param("hotel") Hotel hotel);


    List<HotelUserAccount> getHotelUserLimit(@Param("pageIndex") Integer pageIndex, @Param("pageSize") Integer pageSize, @Param("userAccount") HotelUserAccount userAccount);

    Integer getHotelUserLimitCount(@Param("userAccount") HotelUserAccount userAccount);

}
