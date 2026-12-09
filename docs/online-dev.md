# Chạy thử chơi Online — Họa Men (Môi trường Phát triển)

> Server chạy trên laptop hoặc cloud Render (`wss://fivelinks-server.onrender.com/ws`), app debug cục bộ có thể kết nối tới `ws://localhost:8080/ws` (`ServerConfig.DEV_URL`).

## 1. Bật server

```bash
./gradlew :server:run
```

Server nghe ở cổng **8080**. Kiểm tra nhanh: mở `http://localhost:8080/health` → `Health OK`.
Dừng server bằng `Ctrl+C` trong terminal đang chạy nó.

## 2. Kết nối từ từng nền tảng

| Nền tảng | Cách kết nối |
|---|---|
| Điện thoại Android (cắm USB) | Chạy `adb reverse tcp:8080 tcp:8080`. Khi đó `localhost:8080` trên điện thoại trỏ thẳng tới laptop, không cần cùng Wi-Fi hay mở tường lửa. **Rút cáp ra cắm lại thì phải chạy lại lệnh này.** Xem danh sách: `adb reverse --list` |
| Desktop (`:app:desktopApp`) | Cùng máy với server, kết nối thẳng `localhost` |
| Web (JS / Wasm) | Trình duyệt trên cùng máy, kết nối thẳng `localhost` |

Android chỉ cho phép kết nối không mã hóa tới `localhost` / `127.0.0.1` (file `app/androidApp/src/main/res/xml/network_security_config.xml`). Mọi địa chỉ khác vẫn bắt buộc mã hóa (`wss://`).

### URL theo môi trường

- **Android debug:** mặc định `ws://localhost:8080/ws`, phù hợp với `adb reverse`.
- **Android debug trên staging:** truyền `-PonlineDebugServerUrl=wss://staging.example.com/ws` khi build.
- **Android release:** CI phải truyền `-PonlineReleaseServerUrl=wss://play.example.com/ws`. Nếu bỏ trống, nút kết nối bị khóa và báo lỗi cấu hình thay vì thử `localhost` trong bản phát hành.
- **Desktop:** truyền JVM property `-Dhoamen.serverUrl=wss://…/ws` hoặc environment `HOAMEN_SERVER_URL` (vẫn hỗ trợ tương thích ngược `-Dfivelinks.serverUrl` và `FIVELINKS_SERVER_URL`).
- **iOS:** `Configuration/Config.xcconfig` đặt `ONLINE_SERVER_URL`; cấu hình Release phải thay bằng `wss://…/ws` trước distribution.
- **Web/Wasm:** sửa `<meta name="fivelinks-server-url">` trong `app/webApp/src/webMain/resources/index.html` thành `wss://…/ws` trước khi publish (hiện trỏ mặc định tới `wss://fivelinks-server.onrender.com/ws`). Chỉ trang chạy tại `localhost` mới được phép dùng `ws://`.

### Link và QR mời phòng

- Android dùng `-PonlineShareWebUrl=https://…`, Desktop dùng `HOAMEN_SHARE_WEB_URL` (fallback `FIVELINKS_SHARE_WEB_URL`), iOS dùng build setting `ALLIANCE_SHARE_WEB_URL`. Địa chỉ này cần trỏ tới bản Web (`https://fivelinks-game.vercel.app`) sử dụng cùng backend với app native.
- Bản Web tạo link và QR từ địa chỉ đang mở. Người nhận có thể chơi ngay trên Web hoặc chọn **Mở trong ứng dụng** để mở qua scheme tương thích `fivelinks://open`.
- Trên localhost, link QR mở được từ thiết bị chỉ khi thiết bị đó truy cập được host Web tương ứng. Dùng cùng địa chỉ Web có thể truy cập từ thiết bị khi kiểm tra QR liên máy.

`ServerConfig.validationError()` chỉ chấp nhận URL `ws://` hoặc `wss://` kết thúc bằng `/ws`.

