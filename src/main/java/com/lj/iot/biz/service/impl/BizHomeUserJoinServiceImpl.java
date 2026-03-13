package com.lj.iot.biz.service.impl;


import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.lj.iot.biz.hotel.constant.RedisTopicConstant;
import com.lj.iot.biz.hotel.dto.HomeIdDto;
import com.lj.iot.biz.hotel.dto.HomeUserJoinHandleDto;
import com.lj.iot.biz.hotel.dto.HomeUserJoinPageDto;
import com.lj.iot.biz.hotel.dto.InviteUserDto;
import com.lj.iot.biz.hotel.enums.AccountTypeEnum;
import com.lj.iot.biz.hotel.vo.HomeUserJoinVo;
import com.lj.iot.biz.db.smart.entity.*;
import com.lj.iot.biz.db.smart.mapper.HotelUserAccountMapper;
import com.lj.iot.biz.db.smart.service.*;
import com.lj.iot.biz.service.BizHomeUserJoinService;
import com.lj.iot.biz.service.enums.HomeUserJoinActionEnum;
import com.lj.iot.biz.service.enums.HomeUserJoinStateEnum;
import com.lj.iot.common.base.dto.PageDto;
import com.lj.iot.common.util.ValidUtils;
import com.lj.iot.fegin.websocket.dto.WsResultVo;
import javax.annotation.Resource;

