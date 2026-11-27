package com.ruoyi.project.game.address.mapper;

import com.ruoyi.project.game.address.domain.GameAddress;
import com.ruoyi.project.rule.enroll.domain.StaEnroll;
import org.apache.ibatis.annotations.Mapper;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

@Mapper
public interface GameAddressRepository extends JpaRepository<GameAddress, Long> {
    // 按创建时间降序（倒序）查询指定联赛下的场地，最新场地排在最前
    List<GameAddress> findByLeagueId(Long leagueId, Sort sort);

    // 按创建用户查询（账号数据隔离），按创建时间降序
    List<GameAddress> findByUserId(Long userId, Sort sort);

    // 按用户 + 联赛联合查询（账号隔离后按联赛筛选场地）
    List<GameAddress> findByUserIdAndLeagueId(Long userId, Long leagueId, Sort sort);
}
