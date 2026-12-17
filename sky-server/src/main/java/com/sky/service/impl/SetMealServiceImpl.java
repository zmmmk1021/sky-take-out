package com.sky.service.impl;

import com.github.pagehelper.Page;
import com.github.pagehelper.PageHelper;
import com.sky.constant.MessageConstant;
import com.sky.constant.StatusConstant;
import com.sky.dto.SetmealPageQueryDTO;
import com.sky.entity.Dish;
import com.sky.entity.Setmeal;
import com.sky.entity.SetmealDish;
import com.sky.exception.SetmealEnableFailedException;
import com.sky.mapper.DishMapper;
import com.sky.mapper.SetMealDishMapper;
import com.sky.mapper.SetmealMapper;
import com.sky.result.PageResult;
import com.sky.service.SetMealService;
import com.sky.vo.SetmealVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
public class SetMealServiceImpl implements SetMealService {

    @Autowired
    private SetmealMapper setmealMapper;
    @Autowired
    private SetMealDishMapper setMealDishMapper;
    @Autowired
    private DishMapper dishMapper;

    /**
     * 套餐分页查询
     * @param setmealPageQueryDTO
     * @return
     */
    @Override
    public PageResult page(SetmealPageQueryDTO setmealPageQueryDTO) {
        PageHelper.startPage(setmealPageQueryDTO.getPage(),setmealPageQueryDTO.getPageSize());
        Page<SetmealVO> p = setmealMapper.page(setmealPageQueryDTO);
        return new PageResult(p.getTotal(),p.getResult());
    }

    /**
     * 套餐的起售和停售
     * @param status
     * @param id
     */
    @Override
    public void startOrStop(int status, Long id) {
        if (status == StatusConstant.ENABLE){ //如果想把套餐变为起售，那么菜品不能有一个为停售
            List<SetmealDish> list = setMealDishMapper.queryById(id);
            for (SetmealDish a : list){
                Long dishId = a.getDishId();
                Dish dish = dishMapper.QueryById(dishId);
                int dishStatus = dish.getStatus();
                if (dishStatus == StatusConstant.DISABLE){
                    throw new SetmealEnableFailedException(MessageConstant.SETMEAL_ENABLE_FAILED);
                }
            }
        }

        Setmeal setmeal = new Setmeal();
        setmeal.setId(id);
        setmeal.setStatus(status);
        setmealMapper.update(setmeal);
    }

    /**
     * 根据id查询套餐（含套餐菜品关系）
     * @param id
     * @return
     */
    @Override
    public SetmealVO queryById(Long id) {
        //1.根据id查询套餐信息
        SetmealVO setmealVO = setmealMapper.queryById(id);

        //2.根据套餐id查询套餐-菜品关系
        List<SetmealDish> list = setMealDishMapper.queryById(id);
        setmealVO.setSetmealDishes(list);

        return setmealVO;
    }
}
