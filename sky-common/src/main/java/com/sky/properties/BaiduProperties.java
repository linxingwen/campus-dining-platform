package com.sky.properties;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 百度地图配置属性
 * @author jinx
 * @date 2026/4/11
 */
@Component
@ConfigurationProperties(prefix = "sky.baidu")
@Data
public class BaiduProperties {

    /**
     * 百度地图 AK
     */
    private String ak;

}
