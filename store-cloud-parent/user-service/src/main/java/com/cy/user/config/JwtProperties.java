package com.cy.user.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.core.io.Resource;

import java.time.Duration;

@Data
@ConfigurationProperties(prefix = "cy.jwt")
//  核心作用是把 YAML/Properties
// 配置文件中以cy.jwt为前缀的配置项，绑定到这个类的对应属性上
public class JwtProperties {
    private Resource location;
    private String password;
    private String alias;
    //这里时兜底，yml中没配才会走这里
    private Duration tokenTTL = Duration.ofMinutes(10);
}
