package com.sky.service.impl;

import com.fasterxml.jackson.databind.ser.Serializers;
import com.sky.context.BaseContext;
import com.sky.dto.ShoppingCartDTO;
import com.sky.entity.Dish;
import com.sky.entity.ShoppingCart;
import com.sky.mapper.DishMapper;
import com.sky.mapper.SetmealMapper;
import com.sky.mapper.ShoppingCartMapper;
import com.sky.service.ShoppingCartService;
import com.sky.vo.SetmealVO;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

@Service
public class ShoppingCartServiceImpl implements ShoppingCartService {

    @Autowired
    private ShoppingCartMapper shoppingCartMapper;
    @Autowired
    private DishMapper dishMapper;
    @Autowired
    private SetmealMapper setmealMapper;

    /**
     * 添加购物车
     * @param shoppingCartDTO
     */
    @Override
    public void addShoppingCart(ShoppingCartDTO shoppingCartDTO) {
        //1.判断这个商品在不在购物车
        ShoppingCart shoppingCart = new ShoppingCart();
        BeanUtils.copyProperties(shoppingCartDTO,shoppingCart); //因为查询还需要根据userid来查
        Long userid = BaseContext.getCurrentId();
        shoppingCart.setUserId(userid);

        List<ShoppingCart> list = shoppingCartMapper.list(shoppingCart);
        //在则添加数量
        if (list != null && list.size() > 0){
            Integer number = list.get(0).getNumber();
            Long id = list.get(0).getId();
            shoppingCartMapper.updateByNumbers(number + 1,id);
        }else{
        //不在则判断当前商品为菜品还是套餐
            Long dishId = shoppingCart.getDishId();
            if (dishId != null){
                //当前为菜品
                Dish dish = dishMapper.QueryById(dishId);
                shoppingCart.setName(dish.getName());
                shoppingCart.setImage(dish.getImage());
                shoppingCart.setAmount(dish.getPrice());
            }else{
                //当前为套餐
                Long mealId = shoppingCart.getSetmealId();
                SetmealVO setmealVO = setmealMapper.queryById(mealId);
                shoppingCart.setImage(setmealVO.getImage());
                shoppingCart.setName(setmealVO.getName());
                shoppingCart.setAmount(setmealVO.getPrice());
            }
            shoppingCart.setNumber(1);
            shoppingCart.setCreateTime(LocalDateTime.now());
            shoppingCartMapper.insert(shoppingCart);
        }
    }

    /**
     * 查看购物车
     * @return
     */
    @Override
    public List<ShoppingCart> look() {
        Long userId = BaseContext.getCurrentId();
        List<ShoppingCart> list = shoppingCartMapper.queryByUserId(userId);
        return list;
    }

    /**
     * 清空购物车
     */
    @Override
    public void clean() {
        Long userId = BaseContext.getCurrentId();
        shoppingCartMapper.clean(userId);
    }

    /**
     * 删除购物车中的一个商品
     * @param shoppingCartDTO
     */
    @Override
    public void deleteOfOne(ShoppingCartDTO shoppingCartDTO) {
        ShoppingCart shoppingCart = new ShoppingCart();
        BeanUtils.copyProperties(shoppingCartDTO,shoppingCart);
        shoppingCart.setUserId(BaseContext.getCurrentId()); //必须set当前用户id,不然会删掉别人的购物车数据

        //1.查询商品数量
        List<ShoppingCart> list = shoppingCartMapper.list(shoppingCart);
        if (list == null || list.isEmpty()) return;
        Integer number = list.get(0).getNumber();

        //2.判断当前商品是菜品/套餐
        Long id = list.get(0).getId();

        //3.判断商品数量
        if (number > 1){
            shoppingCartMapper.updateByNumbers(number - 1,id);
        }else{
            shoppingCartMapper.delete(id);
        }
    }
}
