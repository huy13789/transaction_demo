package com.example.sender.service;

import com.example.sender.dto.TransferEvent;
import com.example.sender.entity.Account;
import com.example.sender.entity.TransactionLog;
import com.example.sender.repository.AccountRepository;
import com.example.sender.repository.TransactionLogRepository;
import java.math.BigDecimal;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SenderAccountServiceImpl implements SenderAccountService {
    private static final Logger log = LoggerFactory.getLogger(SenderAccountServiceImpl.class);

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private TransactionLogRepository logRepository;

    @Autowired
    private KafkaTemplate<String, Object> kafkaTemplate;

    @Override
    @Transactional
    public void deductForSaga(TransferEvent event) {
        try {
            Long senderId = event.getSenderId();
            BigDecimal amount = event.getAmount();

            Account sender = accountRepository.findById(1L).orElseThrow();
            sender.deductDirect(amount);
            accountRepository.save(sender);

            TransactionLog logEntry = new TransactionLog(
                    event.getTransactionId(), "KAFKA_SAGA", "ACTION_SENDER", senderId, event.getReceiverId(), amount, "SUCCESS",
                    "Kafka Step 1 (Sender): Đã trừ trực tiếp " + amount + " VND từ tài khoản của " + sender.getOwnerName() + " (Đã COMMIT)."
            );
            logRepository.save(logEntry);

            // Gửi sự kiện tiếp theo sang Receiver
            event.setEventType("SENDER_DEDUCTED");
            kafkaTemplate.send("transfer-events", event.getTransactionId(), event);
        } catch (Exception e) {
            log.error("[SENDER SERVICE] Lỗi xử lý Bước 1: {}", e.getMessage());
            TransactionLog logEntry = new TransactionLog(
                    event.getTransactionId(), "KAFKA_SAGA", "ACTION_SENDER", event.getSenderId(), event.getReceiverId(), event.getAmount(), "FAILED",
                    "Kafka Step 1 (Sender) Thất bại: " + e.getMessage()
            );
            logRepository.save(logEntry);
        }
    }

    @Override
    @Transactional
    public void compensateForSaga(TransferEvent event) {
        try {
            BigDecimal amount = event.getAmount();
            Account sender = accountRepository.findById(1L).orElseThrow();
            
            sender.addDirect(amount);
            accountRepository.save(sender);

            TransactionLog compensateLog = new TransactionLog(
                    event.getTransactionId(), "KAFKA_SAGA", "COMPENSATE", event.getSenderId(), event.getReceiverId(), amount, "COMPENSATED",
                    "Kafka Compensate: Cộng hoàn trả " + amount + " VND đền bù cho " + sender.getOwnerName() + " do lỗi ở ví nhận."
            );
            logRepository.save(compensateLog);

            // Phát sự kiện ROLLBACK báo cáo hoàn tất đền bù
            event.setEventType("ROLLBACK");
            kafkaTemplate.send("transfer-events", event.getTransactionId(), event);
            log.info("[SENDER SERVICE] Đã đền bù thành công và bắn sự kiện ROLLBACK.");
        } catch (Exception e) {
            log.error("[SENDER SERVICE] Lỗi nghiêm trọng khi đền bù!", e);
        }
    }
}
