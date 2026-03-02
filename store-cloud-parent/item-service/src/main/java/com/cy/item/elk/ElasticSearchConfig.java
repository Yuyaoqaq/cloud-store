package com.cy.item.elk;

import org.apache.http.HttpHost;
import org.elasticsearch.client.RequestOptions;
import org.elasticsearch.client.RestClient;
import org.elasticsearch.client.RestClientBuilder;
import org.elasticsearch.client.RestHighLevelClient;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ElasticSearchConfig {
//    请求选项（封装请求头、配置等信息）
//    public static final RequestOptions COMMON_OPTIONS;
//    static {
//        RequestOptions.Builder builder = RequestOptions.DEFAULT.toBuilder();
//        // 可添加请求头（如认证）、响应消费配置等
//        COMMON_OPTIONS = builder.build();
//    }

    // 注册ES高阶客户端Bean
    @Bean
    public RestHighLevelClient esRestClient() {
        // 构建RestClient（指定ES服务地址、端口、协议）
        RestClientBuilder builder = RestClient.builder(
                new HttpHost("192.168.175.18", 9200, "http")
        );
        // 创建高阶客户端
        return new RestHighLevelClient(builder);
    }
}
