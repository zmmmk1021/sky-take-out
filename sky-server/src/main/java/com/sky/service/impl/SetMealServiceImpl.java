package com.sky.service.impl;

import com.github.pagehelper.Page;
import com.github.pagehelper.PageHelper;
import com.sky.constant.MessageConstant;
import com.sky.constant.StatusConstant;
import com.sky.dto.SetmealDTO;
import com.sky.dto.SetmealPageQueryDTO;
import com.sky.entity.Dish;
import com.sky.entity.Setmeal;
import com.sky.entity.SetmealDish;
import com.sky.exception.DeletionNotAllowedException;
import com.sky.exception.SetmealEnableFailedException;
import com.sky.mapper.DishMapper;
import com.sky.mapper.MealDishMapper;
import com.sky.mapper.SetMealDishMapper;
import com.sky.mapper.SetmealMapper;
import com.sky.result.PageResult;
import com.sky.service.SetMealService;
import com.sky.vo.DishItemVO;
import com.sky.vo.SetmealVO;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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
    @Autowired
    private MealDishMapper mealDishMapper;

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
    @Transactional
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

    /**
     * 修改套餐
     * @param setmealDTO
     */
    @Transactional
    @Override
    public void updateMeal(SetmealDTO setmealDTO) {
        //1.更新基础套餐信息
        Setmeal setmeal = new Setmeal();
        BeanUtils.copyProperties(setmealDTO,setmeal);
        setmealMapper.update(setmeal);

        //2.更新套餐关联的菜品(先删除后插入)
        Long mealId = setmeal.getId();
        mealDishMapper.delete(mealId);

        List<SetmealDish> setmealDishes = setmealDTO.getSetmealDishes();
        if (setmealDishes != null && setmealDishes.size() > 0){

            setmealDishes.forEach((setmealDish) -> {
                setmealDish.setSetmealId(mealId);
            });

            mealDishMapper.insert(setmealDishes);
        }
    }

    /**
     * 批量删除套餐
     * @param ids
     */
    @Transactional
    @Override
    public void deleteMeal(List<Long> ids) {
        //1.根据id查询套餐状态
        ids.forEach((id)->{
            SetmealVO setmealVO = setmealMapper.queryById(id);
            int status = setmealVO.getStatus();
            if (status == StatusConstant.ENABLE){
                throw new DeletionNotAllowedException(MessageConstant.SETMEAL_ON_SALE);
            }
        });

        //2.删除套餐表里的数据
        setmealMapper.deleteBatch(ids);

        //3.删除套餐-菜品表里的数据
        for(Long id : ids){
            mealDishMapper.delete(id);
        }
    }

    /**
     * 新增套餐
     * @param setmealDTO
     */
    @Transactional
    @Override
    public void insertMeal(SetmealDTO setmealDTO) {
        Setmeal setmeal = new Setmeal();
        BeanUtils.copyProperties(setmealDTO,setmeal);
        setmeal.setStatus(StatusConstant.DISABLE); //新增的套餐默认为停用
        setmealMapper.insert(setmeal);

        Long mealId = setmeal.getId();
        List<SetmealDish> setmealDishes = setmealDTO.getSetmealDishes();
        if (setmealDishes != null && setmealDishes.size() > 0){
            setmealDishes.forEach((setmealDish -> {
                setmealDish.setSetmealId(mealId);
            }));
            mealDishMapper.insert(setmealDishes);
        }
    }

    /**
     * 条件查询
     * @param setmeal
     * @return
     */
    public List<Setmeal> list(Setmeal setmeal) {
        List<Setmeal> list = setmealMapper.list(setmeal);
        return list;
    }

    /**
     * 根据id查询菜品选项
     * @param id
     * @return
     */
    public List<DishItemVO> getDishItemById(Long id) {
        return setmealMapper.getDishItemBySetmealId(id);
    }
}
