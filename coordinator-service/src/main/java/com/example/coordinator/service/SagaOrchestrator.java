package com.example.coordinator.service;

import com.example.coordinator.dto.TransferEvent;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

@Service
public class SagaOrchestrator {
    private static final Logger log = LoggerFactory.getLogger(SagaOrchestrator.class);

    @Autowired
    private RestTemplate restTemplate;

    @Autowired
    private KafkaTemplate<String, Object> kafkaTemplate;

    private static final String SENDER_URL = "http://localhost:8081/api/sender";
    private static final String RECEIVER_URL = "http://localhost:8082/api/receiver";

    /**
     * Thực hiện Saga Orchestration qua REST
     */
    public String executeSagaTransfer(Long senderId, Long receiverId, BigDecimal amount, boolean simulateReceiverFailure) {
        String txId = UUID.randomUUID().toString();
        log.info("[SAGA ORCHESTRATION] Bắt đầu điều phối với ID: {}", txId);

        // Phát sự kiện bắt đầu điều phối lên Kafka
        try {
            TransferEvent startEvent = new TransferEvent(txId, senderId, receiverId, amount, "ORCHESTRATION_START", simulateReceiverFailure);
            kafkaTemplate.send("transfer-events", txId, startEvent);
        } catch (Exception e) {
            log.warn("[SAGA ORCHESTRATION] Lỗi gửi event khởi động lên Kafka: {}", e.getMessage());
        }

        boolean deductSuccess = false;
        try {
            // 1. Thực hiện trừ tiền người gửi
            log.info("[SAGA ORCHESTRATION] Gọi Deduct đến Sender (8081)...");
            Map<String, Object> deductReq = new HashMap<>();
            deductReq.put("txId", txId);
            deductReq.put("amount", amount);
            deductReq.put("receiverId", receiverId);
            restTemplate.postForEntity(SENDER_URL + "/saga/deduct", deductReq, Map.class);
            deductSuccess = true;

            // 2. Thực hiện cộng tiền người nhận
            log.info("[SAGA ORCHESTRATION] Gọi Deposit đến Receiver (8082)...");
            Map<String, Object> depositReq = new HashMap<>();
            depositReq.put("txId", txId);
            depositReq.put("amount", amount);
            depositReq.put("senderId", senderId);
            depositReq.put("simulateFailure", simulateReceiverFailure);
            restTemplate.postForEntity(RECEIVER_URL + "/saga/deposit", depositReq, Map.class);

            log.info("[SAGA ORCHESTRATION] Hoàn tất giao dịch Saga thành công.");

            // Phát sự kiện thành công lên Kafka
            try {
                TransferEvent successEvent = new TransferEvent(txId, senderId, receiverId, amount, "ORCHESTRATION_SUCCESS", simulateReceiverFailure);
                kafkaTemplate.send("transfer-events", txId, successEvent);
            } catch (Exception e) {
                log.warn("[SAGA ORCHESTRATION] Lỗi gửi event thành công lên Kafka: {}", e.getMessage());
            }

        } catch (Exception e) {
            log.error("[SAGA ORCHESTRATION] Phát hiện lỗi ở pha thực hiện: {}.", e.getMessage());
            if (deductSuccess) {
                log.info("[SAGA ORCHESTRATION] Kích hoạt Compensate cho Sender...");
                try {
                    Map<String, Object> compensateReq = new HashMap<>();
                    compensateReq.put("txId", txId);
                    compensateReq.put("amount", amount);
                    compensateReq.put("receiverId", receiverId);
                    restTemplate.postForEntity(SENDER_URL + "/saga/compensate", compensateReq, Map.class);
                    log.info("[SAGA ORCHESTRATION] Bù đắp thành công ở Sender.");

                    // Phát sự kiện ROLLBACK lên Kafka
                    try {
                        TransferEvent rollbackEvent = new TransferEvent(txId, senderId, receiverId, amount, "ROLLBACK", simulateReceiverFailure);
                        kafkaTemplate.send("transfer-events", txId, rollbackEvent);
                        log.info("[SAGA ORCHESTRATION] Đã bắn sự kiện ROLLBACK lên Kafka.");
                    } catch (Exception ex) {
                        log.warn("[SAGA ORCHESTRATION] Lỗi gửi event đền bù lên Kafka: {}", ex.getMessage());
                    }
                } catch (Exception ex) {
                    log.error("[SAGA ORCHESTRATION] Lỗi khi thực hiện Compensate ở Sender!", ex);
                }
            }
            throw e;
        }

        return txId;
    }
}
