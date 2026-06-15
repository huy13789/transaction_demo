package com.example.coordinator.controller;

import com.example.coordinator.dto.TransferEvent;
import com.example.coordinator.dto.TransferRequestDto;
import com.example.coordinator.service.GlobalTxCoordinator;
import com.example.coordinator.service.SagaOrchestrator;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestTemplate;
import com.example.coordinator.kafka.KafkaEventTracker;

@RestController
@RequestMapping("/api")
public class TransferController {
    private static final Logger log = LoggerFactory.getLogger(TransferController.class);

    @Autowired
    private GlobalTxCoordinator globalTxCoordinator;

    @Autowired
    private SagaOrchestrator sagaOrchestrator;

    @Autowired
    private KafkaTemplate<String, Object> kafkaTemplate;

    @Autowired
    private KafkaEventTracker kafkaEventTracker;

    @Autowired
    private RestTemplate restTemplate;

    private static final String SENDER_URL = "http://localhost:8081/api/sender";
    private static final String RECEIVER_URL = "http://localhost:8082/api/receiver";

    @PostMapping("/transfer/tcc")
    public ResponseEntity<Map<String, Object>> tccTransfer(@RequestBody TransferRequestDto request) {
        Long senderId = request.getSenderId();
        Long receiverId = request.getReceiverId();
        BigDecimal amount = request.getAmount();
        boolean simulateFailure = request.isSimulateFailure();

        Map<String, Object> resp = new HashMap<>();
        try {
            String txId = globalTxCoordinator.executeTccTransfer(senderId, receiverId, amount, simulateFailure);
            resp.put("success", true);
            resp.put("message", "Giao dịch Seata TCC hoàn tất thành công.");
            resp.put("txId", txId);
            return ResponseEntity.ok(resp);
        } catch (Exception e) {
            resp.put("success", false);
            resp.put("message", "Giao dịch Seata TCC thất bại: " + e.getMessage());
            return ResponseEntity.internalServerError().body(resp);
        }
    }

    @PostMapping("/transfer/at")
    public ResponseEntity<Map<String, Object>> atTransfer(@RequestBody TransferRequestDto request) {
        Long senderId = request.getSenderId();
        Long receiverId = request.getReceiverId();
        BigDecimal amount = request.getAmount();
        boolean simulateFailure = request.isSimulateFailure();

        Map<String, Object> resp = new HashMap<>();
        try {
            String txId = globalTxCoordinator.executeAtTransfer(senderId, receiverId, amount, simulateFailure);
            resp.put("success", true);
            resp.put("message", "Giao dịch Seata AT hoàn tất thành công.");
            resp.put("txId", txId);
            return ResponseEntity.ok(resp);
        } catch (Exception e) {
            resp.put("success", false);
            resp.put("message", "Giao dịch Seata AT thất bại: " + e.getMessage());
            return ResponseEntity.internalServerError().body(resp);
        }
    }

    @PostMapping("/transfer/saga")
    public ResponseEntity<Map<String, Object>> sagaTransfer(@RequestBody TransferRequestDto request) {
        Long senderId = request.getSenderId();
        Long receiverId = request.getReceiverId();
        BigDecimal amount = request.getAmount();
        boolean simulateFailure = request.isSimulateFailure();

        Map<String, Object> resp = new HashMap<>();
        try {
            String txId = sagaOrchestrator.executeSagaTransfer(senderId, receiverId, amount, simulateFailure);
            resp.put("success", true);
            resp.put("message", "Giao dịch Saga Orchestration hoàn tất thành công.");
            resp.put("txId", txId);
            return ResponseEntity.ok(resp);
        } catch (Exception e) {
            resp.put("success", false);
            resp.put("message", "Giao dịch Saga Orchestration thất bại: " + e.getMessage());
            return ResponseEntity.internalServerError().body(resp);
        }
    }

    @PostMapping("/transfer/saga-kafka")
    public ResponseEntity<Map<String, Object>> sagaKafkaTransfer(@RequestBody TransferRequestDto request) {
        Long senderId = request.getSenderId();
        Long receiverId = request.getReceiverId();
        BigDecimal amount = request.getAmount();
        boolean simulateFailure = request.isSimulateFailure();

        String txId = UUID.randomUUID().toString();
        TransferEvent event = new TransferEvent(txId, senderId, receiverId, amount, "REQUEST_START", simulateFailure);

        log.info("[COORDINATOR GATEWAY] Gửi yêu cầu chuyển tiền Kafka Saga Choreography lên topic: {}", txId);
        kafkaTemplate.send("transfer-requests", txId, event);

        Map<String, Object> resp = new HashMap<>();
        resp.put("success", true);
        resp.put("message", "Đã phát sự kiện chuyển tiền qua Kafka!");
        resp.put("txId", txId);
        return ResponseEntity.ok(resp);
    }

