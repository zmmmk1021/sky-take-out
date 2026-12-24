package com.sky.mapper;

import com.sky.dto.ShoppingCartDTO;
import com.sky.entity.ShoppingCart;
import org.apache.ibatis.annotations.*;

import java.util.List;

@Mapper
public interface ShoppingCartMapper {
    /**
     * 动态查询shopping_cart表的数据
     * @param shoppingCart
     * @return
     */
    List<ShoppingCart> list(ShoppingCart shoppingCart);

    /**
     * 商品数量加一
     * @param i
     */
    @Update("update shopping_cart set number = #{i} where id = #{id}")
    void updateByNumbers(int i,Long id);

    /**
     * 插入商品数据
     * @param shoppingCart
     */
    @Insert("insert into shopping_cart (user_id,dish_id,setmeal_id,dish_flavor,image,number,amount,name,create_time) " +
            "values (#{userId},#{dishId},#{setmealId},#{dishFlavor},#{image},#{number},#{amount},#{name},#{createTime})")
    void insert(ShoppingCart shoppingCart);

    /**
     * 根据用户id查询购物车
     * @param userId
     */
    @Select("select * from shopping_cart where user_id = #{userId}")
    List<ShoppingCart> queryByUserId(Long userId);

    /**
     * 根据用户ID删除购物车数据
     */
    @Delete("delete from shopping_cart where user_id = #{userId}")
    void clean(Long userId);

    /**
     * 根据id删除商品数据
     * @param id
     */
    @Delete("delete from shopping_cart where id = #{id}")
    void delete(Long id);
}
