package com.ndc.gayquy.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Getter
@Setter
@Configuration
@ConfigurationProperties(prefix = "app.payment")
public class PaymentProperties {
    private String bankName = "Vietcombank - Chi nhánh Đà Nẵng";
    private String accountNumber = "0041000888999";
    private String accountHolder = "TRUONG CHUYEN BIET NGUYEN DINH CHIEU";
    private String transferPrefix = "TT";
}
