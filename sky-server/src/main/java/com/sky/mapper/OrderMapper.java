package com.sky.mapper;

import com.github.pagehelper.Page;
import com.sky.dto.GoodsSalesDTO;
import com.sky.dto.OrdersPageQueryDTO;
import com.sky.entity.Orders;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Mapper
public interface OrderMapper {

    /**
     * 往订单表里插入数据
     * @param orders
     */
    void insert(Orders orders);
    /**
     * 根据订单号查询订单
     * @param orderNumber
     */
    @Select("select * from orders where number = #{orderNumber}")
    Orders getByNumber(String orderNumber);

    /**
     * 修改订单信息
     * @param orders
     */
    void update(Orders orders);

    /**
     * 历史订单的条件分页查询
     *
     * @param ordersPageQueryDTO
     * @return
     */
    Page<Orders> pageQuery(OrdersPageQueryDTO ordersPageQueryDTO);

    /**
     * 根据订单id查询订单数据
     * @return
     */
    @Select("select * from orders where id = #{id}")
    Orders queryByOrderId(Long id);

    /**
     * 每分钟查询订单状态
     * @param status
     * @param time
     * @return
     */
    @Select("select * from orders where status = #{status} and order_time < #{time}")
    List<Orders> getByStatusAndOrderTimeLT(int status, LocalDateTime time);

    /**
     * 查询不同状态的订单数量
     */
    Integer countByStatus(Integer status);

    /**
     * 营业额统计
     * @param map
     */
    Double getTurnOver(Map map);

    /**
     * 订单统计
     * @param mp
     * @return
     */
    Integer ordersByCount(Map mp);

    /**
     * 统计销量前10的菜品和套餐
     * @param map
     * @return
     */
    List<GoodsSalesDTO> DishAndMealTop10BySum(Map<String, Object> map);
}
