# Họa Men — Lộ trình Phát triển Sản phẩm (Roadmap)

> Cập nhật: 10/12/2026  
> Trạng thái: **Họa Men 2.0 đã hoàn thiện và triển khai Production thực tế** — Backend Ktor + Neon PostgreSQL live trên Render (`https://fivelinks-server.onrender.com`), bản Web live trên Vercel (`https://fivelinks-game.vercel.app/`), Android APK đã kiểm chứng trên thiết bị thật, toàn bộ test suites (`:core:jvmTest`, `:app:shared:jvmTest`, `:server:test`) pass 100%.

---

## 1. Mục tiêu Sản phẩm

Phát hành trọn vẹn **Họa Men (Cờ Gốm Ngũ Liên)** đa nền tảng trên **Android**, **Web** (và biên dịch sạch cho Desktop/iOS) với:

- Trải nghiệm thẩm mỹ **gốm Hoa Lam & Tam Thái Chu Đậu thế kỷ XV** đồng bộ từ Menu, Bàn gốm, Bộ thẻ Tứ Quý/Tam Quý, hoạt ảnh bút lông & búa gốm, đến Sổ luật và Bảng Vinh Danh.
- Ba chế độ cốt lõi cho người chơi: **Đấu AI Offline** (Dễ/Vừa/Khó), **2 Người Một Máy**, và **Đấu Trực Tuyến 1v1** (Protocol `1.4`).
- Hai luật chơi: **Cổ Điển** và **Hỏa Biến** (Phối Men, Tam Quý `+1 Hỏa Lực`, Lò Nung, Tuyệt chiêu Hỏa Biến).
- Bảng Vinh Danh **Lục Phẩm Lò Gốm** xác minh phía máy chủ + **Mã Chuyển Hồ Sơ** dùng chung đa thiết bị + thống kê **Luyện Tập Với AI (Cục Bộ)**.

---

## 2. Hiện trạng đã Kiểm chứng

| Khu vực | Trạng thái | Ghi chú |
|---|---|---|
| **Domain & Luật chơi** | ✅ Hoàn tất | Bàn gốm 10×10, Ngũ Liên, Phóng Bút/Rạn Men, Phối Men, Tam Quý `+1 Hỏa Lực`, Lò Nung, Hỏa Biến — 100% có unit test. |
| **Thiết kế Chu Đậu & Tài sản vẽ tay** | ✅ Hoàn tất | 3 chất men (Hoa Lam, Men Ngọc, Trà Đêm), font *Thư Pháp Giao Long*, bộ thẻ Tứ Quý & Tam Quý, lưng thẻ *vảy cá*, hoạt ảnh xòe bài/bút lông/búa gốm. |
| **AI Offline (Hybrid MCTS + ONNX)** | ✅ Hoàn tất | `GameViewModel` dùng `AiFacadeService` chạy nền, hủy an toàn khi đổi ván, 3 cấp độ Dễ/Vừa/Khó, fallback heuristic. |
| **Lưu trữ Offline & Thống kê AI** | ✅ Hoàn tất | Tự động lưu/tiếp tục ván dở dang, lưu cài đặt, thống kê **Luyện Tập Với AI (Cục Bộ)** trên Android/Web/Desktop/iOS. |
| **Online 1v1 & Protocol 1.4** | ✅ Live Production | Sảnh trực tuyến 1v1, mã phòng 6 ký tự, đồng hồ lượt, reconnect grace period, rematch, chống cheat qua `PlayerView`. |
| **Bảng Vinh Danh & Mã Chuyển Hồ Sơ** | ✅ Live Production | Ghi ELO xác minh server vào Neon PostgreSQL (`verified_leaderboard`), 6 bậc **Lục Phẩm Lò Gốm**, CORS chuẩn cho Vercel, Mã Chuyển Hồ Sơ giữa Điện thoại & Web. |
| **Triển khai & CI/CD** | ✅ Live Production | Render (Ktor Docker + Neon PostgreSQL), Vercel (Web JS), GitHub Actions CI (`ci.yml`, `keep-alive.yml`, `release.yml`). |

