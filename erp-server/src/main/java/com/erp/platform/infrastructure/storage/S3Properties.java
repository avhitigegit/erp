package com.erp.platform.infrastructure.storage;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Profile;

@Getter
@Setter
@ConfigurationProperties(prefix = "app.storage.s3")
@Profile({"staging", "prod"})
public class S3Properties {
    private String bucket;
    private String region = "ap-southeast-1";
}
