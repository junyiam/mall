package com.juny.mall.product.infrastructure.persistence.mapper;


import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.juny.mall.product.infrastructure.persistence.po.CategoryPO;
import org.apache.ibatis.annotations.Mapper;

/**
 *
 * Created by jun.Y on 2026/12/11
 */
@Mapper
public interface CategoryMapper extends BaseMapper<CategoryPO> {}
