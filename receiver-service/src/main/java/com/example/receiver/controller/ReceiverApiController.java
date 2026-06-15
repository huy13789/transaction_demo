package com.example.receiver.controller;

import com.example.receiver.entity.Account;
import com.example.receiver.entity.TransactionLog;
import com.example.receiver.entity.UndoLog;
import com.example.receiver.repository.AccountRepository;
import com.example.receiver.repository.TransactionLogRepository;
import com.example.receiver.repository.UndoLogRepository;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/receiver")
public class ReceiverApiController {

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private TransactionLogRepository logRepository;

    @Autowired
    private UndoLogRepository undoLogRepository;

    @GetMapping("/account")
    public ResponseEntity<Account> getAccount() {
        Account receiver = accountRepository.findById(2L).orElseThrow();
        return ResponseEntity.ok(receiver);
    }

    @GetMapping("/logs")
    public List<TransactionLog> getLogs() {
        return logRepository.findAllByOrderByIdDesc();
    }

    @GetMapping("/undologs")
    public List<UndoLog> getUndoLogs() {
        return undoLogRepository.findAllByOrderByIdDesc();
    }

    // ================= TCC ENDPOINTS =================

    @PostMapping("/tcc/try")
    public ResponseEntity<Map<String, Object>> tccTry(@RequestBody Map<String, Object> body) {
        String txId = body.get("txId").toString();
        BigDecimal amount = new BigDecimal(body.get("amount").toString());
        Long senderId = Long.valueOf(body.get("senderId").toString());
        boolean simulateFailure = Boolean.TRUE.equals(body.get("simulateFailure"));

        if (simulateFailure) {
            throw new RuntimeException("Giả lập lỗi hệ thống ở phía người nhận (Receiver Service) trong pha TRY!");
        }

        TransactionLog tryLog = new TransactionLog(
                txId, "GLOBAL_TCC", "TRY", senderId, 2L, amount, "PENDING",
                "Try (Receiver): Đăng ký nhận chuyển khoản " + amount + " VND nháp (Chưa cộng vào ví)."
        );
        logRepository.save(tryLog);

        Map<String, Object> resp = new HashMap<>();
        resp.put("success", true);
        return ResponseEntity.ok(resp);
    }

    @PostMapping("/tcc/confirm")
    public ResponseEntity<Map<String, Object>> tccConfirm(@RequestBody Map<String, Object> body) {
        String txId = body.get("txId").toString();
        BigDecimal amount = new BigDecimal(body.get("amount").toString());
        Long senderId = Long.valueOf(body.get("senderId").toString());

        Account receiver = accountRepository.findById(2L).orElseThrow();
        receiver.addDirect(amount);
        accountRepository.save(receiver);

        TransactionLog confirmLog = new TransactionLog(
                txId, "GLOBAL_TCC", "CONFIRM", senderId, 2L, amount, "SUCCESS",
                "Confirm (Receiver): Cộng tiền chính thức " + amount + " VND vào tài khoản khả dụng cho " + receiver.getOwnerName()
        );
        logRepository.save(confirmLog);

        Map<String, Object> resp = new HashMap<>();
        resp.put("success", true);
        return ResponseEntity.ok(resp);
    }

    @PostMapping("/tcc/cancel")
    public ResponseEntity<Map<String, Object>> tccCancel(@RequestBody Map<String, Object> body) {
        String txId = body.get("txId").toString();
        BigDecimal amount = new BigDecimal(body.get("amount").toString());
        Long senderId = Long.valueOf(body.get("senderId").toString());

        TransactionLog cancelLog = new TransactionLog(
                txId, "GLOBAL_TCC", "CANCEL", senderId, 2L, amount, "CANCELLED",
                "Cancel (Receiver): Hủy bỏ giao dịch nhận tiền tạm thời."
        );
        logRepository.save(cancelLog);

        Map<String, Object> resp = new HashMap<>();
        resp.put("success", true);
        return ResponseEntity.ok(resp);
    }

    // ================= SEATA AT ENDPOINTS =================

