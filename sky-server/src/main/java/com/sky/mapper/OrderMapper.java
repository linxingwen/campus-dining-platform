package com.sky.mapper;

import com.github.pagehelper.Page;
import com.sky.dto.GoodsSalesDTO;
import com.sky.dto.OrdersPageQueryDTO;
import com.sky.entity.Orders;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Mapper
public interface OrderMapper {

    /**
     * 插入订单数据
     * @param orders
     */
    void insert(Orders orders);

    /**
     * 根据订单号和用户 id 查询订单
     * @param id
     * @return
     */
    Orders getById(Long id);

    /**
     * 根据条件统计营业额
     * @param map 条件参数（begin, end, status）
     * @return 营业额
     */
    Double sumByMap(Map map);

    /**
     * 根据条件统计订单数量
     * @param map 条件参数（begin, end, status）
     * @return 订单数量
     */
    Integer countByMap(Map map);

    /**
     * 分页条件查询
     * @param ordersPageQueryDTO
     * @return
     */
    Page<Orders> pageQuery(OrdersPageQueryDTO ordersPageQueryDTO);

    /**
     * 根据 id 更新订单
     * @param orders
     */
    void update(Orders orders);

    /**
     * 根据状态和下单时间查询订单
     * @param status 订单状态
     * @param orderTime 下单时间
     */
    @Select("select * from orders where status = #{status} and order_time < #{orderTime}")
    List<Orders> getByStatusAndOrderTimeLT(Integer status, LocalDateTime orderTime);

    /**
     * 根据订单号查询订单
     * @param orderNumber 订单号
     * @return 订单实体
     */
    @Select("select * from orders where number = #{orderNumber}")
    Orders getByOrderNumber(String orderNumber);

    /**
     * 统计指定时间区间内的销量排名前 10
     * @param begin 开始时间
     * @param end 结束时间
     * @return 销量排名前 10 的菜品/套餐
     */
    List<GoodsSalesDTO> getSalesTop10(LocalDateTime begin, LocalDateTime end);

}
