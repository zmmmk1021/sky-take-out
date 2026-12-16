package com.sky.properties;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "aliyun.oss") //注入yml文件中的aliyun.oss属性
public class AliyunOssProperties {
    private String endpoint;
    private String bucketName;
    private String region;
}
