# Hướng dẫn Vận hành, Triển khai và Xử lý Sự cố Máy chủ Họa Men

Tài liệu này cung cấp toàn bộ hướng dẫn cấu hình, vận hành, bảo trì, triển khai production/staging và quy trình xử lý sự cố cho máy chủ `server` của **Họa Men** (Ktor 3 + WebSocket + Neon PostgreSQL, tên dịch vụ cloud: `fivelinks-server`).

---

## 1. Tổng quan Kiến trúc

- **Framework:** Ktor Server (Netty Engine) + Kotlinx Coroutines.
- **Giao thức:**
  - HTTP REST: Health check (`/health`, `/health/liveness`, `/health/readiness`), Metrics (`/metrics`), Protocol Version (`/protocol/version` — hiện tại `1.4`), Bảng Vinh Danh & Mã Chuyển Hồ Sơ (`/api/leaderboard`, `/api/profile/register`, `/api/profile/verify`), AI Move (`/ai/move`).
  - CORS & Preflight (`OPTIONS`): Kiểm tra theo `ALLOWED_ORIGINS` để Web client trên Vercel (`https://fivelinks-game.vercel.app`) gọi REST & WebSocket an toàn.
  - WebSocket: `/ws` — Giao tiếp realtime hai chiều dạng văn bản khung JSON (dùng `ProtocolJson`).
- **Mô hình Trạng thái:** Toàn bộ trạng thái ván đấu (`GameState`) được quản lý tập trung và an toàn trên RAM máy chủ thông qua Mutex. Người chơi chỉ nhận `PlayerView` (ẩn bài của đối thủ và deck cọc rút).

---

## 2. Bảng Biến Môi trường (Environment Variables)

| Biến môi trường | Kiểu dữ liệu | Mặc định | Mô tả |
|---|---|---|---|
| `PORT` | Integer | `8080` | Cổng lắng nghe HTTP & WebSocket. Tiêu chuẩn trên Cloud Run / Heroku / Container. |
| `HOST` | String | `0.0.0.0` | Địa chỉ mạng bind socket. |
| `LOG_LEVEL` | String | `INFO` | Mức log hệ thống (`TRACE`, `DEBUG`, `INFO`, `WARN`, `ERROR`). |
| `ALLOWED_ORIGINS` | String | `*` | Danh sách origin WebSocket và HTTP Alliance, phân tách bằng dấu phẩy. Đặt origin Web thực tế khi triển khai. Client native có thể kết nối mà không gửi Origin header. |
| `MAX_ROOMS` | Integer | `1000` | Số phòng chơi đồng thời tối đa. Vượt quá ngưỡng sẽ phản hồi `SERVER_BUSY`. |
| `MAX_SESSIONS` | Integer | `5000` | Số phiên người chơi tối đa trên RAM trước khi từ chối bắt tay mới. |
| `MAX_ALLIANCE_SPECTATORS` | Integer | `16` | Số khán giả được giữ chỗ mỗi phòng Alliance. Dùng `0` để tắt nhận khán giả. |
| `DATABASE_URL` | Secret | Trống | URL PostgreSQL dùng chung cho leaderboard và Alliance. Role trong URL cần quyền tạo bảng và đọc/ghi. |
| `NEON_DATABASE_URL` | Secret | Trống | Dùng nếu `DATABASE_URL` trống. |
| `ALLIANCE_REQUIRE_PERSISTENCE` | Boolean | `false` | Blueprint Render đặt `false` để tránh deadlock writer lock khi rolling-deploy không downtime. Khi `false`, server vẫn kết nối Neon cho `verified_leaderboard` và tự fallback sạch nếu journal lock đang thuộc instance cũ. |
| `ALLIANCE_REPLAY_RETENTION_DAYS` | Integer | `90` | Tên biến tương thích cũ cho thời hạn giữ payload journal và telemetry. Phải lớn hơn 0. |
| `ALLIANCE_DATABASE_JDBC_URL` | String | Trống | Ghi đè tùy chọn khi cần chỉ định kết nối Direct riêng cho Alliance. |
| `ALLIANCE_DATABASE_USER` | String | Trống | Tài khoản dùng khi thiết lập URL JDBC ghi đè. |
| `ALLIANCE_DATABASE_PASSWORD` | Secret | Trống | Mật khẩu dùng khi thiết lập URL JDBC ghi đè. |
| `TURN_TIME_SECONDS` | Long | `60` | Thời gian tối đa (giây) cho một lượt đánh trước khi hệ thống tự động bỏ lượt (`Pass`). |
| `RECONNECT_GRACE_SECONDS`| Long | `60` | Thời gian ân hạn (giây) chờ người chơi kết nối lại trước khi xử thua (`FORFEIT_DISCONNECTED`). |
| `WAITING_ROOM_TTL_MINUTES`| Long | `10` | Thời gian sống (phút) của phòng đang chờ đối thủ trước khi tự hủy (`RoomCloseReason.EXPIRED`). |
| `IDLE_SESSION_TTL_MINUTES`| Long | `30` | Thời gian dọn dẹp các session rác không có kết nối socket và không ở trong phòng. |
| `RATE_LIMIT_ENABLED` | Boolean | `true` | Bật/tắt bộ giới hạn tần suất yêu cầu. |
| `RATE_LIMIT_PER_MINUTE` | Integer | `300` | Giới hạn số thông điệp mỗi phút trên mỗi kết nối/session. |
| `MOVE_RATE_LIMIT_PER_SECOND`| Integer | `30` | Giới hạn cho nước đi theo từng giây. |

