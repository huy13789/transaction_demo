package com.example.receiver.service;

import com.example.receiver.dto.TransferEvent;

public interface ReceiverAccountService {
    void depositForSaga(TransferEvent event);
}
