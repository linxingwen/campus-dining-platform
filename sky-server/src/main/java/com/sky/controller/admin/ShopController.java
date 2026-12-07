package com.sky.controller.admin;

import com.sky.result.Result;
import io.swagger.annotations.Api;
import io.swagger.annotations.ApiOperation;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.web.bind.annotation.*;

/**
 * @author jinx
 * @date 2026/4/7
 */

@RestController("adminShopController")
@RequestMapping("/admin/shop")
@Api(tags = "管理端 - 店铺控制")
@Slf4j
public class ShopController {
    public static final String KEY = "SHOP_STATUS";
    @Autowired
    private RedisTemplate redisTemplate;
    /**
     * 修改营业状态
     * @param status
     * @return
     */
    @PutMapping("/{status}")
    @ApiOperation("设置营业状态")
    public Result setStatus(@PathVariable Integer status){
        log.info("设置营业状态:{}",status==1?"营业中":"打烊中");
        redisTemplate.opsForValue().set(KEY, status.toString());
        return Result.success();
    }
    @GetMapping("/status")
    public Result<Integer> getStatus(){
        String status = (String) redisTemplate.opsForValue().get(KEY);
        log.info("获取营业状态:{}",status==null?"未知":(status.equals("1")?"营业中":"打烊中"));
        return Result.success(status == null ? null : Integer.valueOf(status));
    }

}
