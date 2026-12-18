package com.sky.mapper;

import com.sky.entity.SetmealDish;
import org.apache.ibatis.annotations.Delete;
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

    /**
     * 删除菜品-套餐表里的数据
     * @param mealId
     */
    @Delete("delete from setmeal_dish where setmeal_id = #{mealId}")
    void delete(Long mealId);

    /**
     * 插入数据
     * @param setmealDishes
     */
    void insert(List<SetmealDish> setmealDishes);
}
