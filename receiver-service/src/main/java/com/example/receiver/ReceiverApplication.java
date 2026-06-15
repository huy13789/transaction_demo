package com.example.receiver;

import com.example.receiver.entity.Account;
import com.example.receiver.repository.AccountRepository;
import java.math.BigDecimal;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class ReceiverApplication {

    public static void main(String[] args) {
        SpringApplication.run(ReceiverApplication.class, args);
    }

    @Bean
    public CommandLineRunner initData(AccountRepository accountRepository) {
        return args -> {
            if (accountRepository.count() == 0) {
                accountRepository.save(new Account(2L, "Trần Thị B (Người Nhận)", new BigDecimal("500000.00"), BigDecimal.ZERO));
                System.out.println(">>> Đã khởi tạo số dư tài khoản người nhận (500,000 VND) thành công!");
            }
        };
    }
}
