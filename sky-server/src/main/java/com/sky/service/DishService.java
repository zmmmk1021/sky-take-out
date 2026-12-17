package com.sky.service;

import com.sky.dto.DishDTO;
import com.sky.dto.DishPageQueryDTO;
import com.sky.result.PageResult;


public interface DishService {

    void addDish(DishDTO dishDTO);

    PageResult queryPage(DishPageQueryDTO dishPageQueryDTO);
}
