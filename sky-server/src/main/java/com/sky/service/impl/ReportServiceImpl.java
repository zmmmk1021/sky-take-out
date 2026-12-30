package com.sky.service.impl;

import com.sky.constant.MessageConstant;
import com.sky.entity.Orders;
import com.sky.exception.BaseException;
import com.sky.mapper.OrderMapper;
import com.sky.mapper.UserMapper;
import com.sky.service.ReportService;
import com.sky.vo.OrderReportVO;
import com.sky.vo.TurnoverReportVO;
import com.sky.vo.UserReportVO;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class ReportServiceImpl implements ReportService {

    @Autowired
    private OrderMapper orderMapper;
    @Autowired
    private UserMapper userMapper;

    /**
     * 营业额统计
     * @param begin
     * @param end
     * @return
     */
    @Override
    public TurnoverReportVO getTurnOverStatistics(LocalDate begin, LocalDate end) {

        List<LocalDate> DateList = new ArrayList<>();
        //循环取begin到end的所有日期封装到list集合
        DateList.add(begin);
        while (!begin.equals(end)){
            begin = begin.plusDays(1);
            DateList.add(begin);
        }

        //select sum(amount) from orders where order_time < ? and order_time > ? and status = 5

        List<Double> turnoverList = new ArrayList<>();
        for (LocalDate date:DateList){

            //转换begin和end的日期类型(LocalDate -> LocalDateTime)
            LocalDateTime beginTime = LocalDateTime.of(date,LocalTime.MIN);
            LocalDateTime endTime = LocalDateTime.of(date,LocalTime.MAX);
            Map map = new HashMap();
            map.put("begin",beginTime);
            map.put("end",endTime);
            map.put("status", Orders.COMPLETED);

            Double turnover = orderMapper.getTurnOver(map);
            turnover = turnover == null ? 0.0 : turnover;
            turnoverList.add(turnover);
        }

        return TurnoverReportVO
                .builder()
                .dateList(StringUtils.join(DateList, ","))
                .turnoverList(StringUtils.join(turnoverList,","))
                .build();
    }

    /**
     * 用户统计
     * @param begin
     * @param end
     * @return
     */
    @Override
    public UserReportVO getUserStatistics(LocalDate begin, LocalDate end) {

        List<LocalDate> DateList = new ArrayList<>();
        //循环取begin到end的所有日期封装到list集合
        DateList.add(begin);
        while (!begin.equals(end)){
            begin = begin.plusDays(1);
            DateList.add(begin);
        }

        List<Integer> newNumList = new ArrayList<>();
        List<Integer> totalNumList = new ArrayList<>();

        //select count(id) from user where create_time > begin_time and create_time < end_time / create_time < end_time;
        for (LocalDate date:DateList){
            LocalDateTime beginTime = LocalDateTime.of(date,LocalTime.MIN);
            LocalDateTime endTime = LocalDateTime.of(date,LocalTime.MAX);

            Integer newNum = userMapper.userByCount(beginTime,endTime);
            Integer totalNum = userMapper.userByCount(null,endTime);
            newNumList.add(newNum);
            totalNumList.add(totalNum);
        }

        return UserReportVO
                .builder()
                .dateList(StringUtils.join(DateList,","))
                .newUserList(StringUtils.join(newNumList,","))
                .totalUserList(StringUtils.join(totalNumList,","))
                .build();
    }

    /**
     * 订单统计
     * @param begin
     * @param end
     * @return
     */
    @Override
    public OrderReportVO getOrdersStatistics(LocalDate begin, LocalDate end) {

        List<LocalDate> DateList = new ArrayList<>();
        //循环取begin到end的所有日期封装到list集合
        DateList.add(begin);
        //begin 必须小于 end
        if (begin.isAfter(end)){
            throw new BaseException(MessageConstant.UNKNOWN_ERROR);
        }
        while (!begin.equals(end)){
            begin = begin.plusDays(1);
            DateList.add(begin);
        }

        //select count(id) from orders where stauts = 5 有效订单数
        //select count(*) from orders

        List<Integer> validOrdersNumList = new ArrayList<>();
        List<Integer> totalOrdersNumList = new ArrayList<>();
        for (LocalDate date:DateList){
            LocalDateTime beginTime = LocalDateTime.of(date,LocalTime.MIN);
            LocalDateTime endTime = LocalDateTime.of(date,LocalTime.MAX);
            Map mp = new HashMap();
            mp.put("begin",beginTime);
            mp.put("end",endTime);
            mp.put("status",Orders.COMPLETED);
            Integer validOrdersNum = orderMapper.ordersByCount(mp);
            mp.remove("status");
            Integer totalOrdersNum = orderMapper.ordersByCount(mp);
            validOrdersNumList.add(validOrdersNum);
            totalOrdersNumList.add(totalOrdersNum);
        }

        int totalOrderCount = 0;
        int validOrderCount = 0;
        for (int t : totalOrdersNumList) {
            totalOrderCount += t;
        }
        for (int v : validOrdersNumList) {
            validOrderCount += v;
        }
        Double orderCompletionRate = totalOrderCount == 0 ? 0.0 :(double)validOrderCount / totalOrderCount;

        return OrderReportVO
                .builder()
                .orderCountList(StringUtils.join(totalOrdersNumList,","))
                .validOrderCountList(StringUtils.join(validOrdersNumList,","))
                .dateList(StringUtils.join(DateList,","))
                .totalOrderCount(totalOrderCount)
                .validOrderCount(validOrderCount)
                .orderCompletionRate(orderCompletionRate)
                .build();
    }
}
