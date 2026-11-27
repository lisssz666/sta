package com.ruoyi.project.game.address.service;

import com.ruoyi.project.game.address.domain.GameAddress;
import com.ruoyi.project.game.address.mapper.GameAddressRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service
public class GameAddressService {

    @Autowired
    private GameAddressRepository repository;

    /** 创建时间降序排序（最新场地在前） */
    private static final Sort SORT_BY_CREATED = Sort.by(Sort.Direction.DESC, "createdAt");

    /**
     * 按用户查询场地列表（账号数据隔离）
     *
     * @param userId 用户ID，null 时返回全部（如管理员场景）
     */
    public List<GameAddress> getAllGameAddresses(Long userId) {
        if (userId == null) {
            return repository.findAll(SORT_BY_CREATED);
        }
        return repository.findByUserId(userId, SORT_BY_CREATED);
    }

    public Optional<GameAddress> getGameAddressById(Long id) {
        return repository.findById(id);
    }

    public GameAddress createGameAddress(GameAddress gameAddress) {
        return repository.save(gameAddress);
    }

    public void deleteGameAddress(Long id) {
        repository.deleteById(id);
    }

    /**
     * 按用户 + 联赛查询场地（账号数据隔离）
     *
     * @param userId   用户ID（必传，隔离依据）
     * @param leagueId 联赛ID，null 时查该用户全部场地
     */
    public List<GameAddress> findByLeagueId(Long userId, Long leagueId) {
        if (leagueId == null) {
            return getAllGameAddresses(userId);
        }
        if (userId == null) {
            return repository.findByLeagueId(leagueId, SORT_BY_CREATED);
        }
        return repository.findByUserIdAndLeagueId(userId, leagueId, SORT_BY_CREATED);
    }
}
