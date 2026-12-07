package com.sky.service;

import com.sky.dto.OrdersCancelDTO;
import com.sky.dto.OrdersConfirmDTO;
import com.sky.dto.OrdersPageQueryDTO;
import com.sky.dto.OrdersPaymentDTO;
import com.sky.dto.OrdersRejectionDTO;
import com.sky.dto.OrdersSubmitDTO;
import com.sky.result.PageResult;
import com.sky.vo.OrderPaymentVO;
import com.sky.vo.OrderStatisticsVO;
import com.sky.vo.OrderSubmitVO;
import com.sky.vo.OrderVO;

public interface OrderService {

    OrderSubmitVO submitOrder(OrdersSubmitDTO ordersSubmitDTO);

    /**
     * 订单支付
     * @param ordersPaymentDTO 支付请求参数
     * @return 支付信息 VO
     */
    OrderPaymentVO payment(OrdersPaymentDTO ordersPaymentDTO);

    /**
     * 支付成功回调
     * @param orderNumber 订单号
     */
    void paySuccess(String orderNumber);


    PageResult historyOrders(OrdersPageQueryDTO ordersPageQueryDTO);

    /**
     * 用户端订单分页查询
     * @param page 页码
     * @param pageSize 每页记录数
     * @param status 订单状态
     * @return 分页结果
     */
    PageResult pageQuery4User(int page, int pageSize, Integer status);

    /**
     * 商家端条件搜索订单
     * @param ordersPageQueryDTO 查询参数
     * @return 分页结果
     */
    PageResult conditionSearch(OrdersPageQueryDTO ordersPageQueryDTO);

    /**
     * 查询订单详情
     * @param id 订单 ID
     * @return 订单详情 VO
     */
    OrderVO getOrderDetail(Long id);

    /**
     * 查询订单详情
     * @param id 订单 ID
     * @return 订单详情 VO
     */
    OrderVO details(Long id);

    /**
     *
     * @param id
     */
    void cancelOrder(Long id);

    /**
     * 再来一单
     * @param id 订单 ID
     */
    void repetitionOrder(Long id);

    /**
     * 商家端订单分页查询
     * @param ordersPageQueryDTO 查询参数
     * @return 分页结果
     */
    PageResult pageQuery(OrdersPageQueryDTO ordersPageQueryDTO);

    /**
     * 各个状态的订单数量统计
     * @return 统计 VO
     */
    OrderStatisticsVO statistics();

    /**
     * 接单
     * @param ordersConfirmDTO 接单参数
     */
    void confirm(OrdersConfirmDTO ordersConfirmDTO);

    /**
     * 拒单
     * @param ordersRejectionDTO 拒单参数
     */
    void rejection(OrdersRejectionDTO ordersRejectionDTO);

    /**
     * 商家端取消订单
     * @param ordersCancelDTO 取消参数
     */
    void cancelOrder(OrdersCancelDTO ordersCancelDTO);

    /**
     * 派送订单
     * @param id 订单 ID
     */
    void delivery(Long id);

    /**
     * 完成订单
     * @param id 订单 ID
     */
    void complete(Long id);

    /**
     * 客户催单
     * @param id
     */
    void reminder(Long id);
}
