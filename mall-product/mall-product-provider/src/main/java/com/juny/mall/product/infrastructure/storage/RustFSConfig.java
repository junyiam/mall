package com.juny.mall.product.infrastructure.storage;


import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3Configuration;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;

import java.net.URI;

/**
 * RustFS S3 客户端配置。
 *
 * <b>forcePathStyle(true) 是必须的</b>——RustFS 默认使用 Path-Style
 * (@code http://host:9000/bucket/key})，AWS SDK 默认 Virtual-Style，
 * 不设置会报 {@code 301 Move Permanently}。
 * <b>Region.US_EAST_1 是占位值</b>——RustFS 不校验 region，固定占位避免 SDK 报缺失。
 * <p>
 * Created by jun.Y on 2026/12/26
 */
@Configuration
@EnableConfigurationProperties(RustFSProperties.class)
public class RustFSConfig {

    @Bean
    public S3Client rustFSClient(RustFSProperties props) {
        return S3Client.builder()
                .endpointOverride(URI.create(props.getEndpoint()))
                .region(Region.US_EAST_1)
                .credentialsProvider(StaticCredentialsProvider.create(
                        AwsBasicCredentials.create(
                                props.getAccessKey(), props.getSecretKey())))
                .forcePathStyle(true)
                .build();
    }

    @Bean
    public S3Presigner rustFSPresigner(RustFSProperties props) {
        return S3Presigner.builder()
                .endpointOverride(URI.create(props.getEndpoint()))
                .region(Region.US_EAST_1)
                .credentialsProvider(StaticCredentialsProvider.create(
                        AwsBasicCredentials.create(
                                props.getAccessKey(), props.getSecretKey())))
                // 与 S3Client.forcePathStyle(true) 保持一致：RustFS 使用 path-style，
                // 否则预签名 URL 会被构造成 virtual-host 风格域名，前端 PUT 直传失败
                .serviceConfiguration(S3Configuration.builder()
                        .pathStyleAccessEnabled(true)
                        .build())
                .build();
    }
}
