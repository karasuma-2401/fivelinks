# Họa Men — Cờ Gốm Ngũ Liên (Compose Multiplatform)

[![Kotlin](https://img.shields.io/badge/Kotlin-2.4.0-blue.svg?logo=kotlin)](https://kotlinlang.org)
[![Compose Multiplatform](https://img.shields.io/badge/Compose%20Multiplatform-1.11.1-purple.svg)](https://www.jetbrains.com/lp/compose-multiplatform/)
[![Ktor](https://img.shields.io/badge/Ktor-3.5.0-orange.svg?logo=ktor)](https://ktor.io)
[![ONNX Runtime](https://img.shields.io/badge/ONNX%20Runtime-1.22.0-blue.svg)](https://onnxruntime.ai/)

**Họa Men** (Cờ Gốm Ngũ Liên) là trò chơi board game chiến thuật đa nền tảng lấy cảm hứng từ **gốm Hoa Lam & Tam Thái Chu Đậu – Bát Tràng thế kỷ XV**, kết hợp bộ **104 thẻ mẫu Tứ Quý** (*Hoa Mai · Hoa Cúc · Lá Trúc · Tán Tùng*) với bàn gốm 10×10 để tạo chuỗi **Ngũ Liên** (5 quân liên tiếp).

Ứng dụng được xây dựng bằng **Kotlin Multiplatform** và **Compose Multiplatform** nhắm tới **Android**, **Web (Wasm / JS)**, **Desktop (JVM)**, **iOS** và **Backend Ktor (Netty + PostgreSQL)**.

---

## ✨ Điểm nổi bật của Họa Men 2.0

- **Bản sắc Gốm Chu Đậu thuần Việt:**
  - Ba chất men tùy chọn: **Hoa Lam** (Men Tro Trấu sáng), **Men Ngọc** (Lý–Trần thanh nhã) và **Trà Đêm** (bàn trà gỗ gụ tối).
  - Bộ thẻ **Tứ Quý** vẽ tay (*Hoa Mai, Hoa Cúc, Lá Trúc, Tán Tùng*) thay thế hoàn toàn bài Tây, kèm thẻ quyền năng **Phóng Bút** (đặt tự do) và **Rạn Men** (gỡ quân đối thủ bằng búa gốm).
  - Bộ **Tam Quý** (`1 Độc Bản · 11 Trân · 12 Kiệt`) có hoa văn riêng (*Bổ Ô*, *Băng Cánh Sen*, *vảy cá Chu Đậu*) và cơ chế cộng **`+1 Hỏa Lực Lò Nung`** trong chế độ Hỏa Biến.
- **Hai chế độ luật chơi:**
  - **Cổ Điển:** Giữ trọn nhịp đấu chiến thuật lập 2 đường Ngũ Liên.
  - **Hỏa Biến (Chiến Thuật):** Tích lũy **Hỏa Lực Lò Nung**, **Phối Men** (ghép 2 thẻ để chế tác Phóng Bút / Rạn Men) và kích hoạt **Hỏa Biến** quét bàn cờ.
- **Đấu trí AI & Đấu Trực Tuyến 1v1:**
  - **Lõi AI Hybrid (AlphaZero-like):** Kết hợp `TacticalEngine`, MCTS Determinization (`SearchEngine`), `HeuristicEvaluator` và mô hình học sâu **ONNX Runtime** với 3 cấp độ Dễ / Vừa / Khó.
  - **Sảnh Trực Tuyến 1v1 (Protocol `1.4`):** Phòng mã gốm 6 ký tự, đồng hồ lượt, tự động khôi phục kết nối, tái đấu nhanh.
  - **Lục Phẩm Lò Gốm & Mã Chuyển Hồ Sơ:** Bảng vinh danh ELO Toàn Cầu xác minh phía máy chủ (**Phôi Đất → Men Tro → Men Rạn → Hoa Lam → Men Ngọc → Tam Thái**), **Mã Chuyển Hồ Sơ** dùng chung 1 hồ sơ giữa Điện thoại & Web, và thống kê **Luyện Tập Với AI (Cục Bộ)**.

---

## 📁 Cấu trúc Dự án

> Lưu ý kỹ thuật: Để bảo toàn dữ liệu người chơi đã cài đặt và giữ ổn định hạ tầng deploy hiện hữu, mã định danh package Kotlin (`com.karasuma.fivelinks.fivelinks_cmp`), Gradle project (`fivelinks_cmp`) và tên dịch vụ cloud (`fivelinks-server`, `fivelinks-game`) được giữ nguyên làm định danh nội bộ.

```
fivelinks-cmp/
├── app/                      # Ứng dụng giao diện người dùng (Compose Multiplatform)
│   ├── shared/               # UI Chu Đậu & Logic dùng chung (Android, iOS, Desktop, Web)
│   ├── androidApp/           # Entry point cho ứng dụng Android
│   ├── desktopApp/           # Entry point cho ứng dụng Desktop (JVM)
│   ├── iosApp/               # Entry point cho ứng dụng iOS (SwiftUI wrapper)
│   └── webApp/               # Entry point cho ứng dụng Web (WasmJs & Js — Vercel)
├── core/                     # Lõi dùng chung cho toàn bộ hệ thống (KMP)
│   ├── domain/               # Luật chơi Họa Men, bàn gốm 10×10, Tứ Quý/Tam Quý, Ngũ Liên
│   ├── ai/                   # AI Engine: Tactical, MCTS Determinization, Heuristic, ONNX Inference
│   └── protocol/             # Giao thức truyền tin Client-Server (Protocol 1.4 JSON)
├── server/                   # Backend Ktor Server (Netty + Neon PostgreSQL — Render)
├── ml/                       # Machine Learning: Huấn luyện PyTorch, xuất mô hình ONNX
└── docs/                     # Tài liệu luật chơi, kiến trúc AI, giao thức và vận hành
```

---

## 📖 Tài liệu Tham khảo

- [📜 Luật chơi Họa Men (Cổ Điển & Hỏa Biến)](./docs/GAME-RULES.md)
- [🗺️ Lộ trình phát triển sản phẩm (Roadmap)](./docs/ROADMAP.md)
- [🤖 Tài liệu Hệ thống AI & Kiến trúc AlphaZero](./docs/AI-DOCUMENTATION.md)
- [📘 Hướng dẫn Triển khai & Tự học AI Core](./docs/AI-GUIDE.md)
- [🌐 Hợp đồng Giao tiếp & Giao thức Mạng (Protocol)](./docs/protocol.md)
- [🔌 Hướng dẫn Chạy thử Online khi Phát triển](./docs/online-dev.md)
- [⚙️ Hướng dẫn Vận hành & Triển khai Máy chủ](./docs/SERVER_OPERATIONS.md)
- [✅ Danh mục Kiểm tra Phát hành (Release Checklist)](./docs/RELEASE_CHECKLIST.md)

---

## 🚀 Hướng dẫn Cài đặt & Chạy Dự án

### Yêu cầu Tiên quyết (Prerequisites)

- **JDK 17 hoặc JDK 21** (Khuyến nghị JDK 21).
- **Android Studio** (Ladybug / Koala hoặc mới hơn) kèm Android SDK 36.
- **Xcode** (nếu muốn build & chạy iOS trên macOS).
- **Node.js & Trình duyệt hiện đại** (hỗ trợ WebAssembly GC nếu chạy Wasm).

### 1. Chạy Backend Server (Ktor)

Khởi động Ktor HTTP + WebSocket server tại `http://localhost:8080`:

```bash
./gradlew :server:run
```

Kiểm tra nhanh:
- Health check: `GET http://localhost:8080/health` (`Health OK`)
- Readiness & Metrics: `GET /health/readiness`, `GET /metrics`
- Phiên bản giao thức: `GET http://localhost:8080/protocol/version` (`1.4`)
- Bảng vinh danh & Hồ sơ: `GET /api/leaderboard`, `POST /api/profile/register`, `POST /api/profile/verify`
- API nước đi AI: `POST http://localhost:8080/ai/move`

### 2. Chạy Ứng dụng Web (Web Browser)

```bash
# Mục tiêu Wasm (hiệu năng cao trên trình duyệt hỗ trợ Wasm GC)
./gradlew :app:webApp:wasmJsBrowserDevelopmentRun

# Mục tiêu JavaScript thuần (tương thích rộng mọi trình duyệt — mặc định trên Vercel)
./gradlew :app:webApp:jsBrowserDevelopmentRun
```

### 3. Chạy Ứng dụng Android

```bash
# Build gói APK Debug
./gradlew :app:androidApp:assembleDebug

# Cài đặt trực tiếp lên thiết bị/giả lập Android đang kết nối
./gradlew :app:androidApp:installDebug
```

### 4. Chạy Ứng dụng Desktop (JVM)

```bash
./gradlew :app:desktopApp:run
```

### 5. Chạy Ứng dụng iOS

Mở `app/iosApp/iosApp.xcodeproj` bằng Xcode trên macOS, chọn Simulator hoặc iPhone thật và bấm **Cmd + R**.

---

## 🧪 Chạy Kiểm thử (Running Tests)

```bash
# Chạy toàn bộ bộ test cốt lõi (Core, Shared UI/Online, Server)
./gradlew :core:jvmTest :app:shared:jvmTest :server:test

# Chạy riêng bộ kiểm thử AI Regression (đảm bảo bot luôn bắt nước thắng/chặn)
./gradlew :core:jvmTest --tests "com.karasuma.fivelinks.fivelinks_cmp.ai.AiRegressionTest"

# Chạy đấu trường benchmark AI (Arena: Hybrid vs Heuristic)
./gradlew :core:jvmTest --tests "com.karasuma.fivelinks.fivelinks_cmp.ai.AiBenchmarkArenaTest"
```

---

## 🧠 Huấn luyện & Phát triển AI (Machine Learning)

1. **Sinh dữ liệu Self-Play từ Engine Kotlin:**
   ```bash
   ./gradlew :core:jvmTest --tests "com.karasuma.fivelinks.fivelinks_cmp.ai.SelfPlayRunnerTest" -Dselfplay.run=true -Dselfplay.games=1000
   ```
   Dữ liệu được lưu tại `ml/data/selfplay_dataset.jsonl`.

2. **Huấn luyện mô hình PyTorch:**
   ```bash
   cd ml/train
   python train.py
   ```

3. **Xuất mô hình sang ONNX:**
   ```bash
   python export_onnx.py
   ```
   File `model_v1.onnx` sau đó được đồng bộ vào `core/src/jvmMain/resources/models/` và `core/src/androidMain/resources/models/`.
