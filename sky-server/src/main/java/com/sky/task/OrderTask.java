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
 * @author jinx
 * @date 2026/4/13
 */
@Component
@Slf4j

public class OrderTask {
    @Autowired
    private OrderMapper orderMapper;

    /**
     * 定时处理超时未支付订单
     */
    @Scheduled(cron = "0 * * * * *")
    public void processTimeoutOrder(){
        log.info("定时处理超时订单：{}", LocalDateTime.now());

        // 计算 15 分钟前的时间
        LocalDateTime time = LocalDateTime.now().minusMinutes(15);

        // 查询超时未支付的订单
        List<Orders> orderList = orderMapper.getByStatusAndOrderTimeLT(Orders.PENDING_PAYMENT, time);

        if (orderList != null && !orderList.isEmpty()) {
            for (Orders orders : orderList) {
                orders.setStatus(Orders.CANCELLED);
                orders.setCancelReason("订单超时，自动取消");
                orders.setCancelTime(LocalDateTime.now());
                orderMapper.update(orders);
            }
            log.info("共处理 {} 个超时订单", orderList.size());
        }
    }
    @Scheduled(cron = "0 0 1 * * *")
    public void processDeliverOrder(){
        log.info("定时处理处于派单中的订单，{}", LocalDateTime.now());

        // 计算 1 小时前的时间
        LocalDateTime time = LocalDateTime.now().minusMinutes(60);

        // 查询超时未完成的订单
        List<Orders> orderList = orderMapper.getByStatusAndOrderTimeLT(Orders.DELIVERY_IN_PROGRESS, time);

        if (orderList != null && !orderList.isEmpty()) {
            for (Orders orders : orderList) {
                orders.setStatus(Orders.COMPLETED);
                orderMapper.update(orders);
            }
            log.info("共处理 {} 个完成订单", orderList.size());
        }
    }



}
