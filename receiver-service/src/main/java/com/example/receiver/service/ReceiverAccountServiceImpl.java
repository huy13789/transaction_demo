package com.example.receiver.service;

import com.example.receiver.dto.TransferEvent;
import com.example.receiver.entity.Account;
import com.example.receiver.entity.TransactionLog;
import com.example.receiver.repository.AccountRepository;
import com.example.receiver.repository.TransactionLogRepository;
import java.math.BigDecimal;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReceiverAccountServiceImpl implements ReceiverAccountService {
    private static final Logger log = LoggerFactory.getLogger(ReceiverAccountServiceImpl.class);

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private TransactionLogRepository logRepository;

    @Autowired
    private KafkaTemplate<String, Object> kafkaTemplate;

    @Override
    @Transactional
    public void depositForSaga(TransferEvent event) {
        try {
            Long receiverId = event.getReceiverId();
            BigDecimal amount = event.getAmount();

            Account receiver = accountRepository.findById(2L).orElseThrow();

            if (event.isSimulateFailure()) {
                throw new RuntimeException("Giả lập lỗi hệ thống ở phía người nhận (Receiver Service) trong Kafka Saga!");
            }

            receiver.addDirect(amount);
            accountRepository.save(receiver);

            TransactionLog logEntry = new TransactionLog(
                    event.getTransactionId(), "KAFKA_SAGA", "ACTION_RECEIVER", event.getSenderId(), receiverId, amount, "SUCCESS",
                    "Kafka Step 2 (Receiver): Đã cộng trực tiếp " + amount + " VND vào tài khoản " + receiver.getOwnerName() + " (Hoàn tất)."
            );
            logRepository.save(logEntry);

            // Gửi sự kiện hoàn tất giao dịch thành công
            event.setEventType("TRANSFER_COMPLETED");
            kafkaTemplate.send("transfer-events", event.getTransactionId(), event);

        } catch (Exception e) {
            log.error("[RECEIVER SERVICE] Lỗi xử lý Bước 2: {}. Kích hoạt đền bù.", e.getMessage());
            
            TransactionLog logEntry = new TransactionLog(
                    event.getTransactionId(), "KAFKA_SAGA", "ACTION_RECEIVER", event.getSenderId(), event.getReceiverId(), event.getAmount(), "FAILED",
                    "Kafka Step 2 (Receiver) Thất bại: " + e.getMessage() + ". Yêu cầu đền bù ví gửi."
            );
            logRepository.save(logEntry);

            // Phát sự kiện báo lỗi để kích hoạt đền bù bên ví gửi
            event.setEventType("RECEIVER_FAILED");
            kafkaTemplate.send("transfer-events", event.getTransactionId(), event);
        }
    }
}
