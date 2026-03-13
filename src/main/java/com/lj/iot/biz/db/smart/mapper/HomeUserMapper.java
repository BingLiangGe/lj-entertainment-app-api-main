package com.lj.iot.biz.db.smart.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.lj.iot.biz.hotel.dto.HomeUserPageDto;
import com.lj.iot.biz.db.smart.entity.HomeUser;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;

import java.util.List;

/**
 * 家和用户关联表 Mapper 接口
 *
 * @author xm
 * @since 2022-07-13
 */
public interface HomeUserMapper extends BaseMapper<HomeUser> {


    /**
     * 获取房间用户
     *
     * @param homeId
     * @return
     */
    @Select(" select ua.id from home_user hu inner JOIN user_account ua on hu.member_user_id=ua.id\n" +
            "        where hu.home_id=#{homeId} and ua.type in(0,1,11)")
    List<String> getEditMemberUserIdsByHomeId(@Param("homeId") Long homeId);

}