---

## 3. Các Chặng đã Hoàn thành (P0 – P6)

### P0 — Multiplayer 1v1 khả dụng trong ứng dụng ✅
- Điều hướng `MENU → ONLINE_LOBBY → GAME`, tạo/vào phòng mã gốm, chọn luật Cổ Điển/Hỏa Biến, đồng hồ lượt, reconnect, rematch và rời phòng an toàn.

### P1 — Cấu hình môi trường & Vòng đời kết nối ✅
- URL kết nối theo môi trường cho Android/iOS/Desktop/Web (`wss://fivelinks-server.onrender.com/ws`), lưu tên và session token theo nền tảng, tự pause/resume WebSocket theo lifecycle.

### P2 — Đồng nhất và hoàn thiện lõi AI ✅
- Đưa `GameViewModel` qua `AiFacadeService` (Tactical + MCTS Determinization + Hybrid/ONNX), tối ưu budget Dễ/Vừa/Khó và bổ sung `AiRegressionTest`, `AiBenchmarkArenaTest`.

### P3 — Trải nghiệm Offline & Bản sắc Họa Men 2.0 ✅
- Lưu/khôi phục ván offline (`OfflineStorage`), Hướng dẫn tương tác (`TutorialScreen`), Sổ Luật Họa Men (`RulesDialog`), responsive 2 cột cho màn hình ngang/Desktop, âm thanh/rung và tùy chọn *Giảm chuyển động*.
- Tái thiết kế toàn diện sang **Gốm Hoa Lam Chu Đậu**: bộ thẻ **Tứ Quý**, **Tam Quý (`1 Độc Bản · 11 Trân · 12 Kiệt`)** với thưởng `+1 Hỏa Lực`, hiệu ứng bút lông nối Ngũ Liên, búa gốm Rạn Men và xòe bài mặt lưng sứ Chu Đậu.
- Gỡ mục *Liên Minh 2v2* khỏi Menu chính để tập trung trải nghiệm 1v1 tinh gọn.

### P4 — Máy chủ Production (Render + Neon PostgreSQL) ✅
- Biến môi trường chuẩn hóa (`OnlineConfig`), rate limiter, `/health/liveness`, `/health/readiness`, `/metrics`, graceful shutdown, Dockerfile Alpine JRE 21, xử lý rolling-deploy an toàn trên Render (`PostgresAllianceJournal.openOrNull` fallback) và CORS chuẩn cho Vercel.

### P5 — Release Engineering & Chất lượng ✅
- CI đa nền tảng (`.github/workflows/ci.yml`), workflow phát hành artifact **Họa Men** (`.github/workflows/release.yml`), cách ly keystore signing, `SerializationCompatibilityTest`, `ProductionReadinessTest` và `LeaderboardRouteTest`.

### P6 — Vinh danh Lục Phẩm & Đồng bộ Đa thiết bị ✅
- Ghi nhận ELO xác minh phía máy chủ sau mỗi trận Online 1v1 vào `verified_leaderboard`.
- Bổ sung **Mã Chuyển Hồ Sơ** (`/api/profile/register`, `/api/profile/verify`) giúp cộng dồn điểm ELO giữa Điện thoại và Web mà không cần đăng ký mật khẩu/email.
- Bổ sung bảng **Luyện Tập Với AI (Cục Bộ)** trong Hồ Sơ Nghệ Nhân.

---

## 4. Định hướng Tiếp theo (Post-2.0)

- **Ghép trận nhanh (Quick Matchmaking):** Tự động ghép hai nghệ nhân đang tìm trận Online 1v1 mà không cần trao đổi mã phòng.
- **Đào tạo lại mô hình ONNX cho toàn bộ luật Hỏa Biến 2.0:** Mở rộng `StateEncoder` & `ActionCodec` bao phủ cả Phối Men và thưởng Tam Quý `+1 Hỏa Lực`.
- **Kiểm thử & phát hành chính thức iOS App Store / Google Play:** Hoàn thiện signing, kiểm thử thực tế trên iPhone và tối ưu bộ âm thanh gốm sứ.
