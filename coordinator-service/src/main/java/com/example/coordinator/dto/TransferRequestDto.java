package com.example.coordinator.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import java.math.BigDecimal;

@Schema(description = "Yêu cầu chuyển tiền")
public class TransferRequestDto {

    @Schema(description = "ID người gửi", example = "1")
    private Long senderId;

    @Schema(description = "ID người nhận", example = "2")
    private Long receiverId;

    @Schema(description = "Số tiền chuyển", example = "50000")
    private BigDecimal amount;

    @Schema(description = "Giả lập lỗi ở người nhận để kiểm tra rollback/compensate", example = "false")
    private boolean simulateFailure;

    public TransferRequestDto() {}

    public TransferRequestDto(Long senderId, Long receiverId, BigDecimal amount, boolean simulateFailure) {
        this.senderId = senderId;
        this.receiverId = receiverId;
        this.amount = amount;
        this.simulateFailure = simulateFailure;
    }

    public Long getSenderId() {
        return senderId;
    }

    public void setSenderId(Long senderId) {
        this.senderId = senderId;
    }

    public Long getReceiverId() {
        return receiverId;
    }

    public void setReceiverId(Long receiverId) {
        this.receiverId = receiverId;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public boolean isSimulateFailure() {
        return simulateFailure;
    }

    public void setSimulateFailure(boolean simulateFailure) {
        this.simulateFailure = simulateFailure;
    }
}