    @GetMapping("/accounts")
    public ResponseEntity<List<Object>> getAccounts() {
        List<Object> accounts = new ArrayList<>();
        try {
            Object sender = restTemplate.getForObject(SENDER_URL + "/account", Object.class);
            if (sender != null) accounts.add(sender);
        } catch (Exception e) {
            log.error("Lỗi lấy tài khoản Sender: {}", e.getMessage());
        }

        try {
            Object receiver = restTemplate.getForObject(RECEIVER_URL + "/account", Object.class);
            if (receiver != null) accounts.add(receiver);
        } catch (Exception e) {
            log.error("Lỗi lấy tài khoản Receiver: {}", e.getMessage());
        }

        return ResponseEntity.ok(accounts);
    }

    @GetMapping("/logs")
    public ResponseEntity<List<Map<String, Object>>> getLogs() {
        List<Map<String, Object>> allLogs = new ArrayList<>();

        try {
            List<Map<String, Object>> senderLogs = restTemplate.getForObject(SENDER_URL + "/logs", List.class);
            if (senderLogs != null) allLogs.addAll(senderLogs);
        } catch (Exception e) {
            log.error("Lỗi lấy logs từ Sender: {}", e.getMessage());
        }

        try {
            List<Map<String, Object>> receiverLogs = restTemplate.getForObject(RECEIVER_URL + "/logs", List.class);
            if (receiverLogs != null) allLogs.addAll(receiverLogs);
        } catch (Exception e) {
            log.error("Lỗi lấy logs từ Receiver: {}", e.getMessage());
        }

        // Sắp xếp logs giảm dần theo createdAt để sự kiện mới nhất lên đầu
        allLogs.sort((a, b) -> {
            Object timeA = a.get("createdAt");
            Object timeB = b.get("createdAt");
            if (timeA != null && timeB != null) {
                return timeB.toString().compareTo(timeA.toString());
            }
            return 0;
        });

        return ResponseEntity.ok(allLogs);
    }

    @GetMapping("/undologs")
    public ResponseEntity<List<Map<String, Object>>> getUndoLogs() {
        List<Map<String, Object>> allUndoLogs = new ArrayList<>();

        try {
            List<Map<String, Object>> senderUndos = restTemplate.getForObject(SENDER_URL + "/undologs", List.class);
            if (senderUndos != null) allUndoLogs.addAll(senderUndos);
        } catch (Exception e) {
            log.error("Lỗi lấy undologs từ Sender: {}", e.getMessage());
        }

        try {
            List<Map<String, Object>> receiverUndos = restTemplate.getForObject(RECEIVER_URL + "/undologs", List.class);
            if (receiverUndos != null) allUndoLogs.addAll(receiverUndos);
        } catch (Exception e) {
            log.error("Lỗi lấy undologs từ Receiver: {}", e.getMessage());
        }

        // Sắp xếp undologs theo createdAt giảm dần
        allUndoLogs.sort((a, b) -> {
            Object timeA = a.get("createdAt");
            Object timeB = b.get("createdAt");
            if (timeA != null && timeB != null) {
                return timeB.toString().compareTo(timeA.toString());
            }
            return 0;
        });

        return ResponseEntity.ok(allUndoLogs);
    }

    @GetMapping("/kafka/events")
    public ResponseEntity<List<Map<String, Object>>> getKafkaEvents() {
        return ResponseEntity.ok(kafkaEventTracker.getEventLogs());
    }

    @PostMapping("/reset")
    public ResponseEntity<Map<String, Object>> resetAll() {
        Map<String, Object> resp = new HashMap<>();
        try {
            restTemplate.postForEntity(SENDER_URL + "/reset", null, Map.class);
            restTemplate.postForEntity(RECEIVER_URL + "/reset", null, Map.class);
            kafkaEventTracker.clearLogs();
            resp.put("success", true);
            resp.put("message", "Đã reset dữ liệu tài khoản, logs và sự kiện Kafka thành công.");
            return ResponseEntity.ok(resp);
        } catch (Exception e) {
            resp.put("success", false);
            resp.put("message", "Lỗi khi reset hệ thống: " + e.getMessage());
            return ResponseEntity.internalServerError().body(resp);
        }
    }
}
