package com.bruce.phoenix.oss.util;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import cn.hutool.jwt.JWT;
import cn.hutool.jwt.signers.JWTSignerUtil;
import com.bruce.phoenix.common.exception.CommonException;
import com.bruce.phoenix.core.model.oss.OssFileInfoModel;
import lombok.extern.slf4j.Slf4j;

import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;

/**
 * @Copyright Copyright © 2024 fanzh . All rights reserved.
 * @Desc
 * @ProjectName phoenix
 * @Date 2024/9/29 16:23
 * @Author Bruce
 */
@Slf4j
public class JWTUtil {
    /**
     * 链接最长有效时间 单位：分钟
     */
    public static final int MAX_VALID_MINUTES = 5;

    /**
     * 签名密钥允许的最小长度
     */
    private static final int MIN_SECRET_LENGTH = 16;

    /**
     * 保存用户信息
     */
    public static ThreadLocal<OssFileInfoModel> TOKEN_THREAD_LOCAL = new ThreadLocal<>();

    /**
     * 密钥，由 OssJwtProperties 在启动时注入，不再硬编码
     */
    private static volatile String secret;

    /**
     * 初始化密钥，由 OssJwtProperties 启动时回调
     *
     * @param value 密钥
     */
    public static void initSecret(String value) {
        if (StrUtil.isBlank(value)) {
            throw new IllegalStateException("phoenix.oss.jwt.secret 未配置，请通过配置中心或环境变量 PHOENIX_OSS_JWT_SECRET 设置");
        }
        if (value.trim().length() < MIN_SECRET_LENGTH) {
            throw new IllegalStateException("phoenix.oss.jwt.secret 长度不能小于 " + MIN_SECRET_LENGTH + " 位");
        }
        secret = value.trim();
        if (secret.length() < 32) {
            log.warn("[JWTUtil#initSecret] HS256 建议密钥长度不小于 32 位，当前 {} 位", secret.length());
        }
    }

    private static String getSecret() {
        if (secret == null) {
            throw new IllegalStateException("JWTUtil 尚未初始化密钥，请检查 phoenix.oss.jwt.secret 配置");
        }
        return secret;
    }

    /**
     * 生成Token
     *
     * @param model OssFileInfoModel
     */
    public static String createToken(OssFileInfoModel model) {
        Map<String, Object> map = new HashMap<>(4);
        map.put("alg", "HS256");
        map.put("typ", "JWT");

        // 不参与签名
        model.setFileBase64("");

        // 生成Token
        String token;
        long expire = System.currentTimeMillis() + MAX_VALID_MINUTES * 60 * 1000;
        token = JWT.create().addHeaders(map).addPayloads(BeanUtil.beanToMap(model)).setExpiresAt(new Date(expire))
                .sign(JWTSignerUtil.hs256(getSecret().getBytes(StandardCharsets.UTF_8)));
        return token;
    }

    /**
     * 解析Token
     *
     * @param token 生成的 jwt token
     */
    public static OssFileInfoModel verifyToken(String token) {
        try {
            JWT jwt = JWT.of(token);
            if (jwt.verify(JWTSignerUtil.hs256(getSecret().getBytes(StandardCharsets.UTF_8)))) {
                JSONObject payloads = jwt.getPayloads();
                return JSONUtil.toBean(payloads, OssFileInfoModel.class, true);
            }
        } catch (Exception e) {
            // token 格式非法、过期或签名不匹配，统一按无效 token 处理
            log.warn("[JWTUtil#verifyToken] token 校验失败,{}", e.getMessage());
        }
        return null;
    }

    public static OssFileInfoModel getToken() {
        OssFileInfoModel model = TOKEN_THREAD_LOCAL.get();
        if (model == null) {
            throw new CommonException("token已过期");
        }
        return model;
    }

    public static void setToken(OssFileInfoModel token) {
        TOKEN_THREAD_LOCAL.set(token);
    }

    public static void removeToken() {
        TOKEN_THREAD_LOCAL.remove();
    }

}
