package com.example.receiver.repository;

import com.example.receiver.entity.TransactionLog;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface TransactionLogRepository extends JpaRepository<TransactionLog, Long> {
    List<TransactionLog> findAllByOrderByIdDesc();
}
