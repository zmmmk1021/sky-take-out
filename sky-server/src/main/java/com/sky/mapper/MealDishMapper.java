package com.sky.mapper;

import org.apache.ibatis.annotations.Mapper;

import java.util.List;

@Mapper
public interface MealDishMapper {

    /**
     * 动态sql查询菜品-套餐表
     * @param ids
     * @return
     */
    List<Long> QueryByMealAndDish(List<Long> ids);
}
