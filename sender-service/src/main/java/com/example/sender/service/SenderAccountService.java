package com.example.sender.service;

import com.example.sender.dto.TransferEvent;

public interface SenderAccountService {
    void deductForSaga(TransferEvent event);
    void compensateForSaga(TransferEvent event);
}
