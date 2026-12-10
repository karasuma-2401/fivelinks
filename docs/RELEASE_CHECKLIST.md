# Quy trình Phát hành và Danh mục Kiểm tra Chất lượng — Họa Men

Tài liệu này định nghĩa tiêu chuẩn phát hành sản phẩm, các cổng kiểm soát chất lượng (Quality Gates), quy trình tạo bản dựng đa nền tảng và quyết định Go/No-Go cho **Họa Men (Cờ Gốm Ngũ Liên)**.

---

## 1. Chiến lược Đánh số Phiên bản (Versioning Strategy)

- **Semantic Versioning:** `MAJOR.MINOR.PATCH`
  - `MAJOR`: Thay đổi phá vỡ giao thức (`ProtocolVersion.MAJOR`), cấu trúc bàn gốm hoặc luật chơi cốt lõi không tương thích ngược.
  - `MINOR`: Tính năng mới tương thích ngược (cơ chế Tam Quý / Hỏa Lực mới, bổ sung màn hình, cải tiến UI/UX).
  - `PATCH`: Sửa lỗi, tối ưu hiệu năng, tinh chỉnh AI heuristic.
- **Android Version Code:** Tăng tuần tự theo quy tắc `MAJOR * 10000 + MINOR * 100 + PATCH` (vd: `2.0.1` → `20001`).

---

## 2. Cổng Kiểm soát Chất lượng Tiền Phát hành (Pre-Release Quality Gates)

Trước khi gắn thẻ release (`git tag vX.Y.Z`), mọi tiêu chí sau **bắt buộc** phải đạt:

- [ ] **Toàn bộ Test Suite xanh (100% Pass):**
  ```bash
  ./gradlew :core:jvmTest :app:shared:jvmTest :server:test --no-daemon --console=plain
  ```
- [ ] **Biên dịch thử toàn bộ các target đa nền tảng:**
  - [ ] Desktop JAR: `./gradlew :app:desktopApp:jvmJar`
  - [ ] Android Debug APK: `./gradlew :app:androidApp:assembleDebug`
  - [ ] Web Browser Distribution: `./gradlew :app:webApp:jsBrowserDistribution :app:webApp:wasmJsBrowserDistribution`
  - [ ] Server Image: `docker build -f server/Dockerfile -t hoamen-server:latest .`
- [ ] **Kiểm tra an toàn bí mật (Secret Isolation):**
  - [ ] Không có file `.jks`, `.keystore`, `keystore.properties`, hoặc token cá nhân trong git commit (`git status` và `git log -p -n 5` sạch).
  - [ ] GitHub Actions có `KEYSTORE_BASE64`, `KEYSTORE_PASSWORD`, `KEY_ALIAS` và `KEY_PASSWORD` nếu phát hành APK ký chính thức. Dùng file `HoaMen-android-release.apk` để phân phối. File có hậu tố `-debug` và `-unsigned` phục vụ kiểm thử.

Workflow lấy phiên bản Android từ tag `vMAJOR.MINOR.PATCH`. Với build thủ công, truyền `-PappReleaseVersion=MAJOR.MINOR.PATCH`. Đặt `HOAMEN_SHARE_WEB_URL` trong GitHub Actions Variables để APK release chia sẻ link qua bản Web dùng cùng backend (`https://hoamen.vercel.app`).

---

## 3. Danh mục Kiểm thử Khói Thủ công (Manual Smoke Test Checklist)

### 3.1. Thiết bị Android thật
- [ ] Mở ứng dụng lần đầu: Menu Chu Đậu hiển thị sắc nét (*Hoa Lam* / *Men Ngọc* / *Trà Đêm*), font *Thư Pháp Giao Long* và nút **Hướng dẫn** hoạt động mượt.
- [ ] Vào ván mới (khi tắt *Giảm chuyển động*): Hiệu ứng xòe 7 mặt lưng thẻ sứ Chu Đậu *vảy cá* và lật sóng 3D hiển thị rõ ràng; chồng thẻ lưng sứ xuất hiện cạnh `THẺ MẪU`.
- [ ] Chế độ **Hỏa Biến**: Đánh thẻ **Tam Quý** (`1 Độc Bản`, `11 Trân`, `12 Kiệt`) cộng đúng `+1 Hỏa Lực Lò Nung`, hiển thị thông báo và hiệu ứng lửa lò.
- [ ] Thử **Phối Men**, **Rạn Men** (búa gốm) và lập **Ngũ Liên** (nét bút lông nối 5 quân): Không giật lag khung hình.
- [ ] Thoát ra menu chính giữa trận: Thẻ tiếp tục ván đấu hiển thị đúng trạng thái và khôi phục trọn vẹn.
- [ ] Chuyển đổi 3 chất men **Hoa Lam / Men Ngọc / Trà Đêm**: Tương phản văn bản và ô bàn gốm rõ nét ở cả 3 chế độ.
- [ ] Tắt/Bật tùy chọn **Âm thanh**, **Rung**, **Giảm chuyển động**: Ứng dụng tôn trọng đầy đủ cài đặt.
- [ ] Chế độ **Sảnh Trực Tuyến 1v1**: Tạo phòng, nhập mã phòng từ máy khác, đánh bài, ngắt mạng 10s rồi bật lại → khôi phục tự động; kết thúc trận cập nhật ELO trong **Bảng Vinh Danh — Lục Phẩm Lò Gốm**.

