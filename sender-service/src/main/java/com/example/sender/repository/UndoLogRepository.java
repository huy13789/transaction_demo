package com.example.sender.repository;

import com.example.sender.entity.UndoLog;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface UndoLogRepository extends JpaRepository<UndoLog, Long> {
    Optional<UndoLog> findByTransactionId(String transactionId);
    List<UndoLog> findAllByOrderByIdDesc();
}
