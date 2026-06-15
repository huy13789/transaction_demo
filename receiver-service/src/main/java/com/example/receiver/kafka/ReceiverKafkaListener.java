package com.example.receiver.kafka;

import com.example.receiver.dto.TransferEvent;
import com.example.receiver.service.ReceiverAccountService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class ReceiverKafkaListener {
    private static final Logger log = LoggerFactory.getLogger(ReceiverKafkaListener.class);

    @Autowired
    private ReceiverAccountService receiverAccountService;

    @KafkaListener(topics = "transfer-events", groupId = "receiver-group")
    public void listenTransferEvent(TransferEvent event) {
        if ("SENDER_DEDUCTED".equals(event.getEventType())) {
            log.info("[RECEIVER KAFKA] [transfer-events] Nhận sự kiện SENDER_DEDUCTED: {}", event.getTransactionId());
            receiverAccountService.depositForSaga(event);
        }
    }
}
