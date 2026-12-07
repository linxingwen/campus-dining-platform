package com.sky.mapper;

import com.sky.entity.OrderDetail;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.List;

@Mapper
public interface OrderDetailMapper {
    @Insert("insert into order_detail(order_id, dish_id, setmeal_id, name, image, amount, number) " +
            "values (#{orderId}, #{dishId}, #{setmealId}, #{name},#{image}, #{amount}, #{number})")
    void insert(OrderDetail orderDetail);


    @Select("select * from order_detail where order_id = #{orderId}")
    List<OrderDetail> getByOrderId(Long id);
}
