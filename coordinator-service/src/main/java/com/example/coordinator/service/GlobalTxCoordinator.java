package com.example.coordinator.service;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

@Service
public class GlobalTxCoordinator {
    private static final Logger log = LoggerFactory.getLogger(GlobalTxCoordinator.class);

    @Autowired
    private RestTemplate restTemplate;

    private static final String SENDER_URL = "http://localhost:8081/api/sender";
    private static final String RECEIVER_URL = "http://localhost:8082/api/receiver";

    /**
     * Thực hiện TCC chuyển tiền qua các Microservices bằng REST
     */
    public String executeTccTransfer(Long senderId, Long receiverId, BigDecimal amount, boolean simulateReceiverFailure) {
        String txId = UUID.randomUUID().toString();
        log.info("[GLOBAL TX TCC] Bắt đầu điều phối với ID: {}", txId);

        try {
            // 1. Pha Try - Sender
            log.info("[GLOBAL TX TCC] Gọi TRY đến Sender (8081)...");
            Map<String, Object> senderTry = new HashMap<>();
            senderTry.put("txId", txId);
            senderTry.put("amount", amount);
            senderTry.put("receiverId", receiverId);
            restTemplate.postForEntity(SENDER_URL + "/tcc/try", senderTry, Map.class);

            // 2. Pha Try - Receiver
            log.info("[GLOBAL TX TCC] Gọi TRY đến Receiver (8082)...");
            Map<String, Object> receiverTry = new HashMap<>();
            receiverTry.put("txId", txId);
            receiverTry.put("amount", amount);
            receiverTry.put("senderId", senderId);
            receiverTry.put("simulateFailure", simulateReceiverFailure);
            restTemplate.postForEntity(RECEIVER_URL + "/tcc/try", receiverTry, Map.class);

            // 3. Confirm Phase (thành công)
            log.info("[GLOBAL TX TCC] Pha TRY thành công ở cả 2 service. Kích hoạt CONFIRM...");
            Map<String, Object> senderConfirm = new HashMap<>();
            senderConfirm.put("txId", txId);
            senderConfirm.put("amount", amount);
            senderConfirm.put("receiverId", receiverId);
            restTemplate.postForEntity(SENDER_URL + "/tcc/confirm", senderConfirm, Map.class);

            Map<String, Object> receiverConfirm = new HashMap<>();
            receiverConfirm.put("txId", txId);
            receiverConfirm.put("amount", amount);
            receiverConfirm.put("senderId", senderId);
            restTemplate.postForEntity(RECEIVER_URL + "/tcc/confirm", receiverConfirm, Map.class);

            log.info("[GLOBAL TX TCC] Hoàn tất Confirm thành công.");
            
        } catch (Exception e) {
            log.error("[GLOBAL TX TCC] Phát hiện lỗi ở pha TRY: {}. Kích hoạt CANCEL...", e.getMessage());
            
            // 4. Cancel Phase (thất bại)
            try {
                Map<String, Object> senderCancel = new HashMap<>();
                senderCancel.put("txId", txId);
                senderCancel.put("amount", amount);
                senderCancel.put("receiverId", receiverId);
                restTemplate.postForEntity(SENDER_URL + "/tcc/cancel", senderCancel, Map.class);
            } catch (Exception ex) {
                log.error("[GLOBAL TX TCC] Lỗi khi huỷ bỏ ở Sender!", ex);
            }

            try {
                Map<String, Object> receiverCancel = new HashMap<>();
                receiverCancel.put("txId", txId);
                receiverCancel.put("amount", amount);
                receiverCancel.put("senderId", senderId);
                restTemplate.postForEntity(RECEIVER_URL + "/tcc/cancel", receiverCancel, Map.class);
            } catch (Exception ex) {
                log.error("[GLOBAL TX TCC] Lỗi khi huỷ bỏ ở Receiver!", ex);
            }
            throw e;
        }

        return txId;
    }

    /**
     * Thực hiện Seata AT chuyển tiền qua các Microservices bằng REST
     */
    public String executeAtTransfer(Long senderId, Long receiverId, BigDecimal amount, boolean simulateReceiverFailure) {
        String txId = UUID.randomUUID().toString();
        log.info("[GLOBAL TX AT] Bắt đầu điều phối với ID: {}", txId);

        try {
            // 1. Phase 1 - Execute Sender
            log.info("[GLOBAL TX AT] Gọi Execute đến Sender (8081)...");
            Map<String, Object> senderExec = new HashMap<>();
            senderExec.put("txId", txId);
            senderExec.put("amount", amount);
            senderExec.put("receiverId", receiverId);
            restTemplate.postForEntity(SENDER_URL + "/at/execute", senderExec, Map.class);

            // 2. Phase 1 - Execute Receiver
            log.info("[GLOBAL TX AT] Gọi Execute đến Receiver (8082)...");
            Map<String, Object> receiverExec = new HashMap<>();
            receiverExec.put("txId", txId);
            receiverExec.put("amount", amount);
            receiverExec.put("senderId", senderId);
            receiverExec.put("simulateFailure", simulateReceiverFailure);
            restTemplate.postForEntity(RECEIVER_URL + "/at/execute", receiverExec, Map.class);

            // 3. Phase 2 - Commit
            log.info("[GLOBAL TX AT] Phase 1 thành công. Kích hoạt COMMIT...");
            Map<String, Object> senderCommit = new HashMap<>();
            senderCommit.put("txId", txId);
            restTemplate.postForEntity(SENDER_URL + "/at/commit", senderCommit, Map.class);

            Map<String, Object> receiverCommit = new HashMap<>();
            receiverCommit.put("txId", txId);
            restTemplate.postForEntity(RECEIVER_URL + "/at/commit", receiverCommit, Map.class);

            log.info("[GLOBAL TX AT] Hoàn tất Commit thành công.");

        } catch (Exception e) {
            log.error("[GLOBAL TX AT] Phát hiện lỗi ở Phase 1: {}. Kích hoạt ROLLBACK...", e.getMessage());

            // 4. Phase 2 - Rollback (Undo Log)
            try {
                Map<String, Object> senderRollback = new HashMap<>();
                senderRollback.put("txId", txId);
                restTemplate.postForEntity(SENDER_URL + "/at/rollback", senderRollback, Map.class);
            } catch (Exception ex) {
                log.error("[GLOBAL TX AT] Lỗi khi Rollback ở Sender!", ex);
            }

            try {
                Map<String, Object> receiverRollback = new HashMap<>();
                receiverRollback.put("txId", txId);
                restTemplate.postForEntity(RECEIVER_URL + "/at/rollback", receiverRollback, Map.class);
            } catch (Exception ex) {
                log.error("[GLOBAL TX AT] Lỗi khi Rollback ở Receiver!", ex);
            }
            throw e;
        }

        return txId;
    }
}
