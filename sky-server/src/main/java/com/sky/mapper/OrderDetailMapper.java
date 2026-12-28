package com.sky.mapper;

import com.sky.entity.OrderDetail;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface OrderDetailMapper {
    /**
     * 往订单明细表里批量插入数据
     * @param orderDetailList
     */
    void insertBatch(List<OrderDetail> orderDetailList);

    /**
     * 根据订单id查询订单详情表
     * @param orderId
     */
    @Select("select * from order_detail where order_id = #{orderId}")
    List<OrderDetail> queryByOrderId(Long orderId);
}
