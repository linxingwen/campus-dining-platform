package com.sky.controller.user;

import com.sky.result.Result;
import io.swagger.annotations.Api;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * @author jinx
 * @date 2026/4/7
 */

@RestController("userShopController")
@RequestMapping("/user/shop")
@Api(tags = "用户端 - 店铺控制")
@Slf4j
public class ShopController {
    public static final String KEY = "SHOP_STATUS";
    @Autowired
    private RedisTemplate redisTemplate;

    @GetMapping("/status")
    public Result<Integer> getStatus(){
        String status = (String) redisTemplate.opsForValue().get(KEY);
        log.info("获取营业状态:{}",status==null?"未知":(status.equals("1")?"营业中":"打烊中"));
        return Result.success(status == null ? null : Integer.valueOf(status));
    }

}
