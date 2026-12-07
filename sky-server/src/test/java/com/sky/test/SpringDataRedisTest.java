package com.sky.test;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.*;

import java.util.List;
import java.util.Set;
import java.util.concurrent.TimeUnit;

/**
 * @author jinx
 * @date 2026/4/6
 */

//@SpringBootTest
public class SpringDataRedisTest {
    @Autowired
    private RedisTemplate redisTemplate;
    @Test
    public void testRedis(){
        System.out.println(redisTemplate);
        ValueOperations valueOperations = redisTemplate.opsForValue();
        HashOperations hashOperations = redisTemplate.opsForHash();
        ListOperations listOperations = redisTemplate.opsForList();
        SetOperations setOperations = redisTemplate.opsForSet();
        ZSetOperations zSetOperations = redisTemplate.opsForZSet();
    }
    @Test
    public void testString(){
        redisTemplate.opsForValue().set("city","beijing");
        String city=(String) redisTemplate.opsForValue().get("city ");
        System.out.println(city);
        redisTemplate.opsForValue().set("code","1234",3, TimeUnit.MINUTES);
        redisTemplate.opsForValue().setIfAbsent("lock","1");
        redisTemplate.opsForValue().setIfAbsent("lock","2");
    }
    @Test
    //hest hget hdel hkeys hvals
    public void testHash(){
        HashOperations hashOperations =redisTemplate.opsForHash();
        hashOperations.put("user:001","name","zhangsan");
        hashOperations.put("user:001","age",18);
        hashOperations.put("user:001","sex","man");
        System.out.println(hashOperations.get("user:001","name"));
        System.out.println(hashOperations.get("user:001","age"));
        System.out.println(hashOperations.get("user:001","sex"));

        Set keys =hashOperations.keys("user:001");
        System.out.printf("keys");

        List values = hashOperations.values("user:001");
        System.out.println(values);

        hashOperations.delete("user:001","name");

    }








}
