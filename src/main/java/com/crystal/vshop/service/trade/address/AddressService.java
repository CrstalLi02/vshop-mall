package com.crystal.vshop.service.trade.address;

import com.crystal.vshop.integration.trade.IOrderNoGeneratorAdapter;
import com.crystal.vshop.repository.trade.IAddressRepository;
import com.crystal.vshop.model.trade.AddressEntity;
import com.crystal.vshop.service.trade.IAddressService;
import com.crystal.vshop.common.enums.ResponseCode;
import com.crystal.vshop.common.exception.AppException;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.Comparator;
import java.util.List;

/**
 * 收货地址业务服务实现（内聚分包 service/address）
 * <p>
 * 归属校验收口（addressNo + userId 联合查询，防越权）；
 * 默认地址互斥（markDefault 先清他项）；数量上限防滥用。
 */
@Slf4j
@Service
public class AddressService implements IAddressService {

    /** 地址编号前缀（共享 Redis 号段发号器） */
    private static final String ADDRESS_NO_PREFIX = "ADR";

    @Resource
    private IAddressRepository addressRepository;

    @Resource
    private IOrderNoGeneratorAdapter orderNoGeneratorAdapter;

    /** 每用户地址数量上限（可配置，防滥用） */
    @Value("${trade.address.max-count:20}")
    private int maxCount;

    @Override
    public AddressEntity save(String userId, AddressEntity address) {
        if (address.getAddressNo() == null || address.getAddressNo().isBlank()) {
            // 新增：数量上限校验 + 首地址自动设默认
            if (addressRepository.countByUserId(userId) >= maxCount) {
                throw new AppException(ResponseCode.ADDRESS_LIMIT_EXCEED.getCode(), ResponseCode.ADDRESS_LIMIT_EXCEED.getInfo());
            }
            address.setAddressNo(orderNoGeneratorAdapter.nextNo(ADDRESS_NO_PREFIX));
            boolean first = addressRepository.queryByUserId(userId).isEmpty();
            address.setIsDefault(first ? 1 : (address.getIsDefault() == null ? 0 : address.getIsDefault()));
        } else {
            // 更新：归属校验（防越权改他人地址）
            AddressEntity exists = addressRepository.queryByAddressNoAndUser(address.getAddressNo(), userId);
            if (exists == null) {
                throw new AppException(ResponseCode.ADDRESS_NOT_EXIST.getCode(), ResponseCode.ADDRESS_NOT_EXIST.getInfo());
            }
            if (address.getIsDefault() == null) {
                address.setIsDefault(exists.getIsDefault());
            }
        }

        AddressEntity saved = addressRepository.save(address.toBuilder().userId(userId).build());

        // 默认地址互斥：置默认后清同用户其他默认
        if (saved.getIsDefault() != null && saved.getIsDefault() == 1) {
            addressRepository.markDefault(saved.getAddressNo(), userId);
        }
        log.info("收货地址保存完成. userId={} addressNo={} isDefault={}", userId, saved.getAddressNo(), saved.getIsDefault());
        return saved;
    }

    @Override
    public void delete(String userId, String addressNo) {
        AddressEntity exists = addressRepository.queryByAddressNoAndUser(addressNo, userId);
        if (exists == null) {
            throw new AppException(ResponseCode.ADDRESS_NOT_EXIST.getCode(), ResponseCode.ADDRESS_NOT_EXIST.getInfo());
        }
        addressRepository.delete(addressNo, userId);
        log.info("收货地址删除. userId={} addressNo={}", userId, addressNo);
    }

    @Override
    public void markDefault(String userId, String addressNo) {
        AddressEntity exists = addressRepository.queryByAddressNoAndUser(addressNo, userId);
        if (exists == null) {
            throw new AppException(ResponseCode.ADDRESS_NOT_EXIST.getCode(), ResponseCode.ADDRESS_NOT_EXIST.getInfo());
        }
        addressRepository.markDefault(addressNo, userId);
        log.info("默认地址切换. userId={} addressNo={}", userId, addressNo);
    }

    @Override
    public List<AddressEntity> queryByUserId(String userId) {
        // 默认地址优先，其次创建时间倒序
        return addressRepository.queryByUserId(userId).stream()
                .sorted(Comparator.comparingInt((AddressEntity a) -> a.getIsDefault() == null ? 0 : -a.getIsDefault()))
                .toList();
    }

    @Override
    public List<AddressEntity> queryPageAll(int page, int size, String keyword, String userId) {
        return addressRepository.queryPageAll(Math.max(page, 1), size,
                keyword == null || keyword.isBlank() ? null : keyword.trim(),
                userId == null || userId.isBlank() ? null : userId.trim());
    }

    @Override
    public long countPageAll(String keyword, String userId) {
        return addressRepository.countPageAll(keyword == null || keyword.isBlank() ? null : keyword.trim(),
                userId == null || userId.isBlank() ? null : userId.trim());
    }

    @Override
    public AddressEntity queryByAddressNoAndUser(String addressNo, String userId) {
        return addressRepository.queryByAddressNoAndUser(addressNo, userId);
    }

}
