package com.example.receiver.repository;

import com.example.receiver.entity.UndoLog;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface UndoLogRepository extends JpaRepository<UndoLog, Long> {
    Optional<UndoLog> findByTransactionId(String transactionId);
    List<UndoLog> findAllByOrderByIdDesc();
}
