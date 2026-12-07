package com.sky.mapper;

import com.sky.entity.User;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Select;

import java.util.Map;

/**
 * @author jinx
 * @date 2026/4/7
 */

@Mapper
public interface UserMapper {
    @Select("select * from user where openid = #{openid}")
    User getByOpenid(String openid);

    void insert(User user);

    /**
     * 根据动态条件统计用户数量
     * @param map 条件参数（begin, end）
     * @return 用户数量
     */
    Integer countByMap(Map map);
}
