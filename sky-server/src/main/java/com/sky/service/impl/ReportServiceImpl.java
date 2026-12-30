package com.sky.service.impl;

import com.sky.entity.Orders;
import com.sky.mapper.OrderMapper;
import com.sky.service.ReportService;
import com.sky.vo.TurnoverReportVO;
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
}
