package com.rehab.config;

import java.util.ArrayList;
import java.util.List;

import org.springframework.boot.context.properties.ConfigurationProperties;

import lombok.Data;

@Data
@ConfigurationProperties(prefix = "rehab")
public class RehabProperties {
    private Jwt jwt = new Jwt();
    private Upload upload = new Upload();
    private Cors cors = new Cors();
    private Wechat wechat = new Wechat();

    @Data
    public static class Jwt {
        private String secret = "rehab-system-jwt-secret-key-please-change-me-2025";
        private long expireHours = 72;
    }

    @Data
    public static class Upload {
        private String baseDir = "./uploads";
        private long signExpireSeconds = 300;
        private String signSecret = "rehab-video-sign-secret-key-2025";
    }

    @Data
    public static class Cors {
        private List<String> allowedOrigins = new ArrayList<>(List.of("http://localhost:5173"));
    }

    @Data
    public static class Wechat {
        /** 是否启用订阅消息(需真实 appid/secret/模板ID); 关闭时仅打印日志, 便于本地演示 */
        private boolean enabled = false;
        private String appId = "";
        private String secret = "";
        private String templateId = "";
        /** 提醒发送时间(cron, 默认每天 08:00) */
        private String remindCron = "0 0 8 * * ?";
        private String accessTokenUrl = "https://api.weixin.qq.com/cgi-bin/token?grant_type=client_credential&appid=%s&secret=%s";
        private String code2SessionUrl = "https://api.weixin.qq.com/sns/jscode2session?appid=%s&secret=%s&js_code=%s&grant_type=authorization_code";
        private String sendUrl = "https://api.weixin.qq.com/cgi-bin/message/subscribe/send?access_token=%s";
    }
}
