package com.arcteryx.console;

import lombok.extern.slf4j.Slf4j;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@EnableScheduling
@MapperScan("com.arcteryx.console.mapper")
@SpringBootApplication
@Slf4j
public class PurchaseConsoleApplication {
    public static void main(String[] args) {

        SpringApplication.run(PurchaseConsoleApplication.class, args);

        log.info("我起来了");

    }
}