### Migration và khôi phục Alliance

Trên Render, giữ `DATABASE_URL` hoặc `NEON_DATABASE_URL` đã có trong trang **Environment** của dịch vụ. Khi tạo dịch vụ mới bằng Blueprint, điền URL Neon vào `DATABASE_URL` và origin Web vào `ALLOWED_ORIGINS`. Cả hai được đánh dấu `sync: false`. [Tài liệu biến môi trường Render](https://render.com/docs/configure-environment-variables)

Leaderboard và Alliance dùng chung database. Khi URL Neon có hostname với hậu tố `-pooler` trong endpoint ID, journal Alliance tự dùng hostname Direct tương ứng để giữ khóa theo phiên. Nếu dùng pooler khác, cấu hình URL Direct qua `ALLIANCE_DATABASE_JDBC_URL` cùng tài khoản và mật khẩu tương ứng. URL ghi đè đã cấu hình được ưu tiên cho Alliance. [Tài liệu kết nối Neon](https://neon.com/docs/connect/connection-pooling)

Journal giữ một khóa writer PostgreSQL theo phiên trong suốt vòng đời máy chủ. Khi thay thế một bản đang giữ khóa trên Render, cần một cửa sổ bảo trì có thể dừng hẳn instance cũ trước khi boot bản mới. Deploy tự động có thể khởi động hai phiên bản cùng lúc và bản mới sẽ báo `Alliance journal already has a writer`. [Cách Render chuyển instance khi deploy](https://render.com/docs/deploys)

1. Dừng nhận phòng mới và chờ các ván đang chạy hoàn tất trước khi nâng cấp. Sao lưu PostgreSQL bằng `pg_dump -Fc` và kiểm tra bản sao có thể phục hồi vào database thử bằng `pg_restore`.
2. Chạy test journal trên database thử. Bản mới áp V001–V007 trong transaction lúc khởi động, sau khi lấy khóa writer. Dùng một tiến trình writer cho mỗi database.
3. Kiểm tra `/health/readiness` trả `allianceHistoryEnabled: true`, `/protocol/version` trả ít nhất 1.3, rồi tạo phòng 2v2, cho bốn người sẵn sàng và kiểm tra một lượt Tiếp sức. Kiểm tra TLS và origin Web trước khi mở cho người chơi.
4. Khi rollback, giữ nguyên database mới để bảo toàn ledger và kết quả. Khôi phục bản sao vào database khác nếu phiên bản server cũ yêu cầu schema cũ. Tránh đổi database khi còn phòng đang chơi.
5. Nếu server bị dừng giữa ván, bản mới giữ các mốc đã commit và chốt `ABORTED_SERVER`. Ván đó nằm ngoài thống kê thắng/thua/hòa. Credential khách dùng để kết nối lại danh tính.

Theo quyết định ngày 03/12/2026, Replay, thử thách và Best-of-3 đã được gỡ. Các API `/replays` và `/challenges` trả `404`. Cấu hình `bestOfThree=true` từ client cũ bị từ chối. Migration V003–V005 và các cột cũ tiếp tục có trong lịch sử schema để database đã triển khai có thể nâng cấp.

### Thời hạn lưu dữ liệu

V006 cho phép xóa payload riêng sau thời hạn lưu. Job chạy khi server khởi động và mỗi giờ. Mỗi transaction xử lý tối đa 100 trận kết thúc và 1.000 sự kiện telemetry cũ. Nếu còn đủ một batch, job tiếp tục sau một giây. Khóa hàng trận bảo vệ dữ liệu trong lúc dọn. JDBC chạy ngoài khóa registry phòng.

Job xóa snapshot, sự kiện chi tiết có bài, biên nhận thao tác và payload thử thách legacy đã hết hạn. Kết quả, người tham gia, metadata phiên bản và thống kê được giữ. Trận đang chơi có đầy đủ dữ liệu để tiếp tục xử lý. Bộ đếm `allianceReplaysExpired` trong `/metrics` mang tên tương thích cũ và ghi số trận đã dọn payload.

Giá trị mặc định 90 ngày có hiệu lực khi deploy bản này. Có thể đặt `ALLIANCE_REPLAY_RETENTION_DAYS` trước khi deploy để chọn thời hạn phù hợp. Payload đã bị dọn cần bản sao database trước khi dọn để đọc lại khi điều tra sự cố. Lưu giữ backup theo chính sách của môi trường triển khai.

### Telemetry vòng chơi

V007 lưu sự kiện vào `alliance_product_events` trong cùng PostgreSQL. Sự kiện lượt, góp/dùng/trả Tiếp sức, timeout và kết thúc được ghi trong transaction journal với ID chống trùng. Các sự kiện vào sảnh, reconnect và tái đấu đi qua hàng đợi tối đa 128 mục. Tutorial gửi qua `/api/alliance/events`, giới hạn body 4 KiB và 120 yêu cầu/phút/địa chỉ nguồn. Client thử gửi lại một lần với cùng event ID. Việc gửi telemetry có thể thất bại khi offline.

Mỗi dòng mới có nguồn `server` hoặc `client`, build ID, ruleset/version, loại sự kiện và ngữ cảnh `LIVE` hoặc `TUTORIAL`. Build CI dùng Git SHA, build client thủ công dùng `appReleaseVersion` khi được truyền, còn build cục bộ mặc định là `development`. Sự kiện có định dạng chỉ chứa metadata được cho phép. Dữ liệu do client báo được nhận diện bằng cột `source` khi phân tích.

Có thể đối chiếu vòng chơi theo build và ngữ cảnh bằng truy vấn sau.

```sql
SELECT build_id, ruleset_id, ruleset_version, source, context, name, count(*)
FROM alliance_product_events
GROUP BY build_id, ruleset_id, ruleset_version, source, context, name
ORDER BY build_id, context, name;
```

---

## 3. Các Điểm cuối Giám sát (Observability Endpoints)

### `GET /health/liveness`
- **Mục đích:** Kubernetes/Docker liveness probe kiểm tra tiến trình server còn sống hay đã deadlock.
- **Phản hồi:** `200 OK`
  ```json
  { "status": "UP" }
  ```

### `GET /health/readiness`
- **Mục đích:** Load balancer kiểm tra server đã sẵn sàng nhận kết nối mới hay đang quá tải / đang tắt máy.
- **Phản hồi khi khỏe:** `200 OK`
  ```json
  {
    "status": "UP",
    "uptimeSeconds": 3600,
    "activeRooms": 14,
    "activeSessions": 32,
    "maxRooms": 1000,
    "maxSessions": 5000,
    "isShuttingDown": false
  }
  ```
- **Phản hồi khi quá tải hoặc đang bảo trì:** `503 Service Unavailable`
  ```json
  {
    "status": "SHUTTING_DOWN",
    "uptimeSeconds": 7200,
    "activeRooms": 0,
    "activeSessions": 0,
    "maxRooms": 1000,
    "maxSessions": 5000,
    "isShuttingDown": true
  }
  ```

### `GET /metrics`
- **Mục đích:** Thu thập số liệu vận hành phục vụ Prometheus hoặc monitoring dashboard.
- **Phản hồi:** `200 OK`
  ```json
  {
    "status": "UP",
    "uptimeSeconds": 3600,
    "activeRooms": 14,
    "activeSessions": 32,
    "maxRooms": 1000,
    "maxSessions": 5000,
    "totalRoomsCreated": 142,
    "totalGamesFinished": 128,
    "totalMovesSubmitted": 3840,
    "totalRateLimitHits": 2,
    "isShuttingDown": false,
    "jvmFreeMemoryMb": 180,
    "jvmTotalMemoryMb": 256,
    "jvmMaxMemoryMb": 512,
    "availableProcessors": 4
  }
  ```

---

## 4. Hướng dẫn Đóng gói & Triển khai Docker

### 4.1. Build Image Docker
Từ thư mục gốc dự án:
```bash
docker build -f server/Dockerfile -t hoamen-server:latest .
```

### 4.2. Khởi chạy Container
```bash
docker run -d \
  --name hoamen-server \
  -p 8080:8080 \
  -e PORT=8080 \
  -e LOG_LEVEL=INFO \
  -e ALLOWED_ORIGINS="https://fivelinks-game.vercel.app,http://localhost:8080" \
  hoamen-server:latest
```

### 4.3. Docker Compose mẫu
```yaml
version: '3.8'
services:
  hoamen-server:
    image: hoamen-server:latest
    restart: unless-stopped
    ports:
      - "8080:8080"
    environment:
      - PORT=8080
      - LOG_LEVEL=INFO
      - ALLOWED_ORIGINS=*
      - MAX_ROOMS=2000
      - MAX_SESSIONS=8000
      - RATE_LIMIT_ENABLED=true
    deploy:
      resources:
        limits:
          memory: 512M
          cpus: '1.0'
```

---

## 5. Cấu hình Reverse Proxy (Caddy / Nginx)

### Caddyfile (Tự động HTTPS + WSS)
```caddy
fivelinks.app {
    reverse_proxy 127.0.0.1:8080 {
        # Ktor websockets cần giữ connection mở
        transport http {
            keepalive 120s
        }
    }
}
```

### Nginx
```nginx
server {
    listen 443 ssl http2;
    server_name api.fivelinks.app;

    ssl_certificate /etc/letsencrypt/live/api.fivelinks.app/fullchain.pem;
    ssl_certificate_key /etc/letsencrypt/live/api.fivelinks.app/privkey.pem;

    location / {
        proxy_pass http://127.0.0.1:8080;
        proxy_http_version 1.1;
        proxy_set_header Upgrade $http_upgrade;
        proxy_set_header Connection "upgrade";
        proxy_set_header Host $host;
        proxy_set_header X-Real-IP $remote_addr;
        proxy_set_header X-Forwarded-For $proxy_add_x_forwarded_for;
        proxy_set_header X-Forwarded-Proto $scheme;

        # WebSocket timeouts
        proxy_read_timeout 120s;
        proxy_send_timeout 120s;
    }
}
```

---

## 6. Chính sách Khởi động lại Máy chủ & Tắt máy An toàn (Graceful Shutdown)

- Khi tiến trình nhận tín hiệu `SIGTERM` hoặc `SIGINT`, Ktor kích hoạt sự kiện `ApplicationStopping`.
- `GameServer.shutdown()` được gọi tự động:
  1. Đổi cờ `isShuttingDown = true`. Điểm cuối `/health/readiness` lập tức chuyển sang trả về `503 Service Unavailable`, báo cho Load Balancer ngừng điều hướng kết nối mới tới pod này.
  2. Gửi thông điệp `ServerMessage.RoomClosed(reason = SERVER_SHUTDOWN)` tới toàn bộ các phòng đang hoạt động.
  3. Ứng dụng client nhận được thông báo này sẽ hiển thị thông điệp *"Máy chủ đang bảo trì hoặc khởi động lại"* và đưa người chơi về màn hình chính một cách êm đẹp.
  4. Đóng toàn bộ socket kết nối sau khi xả hàng đợi tin nhắn.

---

## 7. Quy trình Rollback

Nếu phiên bản mới phát sinh lỗi hồi quy nghiêm trọng:
1. **Kiểm tra trạng thái pod/container:**
   ```bash
   curl -i http://localhost:8080/health/readiness
   ```
2. **Kích hoạt rollback phiên bản container trước:**
   ```bash
   # Nếu dùng Docker tag:
   docker stop hoamen-server
   docker rm hoamen-server
   docker run -d --name hoamen-server -p 8080:8080 hoamen-server:v2.0.0-previous
   ```
3. **Xác nhận client:** Kiểm tra `/protocol/version` để đảm bảo tương thích ngược với client app đã phát hành trên các kho ứng dụng.

---

## 8. Sổ tay Xử lý Sự cố (Incident Runbook)

| Hiện tượng | Nguyên nhân có thể | Hành động khắc phục |
|---|---|---|
| Client nhận lỗi `SERVER_BUSY` khi tạo phòng | Đã đạt ngưỡng `MAX_ROOMS` (mặc định 1000) | Kiểm tra `/metrics`. Nếu là do tăng trưởng người chơi bình thường, tăng biến `MAX_ROOMS` và cấp thêm RAM cho container. |
| Client nhận lỗi `RATE_LIMITED` | Gửi thao tác hoặc đánh bài quá nhanh | Kiểm tra log cảnh báo `Rate limit exceeded`. Client tự động hiển thị thông báo yêu cầu thử lại sau vài giây. |
| Trình duyệt web bị đóng kết nối WebSocket ngay lập tức (`VIOLATED_POLICY`) | `ALLOWED_ORIGINS` không chứa domain của web client | Thêm domain của web app vào biến `ALLOWED_ORIGINS` (vd: `ALLOWED_ORIGINS="https://myweb.com"`). |
| Trận đấu bị xử thua do đứt mạng dù kết nối lại sớm | Thời gian `RECONNECT_GRACE_SECONDS` quá ngắn | Mặc định là 60s. Trên môi trường mạng 3G/4G chập chờn, có thể tăng lên 90s hoặc 120s qua env var. |
| Container bị OOMKilled bởi hệ điều hành | Bộ nhớ RAM vượt ngưỡng gán cho Docker | Khởi chạy JVM với `-Xmx384m` hoặc tăng hạn ngạch bộ nhớ container lên ít nhất 512MB. |

