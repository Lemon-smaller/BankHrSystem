package com.bank.hr;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("com.bank.hr.mapper")
public class BankHrApplication {

    public static void main(String[] args) {
        SpringApplication.run(BankHrApplication.class, args);
    }
}
