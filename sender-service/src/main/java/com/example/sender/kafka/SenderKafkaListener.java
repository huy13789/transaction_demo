package com.example.sender.kafka;

import com.example.sender.dto.TransferEvent;
import com.example.sender.service.SenderAccountService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class SenderKafkaListener {
    private static final Logger log = LoggerFactory.getLogger(SenderKafkaListener.class);

    @Autowired
    private SenderAccountService senderAccountService;

    @KafkaListener(topics = "transfer-requests", groupId = "sender-group")
    public void listenTransferRequest(TransferEvent event) {
        log.info("[SENDER KAFKA] [transfer-requests] Nhận yêu cầu: {}", event.getTransactionId());
        senderAccountService.deductForSaga(event);
    }

    @KafkaListener(topics = "transfer-events", groupId = "sender-group")
    public void listenTransferEvent(TransferEvent event) {
        if ("RECEIVER_FAILED".equals(event.getEventType())) {
            log.info("[SENDER KAFKA] [transfer-events] Nhận sự kiện báo lỗi từ người nhận. Khởi chạy đền bù: {}", event.getTransactionId());
            senderAccountService.compensateForSaga(event);
        }
    }
}
