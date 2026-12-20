package com.sky.service;

import com.sky.dto.SetmealDTO;
import com.sky.dto.SetmealPageQueryDTO;
import com.sky.result.PageResult;
import com.sky.vo.SetmealVO;

import java.util.List;

public interface SetMealService {
    PageResult page(SetmealPageQueryDTO setmealPageQueryDTO);

    void startOrStop(int status, Long id);

    SetmealVO queryById(Long id);

    void updateMeal(SetmealDTO setmealDTO);

    void deleteMeal(List<Long> ids);

    void insertMeal(SetmealDTO setmealDTO);
}
