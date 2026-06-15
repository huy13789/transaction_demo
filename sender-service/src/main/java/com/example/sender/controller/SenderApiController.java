package com.example.sender.controller;

import com.example.sender.entity.Account;
import com.example.sender.entity.TransactionLog;
import com.example.sender.entity.UndoLog;
import com.example.sender.repository.AccountRepository;
import com.example.sender.repository.TransactionLogRepository;
import com.example.sender.repository.UndoLogRepository;
import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/sender")
public class SenderApiController {

    @Autowired
    private AccountRepository accountRepository;

    @Autowired
    private TransactionLogRepository logRepository;

    @Autowired
    private UndoLogRepository undoLogRepository;

    @GetMapping("/account")
    public ResponseEntity<Account> getAccount() {
        Account sender = accountRepository.findById(1L).orElseThrow();
        return ResponseEntity.ok(sender);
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
        Long receiverId = Long.valueOf(body.get("receiverId").toString());

        Account sender = accountRepository.findById(1L).orElseThrow();
        sender.freezeMoney(amount);
        accountRepository.save(sender);

        TransactionLog tryLog = new TransactionLog(
                txId, "GLOBAL_TCC", "TRY", 1L, receiverId, amount, "PENDING",
                "Try (Sender): Đã tạm khóa " + amount + " VND từ tài khoản " + sender.getOwnerName()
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
        Long receiverId = Long.valueOf(body.get("receiverId").toString());

        Account sender = accountRepository.findById(1L).orElseThrow();
        sender.confirmFreeze(amount);
        accountRepository.save(sender);

        TransactionLog confirmLog = new TransactionLog(
                txId, "GLOBAL_TCC", "CONFIRM", 1L, receiverId, amount, "SUCCESS",
                "Confirm (Sender): Khấu trừ vĩnh viễn " + amount + " VND đã đóng băng của " + sender.getOwnerName()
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
        Long receiverId = Long.valueOf(body.get("receiverId").toString());

        Account sender = accountRepository.findById(1L).orElseThrow();
        sender.cancelFreeze(amount);
        accountRepository.save(sender);

        TransactionLog cancelLog = new TransactionLog(
                txId, "GLOBAL_TCC", "CANCEL", 1L, receiverId, amount, "CANCELLED",
                "Cancel (Sender): Hủy khóa tiền, hoàn lại " + amount + " VND về ví khả dụng cho " + sender.getOwnerName()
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
        Long receiverId = Long.valueOf(body.get("receiverId").toString());

        Account sender = accountRepository.findById(1L).orElseThrow();

        // Ghi nhận Before Image
        UndoLog undoLog = new UndoLog(txId, 1L, sender.getActiveBalance(), receiverId, BigDecimal.ZERO, amount, "UNCOMMITTED");
        undoLogRepository.save(undoLog);

        sender.deductDirect(amount);
        accountRepository.save(sender);

        TransactionLog execLog = new TransactionLog(
                txId, "SEATA_AT", "EXECUTE", 1L, receiverId, amount, "SUCCESS",
                "AT Phase 1 (Sender): Trừ ví gửi trực tiếp " + amount + " VND. Ghi Before Image vào undo_logs."
        );
        logRepository.save(execLog);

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
                txId, "SEATA_AT", "COMMIT", 1L, undoLog.getReceiverId(), undoLog.getAmount(), "SUCCESS",
                "AT Phase 2 (Global Commit - Sender): Cam kết. Chuyển undo_log sang COMMITTED."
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
        Account sender = accountRepository.findById(1L).orElseThrow();
        
        sender.setActiveBalance(undoLog.getSenderBeforeBalance());
        accountRepository.save(sender);

        undoLog.setStatus("ROLLED_BACK");
        undoLogRepository.save(undoLog);

        TransactionLog rollbackLog = new TransactionLog(
                txId, "SEATA_AT", "ROLLBACK", 1L, undoLog.getReceiverId(), undoLog.getAmount(), "CANCELLED",
                "AT Phase 2 (Global Rollback - Sender): Hoàn nguyên số dư gửi về " + undoLog.getSenderBeforeBalance() + " VND từ Before Image."
        );
        logRepository.save(rollbackLog);

        Map<String, Object> resp = new HashMap<>();
        resp.put("success", true);
        return ResponseEntity.ok(resp);
    }

    // ================= SAGA ORCHESTRATION ENDPOINTS =================

    @PostMapping("/saga/deduct")
    public ResponseEntity<Map<String, Object>> sagaDeduct(@RequestBody Map<String, Object> body) {
        String txId = body.get("txId").toString();
        BigDecimal amount = new BigDecimal(body.get("amount").toString());
        Long receiverId = Long.valueOf(body.get("receiverId").toString());

        Account sender = accountRepository.findById(1L).orElseThrow();
        sender.deductDirect(amount);
        accountRepository.save(sender);

        TransactionLog logEntry = new TransactionLog(
                txId, "SAGA", "ACTION", 1L, receiverId, amount, "SUCCESS",
                "Action (Sender): Đã khấu trừ trực tiếp " + amount + " VND từ tài khoản của " + sender.getOwnerName()
        );
        logRepository.save(logEntry);

        Map<String, Object> resp = new HashMap<>();
        resp.put("success", true);
        return ResponseEntity.ok(resp);
    }

    @PostMapping("/saga/compensate")
    public ResponseEntity<Map<String, Object>> sagaCompensate(@RequestBody Map<String, Object> body) {
        String txId = body.get("txId").toString();
        BigDecimal amount = new BigDecimal(body.get("amount").toString());
        Long receiverId = Long.valueOf(body.get("receiverId").toString());

        Account sender = accountRepository.findById(1L).orElseThrow();
        sender.addDirect(amount);
        accountRepository.save(sender);

        TransactionLog compensateLog = new TransactionLog(
                txId, "SAGA", "COMPENSATE", 1L, receiverId, amount, "COMPENSATED",
                "Compensate (Sender): Cộng hoàn trả " + amount + " VND cho " + sender.getOwnerName() + " do tiến trình sau bị lỗi."
        );
        logRepository.save(compensateLog);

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
        
        accountRepository.save(new Account(1L, "Nguyễn Văn A (Người Gửi)", new BigDecimal("1000000.00"), BigDecimal.ZERO));
        
        Map<String, Object> resp = new HashMap<>();
        resp.put("success", true);
        return ResponseEntity.ok(resp);
    }
}
