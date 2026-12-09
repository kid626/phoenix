package com.bruce.phoenix.oss.config;

import com.bruce.phoenix.oss.util.JWTUtil;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

import javax.annotation.PostConstruct;

/**
 * @Copyright Copyright © 2024 fanzh . All rights reserved.
 * @Desc oss 上传 token 相关配置，密钥不落代码，统一走配置文件/配置中心
 * @ProjectName phoenix
 * @Date 2024/9/29 15:46
 * @Author Bruce
 */
@ConfigurationProperties(prefix = "phoenix.oss.jwt")
@Configuration
@Data
public class OssJwtProperties {

    /**
     * 签名密钥，必填，长度不小于 16 位
     */
    private String secret;

    @PostConstruct
    public void init() {
        JWTUtil.initSecret(this.secret);
    }

}
