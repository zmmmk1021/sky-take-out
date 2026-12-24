package com.sky.mapper;

import com.sky.entity.Orders;
import org.apache.ibatis.annotations.Mapper;

@Mapper
public interface OrderMapper {

    /**
     * 往订单表里插入数据
     * @param orders
     */
    void insert(Orders orders);
}
