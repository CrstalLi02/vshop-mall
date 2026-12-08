package com.crystal.vshop.mapper;

import com.crystal.vshop.entity.ProductFilePO;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 商品交付物文件 DAO（product_file）
 */
@Mapper
public interface ProductFileMapper {

    /** 按文件业务号查询 */
    ProductFilePO queryByFileNo(@Param("fileNo") String fileNo);

    /** 新增文件记录 */
    void insert(ProductFilePO filePO);

    /** 分页查询（上传时间倒序，管理侧资产库；keyword 模糊匹配回显名/文件号，可空） */
    List<ProductFilePO> queryPage(@Param("offset") int offset, @Param("size") int size,
                                  @Param("keyword") String keyword);

    /** 文件资产总数（keyword 口径同 queryPage） */
    long countAll(@Param("keyword") String keyword);

    /** 更新状态（ENABLE/DISABLE，管理侧停启用） */
    int updateStatus(@Param("fileNo") String fileNo, @Param("status") String status);

    /** 重命名（回显名 original_name，管理侧维护） */
    int updateOriginalName(@Param("fileNo") String fileNo, @Param("originalName") String originalName);

    /** 删除记录（仅未被商品引用时由业务服务调用） */
    int deleteByFileNo(@Param("fileNo") String fileNo);

}
