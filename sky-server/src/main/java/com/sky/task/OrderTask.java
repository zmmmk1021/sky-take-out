package com.sky.task;

import com.sky.entity.Orders;
import com.sky.mapper.OrderMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

/**
 * 定时任务类,定时处理订单状态
 */
@Slf4j
@Component
public class OrderTask {

    @Autowired
    private OrderMapper orderMapper;

    /**
     * 每分钟检查订单是否超时
     */
    @Scheduled(cron = "0 * * * * ?") //每分钟触发一次
    public void proceedTimeOrder(){
        log.info("订单超时检查...");
        LocalDateTime time = LocalDateTime.now().minusMinutes(15);
        List<Orders> list = orderMapper.getByStatusAndOrderTimeLT(Orders.PENDING_PAYMENT,time);

        if (list != null && list.size() > 0){
            list.forEach((ls) -> {
                ls.setStatus(Orders.CANCELLED);
                ls.setCancelTime(LocalDateTime.now());
                ls.setCancelReason("订单超时");
                orderMapper.update(ls);
            });
        }
    }

    /**
     * 每天打烊时检查订单状态是否处在派送中
     */
    @Scheduled(cron = "0 0 1 * * ?") //每天凌晨1点触发
    public void proceedDeliveryOrder(){
        log.info("订单派送检查...");
        LocalDateTime time = LocalDateTime.now().minusHours(1);
        List<Orders> ordersList = orderMapper.getByStatusAndOrderTimeLT(Orders.DELIVERY_IN_PROGRESS, time);

        if (ordersList != null && ordersList.size() > 0){
            for (Orders orders : ordersList) {
                orders.setStatus(Orders.COMPLETED);
                orders.setDeliveryTime(LocalDateTime.now());
                orderMapper.update(orders);
            }
        }

    }
}
