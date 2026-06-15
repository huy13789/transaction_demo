# Demo Giao Dịch Phân Tán (Distributed Transactions Microservices Demo)

Dự án này mô phỏng và so sánh **4 cơ chế giao dịch phân tán** phổ biến trong kiến trúc Microservices thông qua ví dụ chuyển tiền giữa hai tài khoản ngân hàng độc lập:
1. **Seata TCC** (Đồng bộ - 2PC với đóng băng tài nguyên)
2. **Seata AT** (Đồng bộ - 2PC tự động hoàn nguyên qua Before Image `undo_log`)
3. **Saga Orchestration** (Đồng bộ qua Nhạc trưởng gọi REST API)
4. **Saga Choreography** (Bất đồng bộ hướng sự kiện qua Apache Kafka)

---

## 🛠️ Kiến Trúc Các Dịch Vụ (Microservices)

Hệ thống được chia làm 3 dịch vụ độc lập chạy trên các cổng khác nhau:
1. **`coordinator-service` (Port `8080`)**: Cổng kết nối (API Gateway), phục vụ UI Dashboard và chứa các bộ điều phối tập trung (TCC Coordinator, AT Coordinator, Saga Orchestrator). Tích hợp **Embedded Kafka Broker** (Port `9092`).
2. **`sender-service` (Port `8081`)**: Quản lý Account 1 (Nguyễn Văn A - Người Gửi) trên DB H2 riêng biệt (`jdbc:h2:mem:sender_db`).
3. **`receiver-service` (Port `8082`)**: Quản lý Account 2 (Trần Thị B - Người Nhận) trên DB H2 riêng biệt (`jdbc:h2:mem:receiver_db`).

---

## 📋 Yêu Cầu Hệ Thống

- **Hệ điều hành**: Windows (để chạy các script PowerShell).
- **Java**: JDK 17 (đã cấu hình biến môi trường `JAVA_HOME`).
- **Maven**: Tự động tải xuống phiên bản `3.9.6` trong thư mục `.maven` khi chạy script khởi động.

---

## 🚀 Hướng Dẫn Khởi Chạy Hệ Thống

1. Mở PowerShell tại thư mục gốc của dự án.
2. Chạy kịch bản khởi động tự động:
   ```powershell
   ./run.ps1
   ```
   *Script sẽ tự động cài đặt Maven, biên dịch toàn bộ dự án (`mvn clean package -DskipTests`) thành các tệp executable JAR, và khởi chạy đồng thời 3 Microservices trong 3 cửa sổ console nền riêng biệt.*

3. Truy cập Dashboard giao diện Web:
   👉 **[http://localhost:8080](http://localhost:8080)** để theo dõi số dư ví, nhật ký giao dịch, và luồng sự kiện Kafka trực quan.

---

## 📖 Tài Liệu API & Thử Nghiệm API (Swagger UI)

Swagger UI đã được tích hợp đầy đủ vào từng Microservice để bạn có thể xem đặc tả OpenAPI và chạy thử trực tiếp các REST API:

- **Coordinator Service** (Port `8080`): 👉 **[http://localhost:8080/swagger-ui/index.html](http://localhost:8080/swagger-ui/index.html)**
  *(Chứa các API cổng chuyển tiền: `/api/transfer/tcc`, `/api/transfer/at`, `/api/transfer/saga`, `/api/transfer/saga-kafka`, `/api/accounts`, `/api/logs`...)*
- **Sender Service** (Port `8081`): 👉 **[http://localhost:8081/swagger-ui/index.html](http://localhost:8081/swagger-ui/index.html)**
  *(Chứa các API xử lý cục bộ đầu gửi: TCC try/confirm/cancel, AT execute/commit/rollback, Saga deduct/compensate...)*
- **Receiver Service** (Port `8082`): 👉 **[http://localhost:8082/swagger-ui/index.html](http://localhost:8082/swagger-ui/index.html)**
  *(Chứa các API xử lý cục bộ đầu nhận: TCC try/confirm/cancel, AT execute/commit/rollback, Saga deposit...)*

---

## 🗄️ Truy Cập & Xem Cơ Sở Dữ Liệu (H2 Console)

Bạn có thể đăng nhập vào cơ sở dữ liệu in-memory của từng dịch vụ bằng H2 Console trên trình duyệt để kiểm tra trạng thái các bảng (`ACCOUNT`, `TRANSACTION_LOG`, `UNDO_LOG`):

### 1. Database Người gửi (Sender DB)
- **Đường dẫn**: 👉 [http://localhost:8081/h2-console](http://localhost:8081/h2-console)
- **JDBC URL**: `jdbc:h2:mem:sender_db`
- **User Name**: `sa` | **Password**: (để trống)

### 2. Database Người nhận (Receiver DB)
- **Đường dẫn**: 👉 [http://localhost:8082/h2-console](http://localhost:8082/h2-console)
- **JDBC URL**: `jdbc:h2:mem:receiver_db`
- **User Name**: `sa` | **Password**: (để trống)