import com.lj.iot.util.WsUtils;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class BizHomeUserJoinServiceImpl implements BizHomeUserJoinService {

    @Resource
    private IHomeService homeService;

    @Resource
    private IHomeUserService homeUserService;

    @Resource
    private IHomeUserJoinService homeUserJoinService;

    @Resource
    private ISystemMessagesService systemMessagesService;
    @Resource
    private HotelUserAccountMapper hotelUserAccountMapper;


    /**
     * 自己家数据
     *
     * @param pageDto
     * @param userId
     * @return
     */
    @Override
    public IPage<HomeUserJoinVo> pageMyHome(PageDto pageDto, String userId) {

        HomeUserJoinPageDto homeUserJoinPageDto = new HomeUserJoinPageDto();
        homeUserJoinPageDto.setCurrent(pageDto.getCurrent());
        homeUserJoinPageDto.setSize(pageDto.getSize());
        homeUserJoinPageDto.setSearch(pageDto.getSearch());
        homeUserJoinPageDto.setUserId(userId);
        return homeUserJoinService.customPage(homeUserJoinPageDto);
    }

    /**
     * 其他家数据
     *
     * @param pageDto
     * @param userId
     * @return
     */
    @Override
    public IPage<HomeUserJoinVo> pageOtherHome(PageDto pageDto, String userId) {
        HomeUserJoinPageDto homeUserJoinPageDto = new HomeUserJoinPageDto();
        homeUserJoinPageDto.setCurrent(pageDto.getCurrent());
        homeUserJoinPageDto.setSize(pageDto.getSize());
        homeUserJoinPageDto.setSearch(pageDto.getSearch());
        homeUserJoinPageDto.setMemberUserId(userId);
        return homeUserJoinService.customPage(homeUserJoinPageDto);
    }

    @Override
    public void invite(InviteUserDto dto, String userId) {
        HotelUserAccount byId = hotelUserAccountMapper.selectById(userId);
        String str = byId.getNickname()+"用户:"+"邀请了你加入"+dto.getHomeId()+"家庭";

        Integer homeId = (int) dto.getHomeId();
        Home home = homeService.getById(dto.getHomeId());
        ValidUtils.isNullThrow(home, "家庭不存在");

        ValidUtils.noEqualsThrow(home.getUserId(), userId, "非家庭管理员");

        HotelUserAccount userAccount = hotelUserAccountMapper.selectOne(new QueryWrapper<>(HotelUserAccount.builder()
                .mobile(dto.getUserMobile())
                .type(AccountTypeEnum.MASTER.getCode())
                .build()));
        ValidUtils.isNullThrow(userAccount, "该手机还未注册app账号,请先注册");

        HomeUser homeUser = homeUserService.getOneCache(home.getId(), userAccount.getId());
        ValidUtils.noNullThrow(homeUser, "已经在当前家庭");

        HomeUserJoin homeUserJoin = homeUserJoinService.getOne(new QueryWrapper<>(HomeUserJoin.builder()
                .homeId(home.getId())
                .memberUserId(userAccount.getId())
                .state(HomeUserJoinStateEnum.PENDING.getCode())
                .action(HomeUserJoinActionEnum.INVITE.getCode())
                .build()));

        //已存在推送ws消息
        if (homeUserJoin != null) {
            homeUserJoin.setHomeName(home.getHomeName());
            homeUserJoin.setUserName(byId.getNickname());
            WsUtils.publishMember(userAccount.getId(),
                    RedisTopicConstant.TOPIC_CHANNEL_JOIN_FAMILY_INVITE,
                    home.getId(),
                    homeUserJoin);
            systemMessagesService.save(SystemMessages.builder().userId(userAccount.getId()).homeName(home.getHomeName()).readType(0).homeId(homeId).createTime(LocalDateTime.now()).updateTime(LocalDateTime.now()).messages(str).type(4).roomId(0).inType("邀请好友").joinId(homeUserJoin.getId()).build());
            return;
        }

        homeUserJoin = HomeUserJoin.builder()
                .userId(home.getUserId())
                .homeId(home.getId())
                .memberUserId(userAccount.getId())
                .memberMobile(userAccount.getMobile())
                .homeName(home.getHomeName())
                .userName(byId.getNickname())
                .action(HomeUserJoinActionEnum.INVITE.getCode())
                .state(HomeUserJoinStateEnum.PENDING.getCode())
                .build();

        homeUserJoinService.save(homeUserJoin);

        WsUtils.publishMember(userAccount.getId(),
                RedisTopicConstant.TOPIC_CHANNEL_JOIN_FAMILY_INVITE,
                home.getId(),
                homeUserJoin);
        systemMessagesService.save(SystemMessages.builder().userId(userAccount.getId()).homeName(home.getHomeName()).readType(0).homeId(homeId).createTime(LocalDateTime.now()).updateTime(LocalDateTime.now()).messages(str).type(4).inType("邀请好友").joinId(homeUserJoin.getId()).build());
    }

    @Transactional(rollbackFor = Exception.class)
    @Override
    public Long handleInvite(HomeUserJoinHandleDto dto, String userId) {
        HomeUserJoin homeUserJoin = homeUserJoinService.getOne(
                new QueryWrapper<>(HomeUserJoin.builder()
                        .id(dto.getId())
                        .memberUserId(userId)
                        .homeId(dto.getHomeId())
                        .action(HomeUserJoinActionEnum.INVITE.getCode())
                        .build()));
        ValidUtils.isNullThrow(homeUserJoin, "数据不存在");
        ValidUtils.isFalseThrow(homeUserJoin.getState().equals(HomeUserJoinStateEnum.PENDING.getCode()), "数据已处理，不要重复提交");

        homeUserJoin.setState(dto.getFlag() ? HomeUserJoinStateEnum.AGREE.getCode() : HomeUserJoinStateEnum.REFUSE.getCode());

        homeUserJoinService.updateById(homeUserJoin);

        if (dto.getFlag()) {
            homeUserService.addAndCache(HomeUser.builder()
                    .userId(homeUserJoin.getUserId())
                    .homeId(homeUserJoin.getHomeId())
                    .isMain(false)
                    .memberUserId(homeUserJoin.getMemberUserId())
                    .memberMobile(homeUserJoin.getMemberMobile())
                    .isDefaultHome(false)
                    .type(AccountTypeEnum.MEMBER.getCode())
                    .build());
        }
        WsUtils.publishMember(homeUserJoin.getUserId(),
                RedisTopicConstant.TOPIC_CHANNEL_JOIN_FAMILY_INVITE_HANDLE,
                homeUserJoin.getHomeId(),
                homeUserJoin);
        List<SystemMessages> list = systemMessagesService.list(new QueryWrapper<>(SystemMessages.builder().joinId(dto.getId()).build()));

        for (int i = 0; i < list.size(); i++) {
            list.get(i).setReadType(1);
            systemMessagesService.updateById(list.get(i));
        }
        return homeUserJoin.getHomeId();
    }

    @Override
    public void apply(HomeIdDto dto, String userId) {
        Home home = homeService.getById(dto.getHomeId());
        ValidUtils.isNullThrow(home, "您申请加入的家庭不存在");

        HotelUserAccount byId = hotelUserAccountMapper.selectById(userId);
        ValidUtils.isNullThrow(byId, "您邀请的用户不存在");

        HomeUser homeUser = homeUserService.getOne(new QueryWrapper<>(HomeUser.builder()
                .homeId(home.getId())
                .memberUserId(byId.getId())
                .build()));
        ValidUtils.noNullThrow(homeUser, "已经加入当前家庭");

        HomeUserJoin homeUserJoin = homeUserJoinService.getOne(new QueryWrapper<>(HomeUserJoin.builder()
                .homeId(home.getId())
                .memberUserId(byId.getId())
                .state(HomeUserJoinStateEnum.PENDING.getCode())
                .action(HomeUserJoinActionEnum.APPLY.getCode())
                .build()));
        //已存在推送ws消息
        if (homeUserJoin != null) {
            homeUserJoin.setHomeName(home.getHomeName());
            homeUserJoin.setUserName(byId.getNickname());
            WsUtils.publishMember(home.getUserId(),
                    RedisTopicConstant.TOPIC_CHANNEL_JOIN_FAMILY_APPLY,
                    home.getId(),
                    homeUserJoin);
            return;
        }

        homeUserJoin = HomeUserJoin.builder()
                .userId(home.getUserId())
                .homeId(home.getId())
                .homeName(home.getHomeName())
                .userName(byId.getNickname())
                .memberUserId(byId.getId())
                .memberMobile(byId.getMobile())
                .action(HomeUserJoinActionEnum.APPLY.getCode())
                .state(HomeUserJoinStateEnum.PENDING.getCode())
                .build();

        homeUserJoinService.save(homeUserJoin);

        WsUtils.publishMember(home.getUserId(),
                RedisTopicConstant.TOPIC_CHANNEL_JOIN_FAMILY_APPLY,
                home.getId(),
                homeUserJoin);
    }

    @Override
    public void handleApply(HomeUserJoinHandleDto dto, String userId) {
        HomeUserJoin homeUserJoin = homeUserJoinService.getOne(
                new QueryWrapper<>(HomeUserJoin.builder()
                        .id(dto.getId())
                        .userId(userId)
                        .homeId(dto.getHomeId())
                        .action(HomeUserJoinActionEnum.APPLY.getCode())
                        .build()));
        ValidUtils.isNullThrow(homeUserJoin, "数据不存在");

        ValidUtils.isFalseThrow(homeUserJoin.getState().equals(HomeUserJoinStateEnum.PENDING.getCode()), "数据已处理，不要重复提交");

        homeUserJoin.setState(dto.getFlag() ? HomeUserJoinStateEnum.AGREE.getCode() : HomeUserJoinStateEnum.REFUSE.getCode());

        homeUserJoinService.updateById(homeUserJoin);

        if (dto.getFlag()) {
            homeUserService.save(HomeUser.builder()
                    .userId(homeUserJoin.getUserId())
                    .homeId(homeUserJoin.getHomeId())
                    .isMain(false)
                    .memberUserId(homeUserJoin.getMemberUserId())
                    .memberMobile(homeUserJoin.getMemberMobile())
                    .type(AccountTypeEnum.MEMBER.getCode())
                    .isDefaultHome(false)
                    .build());
        }
        WsUtils.publishMember(homeUserJoin.getMemberUserId(),
                RedisTopicConstant.TOPIC_CHANNEL_JOIN_FAMILY_APPLY_HANDLE,
                homeUserJoin.getHomeId(),
                homeUserJoin);
    }
}
