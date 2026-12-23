package com.sky.service;

import com.sky.dto.DishDTO;
import com.sky.dto.DishPageQueryDTO;
import com.sky.entity.Dish;
import com.sky.result.PageResult;
import com.sky.vo.DishVO;

import java.util.List;


public interface DishService {

    void addDish(DishDTO dishDTO);

    PageResult queryPage(DishPageQueryDTO dishPageQueryDTO);

    void delete(List<Long> ids);

    DishVO queryById(Long id);

    void update(DishDTO dishDTO);

    void startOrStop(int status, Long id);

    List<DishVO> listWithFlavor(Dish dish);
}