### 3.2. Môi trường Trình duyệt Web (Chrome, Edge, Safari, Firefox)
- [ ] Khởi chạy Web (`https://hoamen.vercel.app/`), màn hình splash icon **Họa Men** tải nhanh, không lỗi font hay vỡ layout canvas.
- [ ] Kiểm tra chọn thẻ, ký hiệu **Tứ Quý / Tam Quý**, **Phóng Bút** và **Rạn Men**, tương phản ô đích ở cả 3 giao diện men.
- [ ] F5 (Reload) trang web: Cài đặt, ván cờ dở dang và thống kê **Luyện Tập AI Cục Bộ** được nạp lại nguyên vẹn từ `localStorage`.
- [ ] Kiểm tra **Bảng Vinh Danh** & **Mã Chuyển Hồ Sơ** (`POST /api/profile/register`, `POST /api/profile/verify`): Không gặp lỗi CORS/preflight.
- [ ] Kết nối WebSocket `/ws` qua giao thức an toàn `wss://` không bị chặn bởi CORS/Origin policy.

### 3.3. Desktop (Windows / macOS / Linux)
- [ ] Cửa sổ tiêu đề **"Họa Men - Cờ Gốm Ngũ Liên"** co giãn tự do (Responsive): Khi kéo rộng màn hình ngang (>= 760dp), giao diện tự chuyển sang chế độ 2 cột thích ứng.
- [ ] Hỗ trợ điều hướng bàn phím: Phím Tab di chuyển tiêu điểm (`focus`), phím Space/Enter để kích hoạt nút hoặc chọn quân cờ.

---

## 4. Chính sách Quyền riêng tư & Bảo mật Dữ liệu (Privacy & Data Governance)

- **Không thu thập dữ liệu nhạy cảm:** Họa Men không yêu cầu đăng ký email, số điện thoại, mật khẩu hay quyền truy cập danh bạ/vị trí.
- **Danh tính Nghệ Nhân & Mã Chuyển Hồ Sơ:** Thiết bị lưu mã hồ sơ ẩn danh cục bộ. Người chơi có thể tự chủ sao chép **Mã Chuyển Hồ Sơ** để dùng chung 1 hồ sơ ELO giữa Điện thoại và Web.
- **Xác minh phía máy chủ:** Điểm ELO **Lục Phẩm Lò Gốm** chỉ được ghi nhận bởi máy chủ sau khi kết thúc ván Online 1v1 hợp lệ; thành tích đấu AI được lưu cục bộ riêng trên thiết bị.

### 4.1. Tài nguyên giao diện

Khi đóng gói từ workspace đã từng build với tài nguyên bị đổi tên/gỡ, chạy `./gradlew :app:shared:clean :app:androidApp:clean :app:webApp:clean` trước lượt build phát hành để đảm bảo không còn tài nguyên dư thừa trong APK và Web bundle.

---

## 5. Quy trình Đánh giá Go / No-Go

| Vai trò | Trách nhiệm kiểm tra | Tiêu chí Go |
|---|---|---|
| **Tech Lead / Core Dev** | Code review, test coverage, static analysis | Toàn bộ PR được merge, không có cảnh báo nghiêm trọng, test pass 100%. |
| **QA / Tester** | Smoke test trên thiết bị thật, kiểm tra mạng yếu | Không phát sinh Crash (P0), không kẹt luồng (Deadlock), khôi phục offline/online tốt. |
| **Release Engineer** | Pipeline CI/CD, Signing, Deploy Render/Vercel | CI sinh artifact `HoaMen-*` tự động, Render health check xanh, Web Vercel tải ổn định. |

**Quyết định:** Nếu có bất kỳ lỗi P0/P1 nào chưa được giải quyết, kích hoạt lệnh **NO-GO** và hoãn phát hành để sửa chữa.

---

## 6. Mẫu Ghi chú Phát hành (Release Notes / Changelog)

```markdown
## Họa Men - Phiên bản [X.Y.Z] - [YYYY-MM-DD]

### Tính năng mới
- Giao diện gốm Hoa Lam & Tam Thái Chu Đậu với 3 chất men (Hoa Lam, Men Ngọc, Trà Đêm) và bộ thẻ Tứ Quý vẽ tay.
- Cơ chế Tam Quý (1 Độc Bản · 11 Trân · 12 Kiệt) thưởng +1 Hỏa Lực Lò Nung và đồ họa khung gốm riêng biệt.
- Hiệu ứng xòe 7 mặt lưng sứ Chu Đậu, bút lông nối Ngũ Liên và búa gốm Rạn Men.
- Bảng Vinh Danh Lục Phẩm Lò Gốm xác minh phía máy chủ, Mã Chuyển Hồ Sơ đa thiết bị và thống kê Luyện Tập Với AI cục bộ.

### Cải tiến & Tối ưu
- Tối ưu kích thước tài nguyên hình ảnh đa nền tảng và đồng bộ độ tương phản chế độ Trà Đêm.
- Nâng cấp CORS, xử lý rolling-deploy an toàn trên Render và khôi phục kết nối WebSocket mượt mà.
```
