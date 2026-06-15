package com.example.sender;

import com.example.sender.entity.Account;
import com.example.sender.repository.AccountRepository;
import java.math.BigDecimal;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

@SpringBootApplication
public class SenderApplication {

    public static void main(String[] args) {
        SpringApplication.run(SenderApplication.class, args);
    }

    @Bean
    public CommandLineRunner initData(AccountRepository accountRepository) {
        return args -> {
            if (accountRepository.count() == 0) {
                accountRepository.save(new Account(1L, "Nguyễn Văn A (Người Gửi)", new BigDecimal("1000000.00"), BigDecimal.ZERO));
                System.out.println(">>> Đã khởi tạo số dư tài khoản người gửi (1,000,000 VND) thành công!");
            }
        };
    }
}