    @PostMapping("/at/execute")
    public ResponseEntity<Map<String, Object>> atExecute(@RequestBody Map<String, Object> body) {
        String txId = body.get("txId").toString();
        BigDecimal amount = new BigDecimal(body.get("amount").toString());
        Long senderId = Long.valueOf(body.get("senderId").toString());
        boolean simulateFailure = Boolean.TRUE.equals(body.get("simulateFailure"));

        Account receiver = accountRepository.findById(2L).orElseThrow();

        // Ghi nhận Before Image
        UndoLog undoLog = new UndoLog(txId, senderId, BigDecimal.ZERO, 2L, receiver.getActiveBalance(), amount, "UNCOMMITTED");
        undoLogRepository.save(undoLog);

        // Cộng tiền ví khả dụng trực tiếp
        receiver.addDirect(amount);
        accountRepository.save(receiver);

        TransactionLog execLog = new TransactionLog(
                txId, "SEATA_AT", "EXECUTE", senderId, 2L, amount, "SUCCESS",
                "AT Phase 1 (Receiver): Cộng trực tiếp " + amount + " VND. Ghi Before Image vào undo_logs."
        );
        logRepository.save(execLog);

        if (simulateFailure) {
            throw new RuntimeException("Giả lập lỗi hệ thống ở Pha 1 của Seata AT tại đầu nhận!");
        }

        Map<String, Object> resp = new HashMap<>();
        resp.put("success", true);
        return ResponseEntity.ok(resp);
    }

    @PostMapping("/at/commit")
    public ResponseEntity<Map<String, Object>> atCommit(@RequestBody Map<String, Object> body) {
        String txId = body.get("txId").toString();
        
        UndoLog undoLog = undoLogRepository.findByTransactionId(txId).orElseThrow();
        undoLog.setStatus("COMMITTED");
        undoLogRepository.save(undoLog);

        TransactionLog commitLog = new TransactionLog(
                txId, "SEATA_AT", "COMMIT", undoLog.getSenderId(), 2L, undoLog.getAmount(), "SUCCESS",
                "AT Phase 2 (Global Commit - Receiver): Cam kết thành công. Chuyển undo_log sang COMMITTED."
        );
        logRepository.save(commitLog);

        Map<String, Object> resp = new HashMap<>();
        resp.put("success", true);
        return ResponseEntity.ok(resp);
    }

    @PostMapping("/at/rollback")
    public ResponseEntity<Map<String, Object>> atRollback(@RequestBody Map<String, Object> body) {
        String txId = body.get("txId").toString();
        
        UndoLog undoLog = undoLogRepository.findByTransactionId(txId).orElseThrow();
        Account receiver = accountRepository.findById(2L).orElseThrow();
        
        receiver.setActiveBalance(undoLog.getReceiverBeforeBalance());
        accountRepository.save(receiver);

        undoLog.setStatus("ROLLED_BACK");
        undoLogRepository.save(undoLog);

        TransactionLog rollbackLog = new TransactionLog(
                txId, "SEATA_AT", "ROLLBACK", undoLog.getSenderId(), 2L, undoLog.getAmount(), "CANCELLED",
                "AT Phase 2 (Global Rollback - Receiver): Hoàn nguyên ví nhận về " + undoLog.getReceiverBeforeBalance() + " VND từ Before Image."
        );
        logRepository.save(rollbackLog);

        Map<String, Object> resp = new HashMap<>();
        resp.put("success", true);
        return ResponseEntity.ok(resp);
    }

    // ================= SAGA ORCHESTRATION ENDPOINTS =================

    @PostMapping("/saga/deposit")
    public ResponseEntity<Map<String, Object>> sagaDeposit(@RequestBody Map<String, Object> body) {
        String txId = body.get("txId").toString();
        BigDecimal amount = new BigDecimal(body.get("amount").toString());
        Long senderId = Long.valueOf(body.get("senderId").toString());
        boolean simulateFailure = Boolean.TRUE.equals(body.get("simulateFailure"));

        if (simulateFailure) {
            throw new RuntimeException("Giả lập lỗi hệ thống ở phía người nhận (Receiver Service) trong luồng SAGA!");
        }

        Account receiver = accountRepository.findById(2L).orElseThrow();
        receiver.addDirect(amount);
        accountRepository.save(receiver);

        TransactionLog logEntry = new TransactionLog(
                txId, "SAGA", "ACTION", senderId, 2L, amount, "SUCCESS",
                "Action (Receiver): Đã cộng trực tiếp " + amount + " VND vào tài khoản của " + receiver.getOwnerName()
        );
        logRepository.save(logEntry);

        Map<String, Object> resp = new HashMap<>();
        resp.put("success", true);
        return ResponseEntity.ok(resp);
    }

    // ================= SYSTEM CONTROL ENDPOINTS =================

    @PostMapping("/reset")
    public ResponseEntity<Map<String, Object>> resetData() {
        logRepository.deleteAll();
        undoLogRepository.deleteAll();
        accountRepository.deleteAll();
        
        accountRepository.save(new Account(2L, "Trần Thị B (Người Nhận)", new BigDecimal("500000.00"), BigDecimal.ZERO));
        
        Map<String, Object> resp = new HashMap<>();
        resp.put("success", true);
        return ResponseEntity.ok(resp);
    }
}
