package com.example.coordinator.kafka;

import com.example.coordinator.dto.TransferEvent;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class KafkaEventTracker {
    private static final Logger log = LoggerFactory.getLogger(KafkaEventTracker.class);

    private final List<Map<String, Object>> eventLogs = new CopyOnWriteArrayList<>();

    @KafkaListener(topics = {"transfer-requests", "transfer-events"}, groupId = "coordinator-group")
    public void listenAll(TransferEvent event) {
        log.info("[KAFKA EVENT TRACKER] Nhận event: {} - Type: {}", event.getTransactionId(), event.getEventType());
        Map<String, Object> trackerLog = new HashMap<>();
        trackerLog.put("transactionId", event.getTransactionId());
        trackerLog.put("senderId", event.getSenderId());
        trackerLog.put("receiverId", event.getReceiverId());
        trackerLog.put("amount", event.getAmount());
        trackerLog.put("eventType", event.getEventType());
        trackerLog.put("simulateFailure", event.isSimulateFailure());
        trackerLog.put("timestamp", LocalDateTime.now().toString());
        eventLogs.add(trackerLog);
    }

    public List<Map<String, Object>> getEventLogs() {
        return new ArrayList<>(eventLogs);
    }

    public void clearLogs() {
        eventLogs.clear();
    }
}
