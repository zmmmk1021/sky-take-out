package com.sky.service.impl;

import com.github.pagehelper.Page;
import com.github.pagehelper.PageHelper;
import com.sky.constant.MessageConstant;
import com.sky.constant.StatusConstant;
import com.sky.dto.DishDTO;
import com.sky.dto.DishPageQueryDTO;
import com.sky.entity.Dish;
import com.sky.entity.DishFlavor;
import com.sky.entity.Setmeal;
import com.sky.enumeration.OperationType;
import com.sky.exception.DeletionNotAllowedException;
import com.sky.mapper.DishFlavorMapper;
import com.sky.mapper.DishMapper;
import com.sky.mapper.MealDishMapper;
import com.sky.mapper.SetmealMapper;
import com.sky.result.PageResult;
import com.sky.service.DishService;
import com.sky.vo.DishVO;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

@Service
public class DishServiceImpl implements DishService {

    @Autowired
    private DishMapper dishMapper;
    @Autowired
    private DishFlavorMapper dishFlavorMapper;
    @Autowired
    private MealDishMapper mealDishMapper;
    @Autowired
    private SetmealMapper setmealMapper;

    /**
     * 新增菜品及其口味
     * @param dishDTO
     */
    @Override
    @Transactional
    public void addDish(DishDTO dishDTO) {
        //1.添加菜品
        Dish dish = new Dish();
        BeanUtils.copyProperties(dishDTO,dish);
        dishMapper.insert(dish);

        //获取所插入菜品的id(主键返回)
        Long dishId = dish.getId();

        //2.添加多条口味
        List<DishFlavor> flavors = dishDTO.getFlavors();
        if (flavors != null && flavors.size() > 0){
            flavors.forEach((a) ->{
                a.setDishId(dishId);
            });
            dishFlavorMapper.insertBatch(flavors);
        }
    }

    /**
     * 分页查询菜品
     * @return
     */
    @Override
    public PageResult queryPage(DishPageQueryDTO dishPageQueryDTO) {
        PageHelper.startPage(dishPageQueryDTO.getPage(),dishPageQueryDTO.getPageSize());
        Page<DishVO> page = dishMapper.QueryPage(dishPageQueryDTO);
        return new PageResult(page.getTotal(),page.getResult());
    }

    /**
     * 批量删除菜品及其口味
     * @param ids
     */
    @Transactional
    @Override
    public void delete(List<Long> ids) {
        //1.判断菜品的状态
        for (Long id : ids){
            Dish dish = dishMapper.QueryById(id);
            if (dish.getStatus() == StatusConstant.ENABLE){
                throw new DeletionNotAllowedException(MessageConstant.DISH_ON_SALE);
            }
        }

        //2.判断该菜品是否关联套餐
        List<Long> list = mealDishMapper.QueryByMealAndDish(ids);
        if (list != null && list.size() > 0){
            throw new DeletionNotAllowedException(MessageConstant.DISH_BE_RELATED_BY_SETMEAL);
        }

        //3.删除菜品数据/口味数据
        dishMapper.delete(ids);
        dishFlavorMapper.delete(ids);
    }

    /**
     * 根据id查询菜品
     * @param id
     * @return
     */
    @Override
    public DishVO queryById(Long id) {
        //1.查询菜品信息
        Dish dish = dishMapper.QueryById(id);

        //2.查询口味信息
        List<DishFlavor> dishFlavors = dishFlavorMapper.QueryById(id);

        //3.封装
        DishVO dishvo = new DishVO();
        BeanUtils.copyProperties(dish,dishvo);
        dishvo.setFlavors(dishFlavors);
        return dishvo;
    }

    /**
     * 修改菜品数据
     * @param dishDTO
     */
    @Transactional
    @Override
    public void update(DishDTO dishDTO) {
        //1.修改菜品数据
        Dish dish = new Dish();
        BeanUtils.copyProperties(dishDTO,dish);
        dishMapper.updateDish(dish);

        //2.修改口味数据
        //2.1.先删除
        List<Long> dishId = Collections.singletonList(dish.getId());
        dishFlavorMapper.delete(dishId);

        //2.2.后插入
        List<DishFlavor> flavors = dishDTO.getFlavors();

        //有值才插入
        if (flavors != null && flavors.size() > 0){
            for (DishFlavor flavor : flavors) {
                flavor.setDishId(dish.getId());
            }
            dishFlavorMapper.insertBatch(flavors);
        }
    }

    /**
     * 菜品的起停售
     * @param status
     * @param id
     */
    @Transactional
    @Override
    @CacheEvict(cacheNames = "setmealCache",allEntries = true)
    public void startOrStop(int status, Long id) {
        if (status == StatusConstant.DISABLE){  //停售菜品时，把关联的套餐一并停售
            List<Long> ids = Collections.singletonList(id);
            List<Long> mealIds = mealDishMapper.QueryByMealAndDish(ids);
            if (mealIds != null && mealIds.size() > 0){
                for (Long mealId:mealIds){
                    Setmeal setmeal = Setmeal.builder()
                                             .id(mealId)
                                             .status(StatusConstant.DISABLE)
                                             .build();
                    /*Setmeal setmeal = new Setmeal();
                    setmeal.setId(mealId);
                    setmeal.setStatus(StatusConstant.DISABLE);*/
                    setmealMapper.update(setmeal);
                }

            }
        }
        Dish dish = new Dish();
        dish.setStatus(status);
        dish.setId(id);
        dishMapper.updateDish(dish);
    }

    @Override
    /**
     * 根据分类id查询菜品及其口味
     */
    public List<DishVO> listWithFlavor(Dish dish) {
        List<Dish> dishList = dishMapper.list(dish);

        List<DishVO> dishVOList = new ArrayList<>();

        for (Dish d : dishList) {
            DishVO dishVO = new DishVO();
            BeanUtils.copyProperties(d,dishVO);

            //根据菜品id查询对应的口味
            List<DishFlavor> flavors = dishFlavorMapper.QueryById(d.getId());

            dishVO.setFlavors(flavors);
            dishVOList.add(dishVO);
        }

        return dishVOList;
    }
}
