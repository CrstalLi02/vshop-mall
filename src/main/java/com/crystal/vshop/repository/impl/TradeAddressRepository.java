package com.crystal.vshop.repository.impl;

import com.crystal.vshop.repository.trade.IAddressRepository;
import com.crystal.vshop.model.trade.AddressEntity;
import com.crystal.vshop.mapper.TradeAddressMapper;
import com.crystal.vshop.entity.TradeAddressPO;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 收货地址repository 实现（适配 TradeAddressMapper）
 * <p>
 * 默认地址互斥事务收口：markDefault = 清他项 + 置默认（DAO clearDefault + save/update 默认位）。
 */
@Slf4j
@Repository
public class TradeAddressRepository implements IAddressRepository {

    @Resource
    private TradeAddressMapper tradeAddressMapper;

    @Override
    public AddressEntity save(AddressEntity address) {
        TradeAddressPO po = toPO(address);
        // addressNo 唯一索引兜底：存在即更新，否则新增
        TradeAddressPO exists = tradeAddressMapper.queryByAddressNoAndUser(po.getAddressNo(), po.getUserId());
        if (exists == null) {
            tradeAddressMapper.insert(po);
        } else {
            tradeAddressMapper.updateByAddressNoAndUser(po);
        }
        // 默认地址互斥：新默认清他项
        if (po.getIsDefault() != null && po.getIsDefault() == 1) {
            tradeAddressMapper.clearDefault(po.getUserId(), po.getAddressNo());
        }
        return toEntity(tradeAddressMapper.queryByAddressNoAndUser(po.getAddressNo(), po.getUserId()));
    }

    @Override
    public AddressEntity queryByAddressNoAndUser(String addressNo, String userId) {
        return toEntity(tradeAddressMapper.queryByAddressNoAndUser(addressNo, userId));
    }

    @Override
    public List<AddressEntity> queryByUserId(String userId) {
        return tradeAddressMapper.queryByUserId(userId).stream().map(this::toEntity).toList();
    }

    @Override
    public List<AddressEntity> queryPageAll(int page, int size, String keyword, String userId) {
        return tradeAddressMapper.queryPageAll((page - 1) * size, size, keyword, userId).stream()
                .map(this::toEntity).toList();
    }

    @Override
    public long countPageAll(String keyword, String userId) {
        return tradeAddressMapper.countPageAll(keyword, userId);
    }

    @Override
    public int countByUserId(String userId) {
        return tradeAddressMapper.countByUserId(userId);
    }

    @Override
    public int delete(String addressNo, String userId) {
        return tradeAddressMapper.delete(addressNo, userId);
    }

    @Override
    public void markDefault(String addressNo, String userId) {
        tradeAddressMapper.clearDefault(userId, addressNo);
        // 置默认经 update 单点刷新（地址存在性由业务服务前置校验）
        TradeAddressPO po = tradeAddressMapper.queryByAddressNoAndUser(addressNo, userId);
        if (po != null) {
            po.setIsDefault(1);
            tradeAddressMapper.updateByAddressNoAndUser(po);
        }
    }

    private TradeAddressPO toPO(AddressEntity address) {
        return TradeAddressPO.builder()
                .id(address.getId())
                .addressNo(address.getAddressNo())
                .userId(address.getUserId())
                .receiver(address.getReceiver())
                .phone(address.getPhone())
                .province(address.getProvince())
                .city(address.getCity())
                .region(address.getRegion())
                .detailAddress(address.getDetailAddress())
                .email(address.getEmail())
                .isDefault(address.getIsDefault() == null ? 0 : address.getIsDefault())
                .build();
    }

    private AddressEntity toEntity(TradeAddressPO po) {
        if (po == null) {
            return null;
        }
        return AddressEntity.builder()
                .id(po.getId())
                .addressNo(po.getAddressNo())
                .userId(po.getUserId())
                .receiver(po.getReceiver())
                .phone(po.getPhone())
                .province(po.getProvince())
                .city(po.getCity())
                .region(po.getRegion())
                .detailAddress(po.getDetailAddress())
                .email(po.getEmail())
                .isDefault(po.getIsDefault())
                .createTime(po.getCreateTime())
                .updateTime(po.getUpdateTime())
                .build();
    }

}