## 3. Các lớp phía app (`app/shared/.../online/`)

| Lớp | Vai trò |
|---|---|
| `OnlineClient` | WebSocket tới server: gửi `Hello`, ping 10 giây/lần, im lặng quá 25 giây coi như mất kết nối, **tự nối lại** (chờ 1, 2, 4, 8 rồi 10 giây/lần) kèm `sessionToken` để server trả về đúng phòng |
| `ConnectionState` | `Offline` → `Connecting` → `Connected` / `Reconnecting(lần thử, chờ bao lâu)` / `UpdateRequired` (server khác phiên bản chính) |
| `OnlineSession` | Theo dõi tin nhắn server thành `OnlineState`: kết nối, phòng, ván (`PlayerView` + bàn cờ), đồng hồ lượt, đối thủ rớt mạng, kết quả, lỗi (tiếng Việt). Thao tác: `createRoom`, `joinRoom`, `submitMove`, `leaveRoom`, `requestRematch` |
| `OnlineGameController` | Cho màn chơi hiện có (`GameScreen`) điều khiển ván online: chọn bài trên máy, nước đi gửi lên server |
| `OnlineLobbyScreen` | Nhập tên, kết nối, tạo phòng/chọn luật, vào phòng bằng mã, chờ đối thủ và báo trạng thái socket |
| `OnlineProfileStore` | Lưu tên và opaque session token để Android/iOS/Desktop/Web có thể vào lại server sau lifecycle/process restart |

Chế độ offline (`GameViewModel`, đấu AI / 2 người một máy) **không đổi**; cả hai cùng dùng logic chọn bài trong `CardSelection.kt` và cùng triển khai `GameController`.

## 4. Kiểm thử

- `./gradlew :app:shared:jvmTest`: test logic online với kết nối giả, và test **đầu-cuối** (`OnlineEndToEndTest`) chạy server thật trong test: 2 người chơi tạo/vào phòng, đi nước, một người bị cắt mạng rồi tự nối lại, rời phòng.
- `./gradlew :server:test`: luật phòng chơi phía server.

## 5. Đã hoàn thành trong P0

- Menu có lựa chọn **Online** → nhập tên → kết nối → tạo hoặc vào phòng.
- Lobby hiển thị mã phòng, luật, người chơi, lỗi từ server và trạng thái reconnect.
- Khi server gửi `GameSnapshot`, app chuyển vào `GameScreen` qua `OnlineGameController`.
- Màn chơi online luôn hiển thị tay bài của người xem, khóa input ngoài lượt, hiển thị đồng hồ lượt/reconnect đối thủ và hỗ trợ rematch.
- Rời lobby hoặc trận online gửi `LeaveRoom` trước khi đóng socket, để đối thủ không phải chờ hết reconnect grace period.

## 6. P1 đã triển khai

- Android debug/release dùng URL riêng theo Gradle property; Desktop nhận URL qua JVM property hoặc environment; Web/Wasm lấy URL từ thẻ meta trong artifact web.
- Tên và opaque reconnect token được lưu trong app-private Android storage, iOS UserDefaults, Java Preferences trên Desktop hoặc browser local storage. `OnlineClient` xóa token khi server báo `SESSION_EXPIRED`.
- `App` pause socket khi Android vào nền và resume khi quay lại. Sau process restart, người chơi vào Online sẽ kết nối bằng token đã lưu để server khôi phục room còn hạn.

## 7. Sẽ làm ở các giai đoạn sau

- **P1 ngoài source:** provisioning staging/production thật và kiểm thử reconnect/lifecycle trên thiết bị thật.
- Khi thêm tài khoản, chuyển credential Android/iOS sang Keystore/Keychain và Web sang secure HttpOnly cookie; opaque guest token hiện không được dùng như credential tài khoản.
- **P4:** rate limit, giới hạn số phòng, observability và triển khai server production.
