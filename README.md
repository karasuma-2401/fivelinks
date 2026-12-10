<div align="center">

<img src="app/shared/src/commonMain/composeResources/drawable/chudau_hero_plate.png" alt="Họa Men — Đĩa Gốm Hoa Lam Chu Đậu" width="185" />

# Họa Men — Cờ Gốm Ngũ Liên

**Lấy gốm làm cờ · Lấy lửa định thế**  
_Trò chơi chiến thuật thẻ mẫu & bàn gốm 10×10 đa nền tảng, mang trọn bản sắc gốm Hoa Lam & Tam Thái Chu Đậu thế kỷ XV._

[![Release](https://img.shields.io/github/v/release/karasuma-2401/hoamen-cmp?label=Phi%C3%AAn%20b%E1%BA%A3n&color=153161&style=for-the-badge)](https://github.com/karasuma-2401/hoamen-cmp/releases/latest)
[![Play Web](https://img.shields.io/badge/Ch%C6%A1i%20Web-hoamen.vercel.app-A83828?style=for-the-badge)](https://hoamen.vercel.app)
[![CI](https://img.shields.io/github/actions/workflow/status/karasuma-2401/hoamen-cmp/ci.yml?branch=dev&label=CI&style=for-the-badge)](https://github.com/karasuma-2401/hoamen-cmp/actions)

[![Kotlin](https://img.shields.io/badge/Kotlin-2.4.0-245299?logo=kotlin&logoColor=white)](https://kotlinlang.org)
[![Compose Multiplatform](https://img.shields.io/badge/Compose%20Multiplatform-1.11.1-2F6D59)](https://www.jetbrains.com/lp/compose-multiplatform/)
[![Ktor](https://img.shields.io/badge/Ktor-3.5.0-7B5C47?logo=ktor&logoColor=white)](https://ktor.io)
[![ONNX Runtime](https://img.shields.io/badge/ONNX%20Runtime-1.22.0-153161)](https://onnxruntime.ai/)
[![Platforms](https://img.shields.io/badge/N%E1%BB%81n%20t%E1%BA%A3ng-Android%20%7C%20Web%20%7C%20Desktop%20%7C%20iOS-5F84B8)](#cai-dat-va-choi-ngay)

<p>
  <a href="https://hoamen.vercel.app"><strong>🌐 Chơi ngay trên Web</strong></a> ·
  <a href="https://github.com/karasuma-2401/hoamen-cmp/releases/latest"><strong>📥 Tải bản v2.0.0</strong></a> ·
  <a href="#cai-dat-va-choi-ngay"><strong>📱 Hướng dẫn Cài đặt</strong></a> ·
  <a href="#huong-dan-su-dung-va-choi-nhanh"><strong>🎮 Cách chơi nhanh</strong></a> ·
  <a href="#danh-cho-lap-trinh-vien"><strong>🛠️ Build từ Mã nguồn</strong></a>
</p>

</div>

---

## 🖼️ Giao diện Thực tế (Họa Men v2.0.0)

<div align="center">

|                                  Màn hình Chính · Hoa Lam                                   |                                      Đấu Trí & Lò Nung `3/3`                                       |                                            Phòng Trà Đêm · Lật Sóng                                            |                                     Chiến Thắng · Phượng Hoàng                                     |                                          Bảng Vinh Danh · Lục Phẩm                                          |
| :-----------------------------------------------------------------------------------------: | :------------------------------------------------------------------------------------------------: | :------------------------------------------------------------------------------------------------------------: | :------------------------------------------------------------------------------------------------: | :---------------------------------------------------------------------------------------------------------: |
| <img src="docs/screenshots/01_menu_hoa_lam.jpg" alt="Màn hình chính Họa Men" width="175" /> | <img src="docs/screenshots/02_gameplay_hoa_lam.jpg" alt="Bàn gốm Hoa Lam và Lò 3/3" width="175" /> | <img src="docs/screenshots/03_tra_dem_cardbacks.jpg" alt="Phòng Trà Đêm và xòe mặt lưng vảy cá" width="175" /> | <img src="docs/screenshots/04_victory_plate.jpg" alt="Màn hình Chiến Thắng Họa Men" width="175" /> | <img src="docs/screenshots/05_leaderboard_luc_pham.jpg" alt="Bảng Vinh Danh Lục Phẩm Lò Gốm" width="175" /> |

</div>

---

## ✨ Điểm nổi bật của Họa Men

### 1. Bộ 104 Thẻ Mẫu Tứ Quý & Quyền Năng Gốm Sứ

Họa Men thay thế hoàn toàn bài Tây bằng bộ **Tứ Quý vẽ tay** trên nền men tro trấu Chu Đậu cùng mặt lưng họa tiết _vảy cá_:

<div align="center">

| <img src="app/shared/src/commonMain/composeResources/drawable/suit_hoa_mai.png" width="44" /> | <img src="app/shared/src/commonMain/composeResources/drawable/suit_hoa_cuc.png" width="44" /> | <img src="app/shared/src/commonMain/composeResources/drawable/suit_la_truc.png" width="44" /> | <img src="app/shared/src/commonMain/composeResources/drawable/suit_tan_tung.png" width="44" /> | <img src="app/shared/src/commonMain/composeResources/drawable/art_phong_but.png" width="44" /> | <img src="app/shared/src/commonMain/composeResources/drawable/art_ran_men.png" width="44" /> | <img src="app/shared/src/commonMain/composeResources/drawable/art_card_back.png" width="38" /> |
| :-------------------------------------------------------------------------------------------: | :-------------------------------------------------------------------------------------------: | :-------------------------------------------------------------------------------------------: | :--------------------------------------------------------------------------------------------: | :--------------------------------------------------------------------------------------------: | :------------------------------------------------------------------------------------------: | :--------------------------------------------------------------------------------------------: |
|                                    **Hoa Mai**<br>_(Son)_                                     |                                    **Hoa Cúc**<br>_(Son)_                                     |                                    **Lá Trúc**<br>_(Lam)_                                     |                                    **Tán Tùng**<br>_(Lam)_                                     |                                 **Phóng Bút**<br>_(Đặt tự do)_                                 |                                **Rạn Men**<br>_(Búa gỡ quân)_                                |                                 **Lưng Vảy Cá**<br>_(Chu Đậu)_                                 |

</div>

- **Ba chất men tùy chọn:** **Men Hoa Lam** (tro trấu sáng), **Men Ngọc Lý–Trần** (xanh ngọc thanh nhã) và **Phòng Trà Đêm** (bàn gỗ gụ tối).
- **Bộ Tam Quý (`1 Độc Bản · 11 Trân · 12 Kiệt`):** Có khung hoa văn riêng (_vảy cá_, _Bổ Ô_, _Băng Cánh Sen_). Trong chế độ **Hỏa Biến**, mỗi khi đánh bất kỳ thẻ Tam Quý nào lên bàn cờ đều được cộng ngay **`+1 Hỏa Lực Lò Nung`** (tối đa `3/3`, tia lửa bùng cháy).
- **Hiệu ứng vẽ tay sống động:** Xòe 7 mặt lưng thẻ sứ _vảy cá_ lật sóng 3D khi vào ván, **Búa Gốm Rạn Men** đập vỡ quân đối thủ và **Bút Lông Hoa Lam** phẩy mực nối 5 quân **Ngũ Liên**.

### 2. Lục Phẩm Lò Gốm & Đồng bộ Đa thiết bị

Bảng vinh danh ELO Toàn Cầu xác minh trực tiếp phía máy chủ (**Protocol `1.4` · Neon PostgreSQL**), phân hạng theo 6 phẩm gốm truyền thống:

<div align="center">

| <img src="app/shared/src/commonMain/composeResources/drawable/rank_bronze.png" width="54" /> | <img src="app/shared/src/commonMain/composeResources/drawable/rank_silver.png" width="54" /> | <img src="app/shared/src/commonMain/composeResources/drawable/rank_gold.png" width="54" /> | <img src="app/shared/src/commonMain/composeResources/drawable/rank_platinum.png" width="54" /> | <img src="app/shared/src/commonMain/composeResources/drawable/rank_diamond.png" width="54" /> | <img src="app/shared/src/commonMain/composeResources/drawable/rank_grandmaster.png" width="54" /> |
| :------------------------------------------------------------------------------------------: | :------------------------------------------------------------------------------------------: | :----------------------------------------------------------------------------------------: | :--------------------------------------------------------------------------------------------: | :-------------------------------------------------------------------------------------------: | :-----------------------------------------------------------------------------------------------: |
|                                         **Phôi Đất**                                         |                                         **Men Tro**                                          |                                        **Men Rạn**                                         |                                          **Hoa Lam**                                           |                                         **Men Ngọc**                                          |                                           **Tam Thái**                                            |

</div>

---

<a id="cai-dat-va-choi-ngay"></a>

## 📥 Hướng dẫn Cài đặt & Chơi Ngay (Dành cho Người chơi)

> [!TIP]
> **Khuyến nghị trải nghiệm tốt nhất trên Mobile (Android):** Ứng dụng **Họa Men trên điện thoại** mang lại khung hình mượt mà nhất cho hiệu ứng xòe lưng sứ _vảy cá_, búa gốm Rạn Men, bút lông Ngũ Liên, âm thanh và rung phản hồi xúc giác. Phiên bản **Web (`hoamen.vercel.app`)** tiện trải nghiệm nhanh không cần cài đặt nhưng hiện **chưa được tối ưu hiệu năng tốt bằng bản Mobile**.

### 📱 1. Cài đặt trên Điện thoại Android (`.apk`) — _Khuyên dùng_

> Yêu cầu: **Android 7.0 (API 24) trở lên**.

1. Vào trang **[GitHub Releases — Họa Men v2.0.0](https://github.com/karasuma-2401/hoamen-cmp/releases/latest)**.
2. Trong mục **Assets**, tải về file **`HoaMen-android-release.apk`** _(nếu dùng bản thử nghiệm không ký, tải `HoaMen-android-debug.apk`)_.
3. Mở file `.apk` vừa tải trên điện thoại:
   - Nếu Android yêu cầu quyền bảo mật, chọn **Cài đặt → Cho phép từ nguồn này (Install unknown apps)**.
   - Bấm **Cài đặt (Install)** và mở biểu tượng **Họa Men** ngoài màn hình chính.

### 🌐 2. Chơi nhanh trên Trình duyệt Web (Không cần cài đặt)

1. Truy cập **[https://hoamen.vercel.app](https://hoamen.vercel.app)** trên Chrome, Edge, Safari hoặc Firefox.
2. Phù hợp để trải nghiệm nhanh hoặc đấu Online 1v1 chéo thiết bị; tuy nhiên để chơi lâu dài mượt nhất vẫn **nên cài bản Android Mobile**.

### 💻 3. Chạy trên Máy tính (Windows / macOS / Linux)

> Yêu cầu: Đã cài **Java Runtime / JDK 17 hoặc 21** ([Tải miễn phí Eclipse Temurin JDK 21](https://adoptium.net/)).

1. Tải đúng gói cho hệ điều hành từ **[GitHub Releases](https://github.com/karasuma-2401/hoamen-cmp/releases/latest)**:
   - Windows: `HoaMen-desktop-windows-x64.jar`
   - macOS (Apple Silicon): `HoaMen-desktop-macos-arm64.jar`
   - Linux: `HoaMen-desktop-linux-x64.jar`
2. Mở Terminal / Command Prompt tại thư mục chứa file và chạy:
   ```bash
   java -jar HoaMen-desktop-windows-x64.jar
   ```
   _(Thay tên file tương ứng với hệ điều hành của bạn.)_

---

<a id="huong-dan-su-dung-va-choi-nhanh"></a>

## 🎮 Hướng dẫn Sử dụng & Cách chơi nhanh trong 1 phút

### 1. Mục tiêu chiến thắng — Lập 2 đường Ngũ Liên

- Đánh 1 thẻ Tứ Quý trên tay để đặt quân men ngọc (Xanh Lam hoặc Đỏ Son) vào 1 trong 2 ô khớp mẫu trên bàn gốm **10×10**.
- Xếp đủ **5 quân cùng màu liên tiếp** (ngang, dọc hoặc chéo) để hoàn thành **1 đường Ngũ Liên**. **4 ô góc Hoa Cúc Lam** là ô tự do, tính chung cho cả hai phe.
- Ai hoàn thành đủ **2 đường Ngũ Liên** trước sẽ giành chiến thắng!

### 2. Làm chủ 3 kỹ năng chiến thuật (Chế độ Hỏa Biến)

| Cơ chế                    | Cách thao tác trong game                                                       | Tác dụng                                                                                                                     |
| :------------------------ | :----------------------------------------------------------------------------- | :--------------------------------------------------------------------------------------------------------------------------- |
| **Phóng Bút / Rạn Men**   | Chạm thẻ **Phóng Bút** hoặc **Rạn Men** trên tay → chạm ô đích trên bàn cờ     | **Phóng Bút** đặt quân vào bất kỳ ô trống nào; **Rạn Men** vung búa gốm gỡ 1 quân chưa khóa của đối thủ.                     |
| **Phối Men (Ghép 2 thẻ)** | Bấm nút **Phối Men** (góc phải dưới) → chọn 2 thẻ sáng viền vàng → chạm ô đích | **2 thẻ cùng số** → đúc thành _Phóng Bút_; **2 thẻ liền bậc cùng loài** → đúc thành _Rạn Men_.                               |
| **Tam Quý & Lò Nung**     | Đánh bất kỳ thẻ **Tam Quý** (`1 Độc Bản · 11 Trân · 12 Kiệt`) nào lên bàn      | Thưởng ngay **`+1 Hỏa Lực Lò Nung`** (tối đa `🔥 3/3`). Gom đủ 5 thẻ liên tiếp cùng loài kích hoạt tuyệt chiêu **Hỏa Biến**! |

### 3. Đấu Trí AI, Đấu Trực Tuyến 1v1 & Đồng bộ Hồ sơ

- **Đấu với AI / 2 Người Một Máy:** Mở biểu tượng bánh răng gốm **Tùy Chỉnh Xưởng Gốm** (góc phải trên Menu) để chọn chế độ (_Đấu với AI_ — Dễ/Vừa/Khó hoặc _2 người cùng máy_), đổi **3 chất men** (_Hoa Lam / Men Ngọc / Trà Đêm_), bật/tắt âm thanh, rung và _Giảm chuyển động_. Thoát giữa trận game sẽ tự lưu để lần sau bấm **Tiếp tục ván đấu**.
- **Sảnh Trực Tuyến 1v1:**
  1. Từ Menu chọn **Sảnh Trực Tuyến** → nhập tên Nghệ Nhân → bấm **Kết nối**.
  2. Một người bấm **Tạo phòng** để nhận **mã phòng gốm 6 ký tự**; người còn lại nhập mã vào ô **Vào phòng** và bắt đầu đấu.
  3. Hoàn thành ván 1v1 trực tuyến, máy chủ tự động tính & ghi điểm ELO lên **Bảng Vinh Danh — Lục Phẩm Lò Gốm**.
     > _Lưu ý:_ Máy chủ miễn phí trên Render có thể mất ~20–40 giây "thức dậy" ở kết nối đầu tiên trong ngày nếu lâu chưa có người chơi.
- **Dùng chung Hồ sơ giữa Điện thoại & Web (Mã Chuyển Hồ Sơ):**
  1. Mở **Xếp hạng → Hồ Sơ Nghệ Nhân** trên thiết bị cũ → bấm **Tạo / Sao chép Mã Hồ Sơ**.
  2. Mở mục tương tự trên thiết bị mới (Web hoặc Điện thoại khác) → dán mã → bấm **Áp dụng mã hồ sơ**. Từ đó điểm ELO Online 1v1 sẽ được cộng dồn chung về một hồ sơ duy nhất mà không cần mật khẩu hay email!

---

<a id="danh-cho-lap-trinh-vien"></a>

## 🛠️ Dành cho Lập trình viên (Build & Phát triển)

### Cấu trúc Mã nguồn (`com.karasuma.hoamen`)

```text
hoamen-cmp/
├── app/
│   ├── shared/           # Giao diện Chu Đậu & Logic dùng chung (Compose Multiplatform)
│   ├── androidApp/       # Entry point Android (applicationId: com.karasuma.hoamen)
│   ├── desktopApp/       # Entry point Desktop JVM (Windows / macOS / Linux)
│   ├── iosApp/           # Entry point iOS (SwiftUI wrapper + Xcode project)
│   └── webApp/           # Entry point Web (JS & WasmJs — deploy Vercel)
├── core/
│   ├── domain/           # Luật chơi Họa Men, bàn 10×10, Tam Quý + Hỏa Lực, Ngũ Liên
│   ├── ai/               # AI Hybrid: TacticalEngine, MCTS Determinization, Heuristic, ONNX
│   └── protocol/         # Giao thức Client–Server JSON (Protocol 1.4)
├── server/               # Backend Ktor 3 (Netty + WebSocket + Neon PostgreSQL — Render)
├── ml/                   # Huấn luyện PyTorch & xuất mô hình ONNX
└── docs/                 # Luật chơi, kiến trúc AI, giao thức mạng, vận hành & phát hành
```

### Yêu cầu Tiên quyết

- **JDK 21** (khuyến nghị Eclipse Temurin 21).
- **Android Studio** (Ladybug / Koala trở lên) với Android SDK 36.
- **Xcode** (chỉ cần nếu biên dịch iOS trên macOS).

### Clone & Chạy từng Nền tảng

```bash
git clone https://github.com/karasuma-2401/hoamen-cmp.git
cd hoamen-cmp
```

| Nền tảng / Dịch vụ        | Lệnh chạy cục bộ                                    | Ghi chú                                                                                                           |
| :------------------------ | :-------------------------------------------------- | :---------------------------------------------------------------------------------------------------------------- |
| **Backend Server (Ktor)** | `./gradlew :server:run`                             | Chạy tại `http://localhost:8080` (`/health`, `/protocol/version`, `/ws`, `/api/leaderboard/verified`, `/ai/move`) |
| **Web (JavaScript)**      | `./gradlew :app:webApp:jsBrowserDevelopmentRun`     | Bản mặc định tương thích mọi trình duyệt (production trên Vercel)                                                 |
| **Web (WebAssembly)**     | `./gradlew :app:webApp:wasmJsBrowserDevelopmentRun` | Hiệu năng cao trên trình duyệt hỗ trợ Wasm GC                                                                     |
| **Android (Debug APK)**   | `./gradlew :app:androidApp:installDebug`            | Tự động biên dịch và cài trực tiếp lên điện thoại USB / giả lập                                                   |
| **Desktop (JVM)**         | `./gradlew :app:desktopApp:run`                     | Hỗ trợ biến môi trường `HOAMEN_SERVER_URL`                                                                        |
| **iOS (Xcode)**           | Mở `app/iosApp/iosApp.xcodeproj` → **Cmd + R**      | Chạy trên iOS Simulator hoặc iPhone thật                                                                          |

### Kiểm thử Tự động (Unit & Integration Tests)

```bash
# Chạy toàn bộ bộ test cốt lõi (Domain, AI, Shared UI/Online, Server Ktor)
./gradlew :core:jvmTest :app:shared:jvmTest :server:test

# Kiểm thử hồi quy AI (đảm bảo AI luôn bắt nước thắng / chặn open-4)
./gradlew :core:jvmTest --tests "com.karasuma.hoamen.ai.AiRegressionTest"

# Đấu trường benchmark AI (Hybrid vs Heuristic)
./gradlew :core:jvmTest --tests "com.karasuma.hoamen.ai.AiBenchmarkArenaTest"
```

### Huấn luyện AI (Self-Play → PyTorch → ONNX)

```bash
# 1. Sinh dữ liệu tự chơi (lưu tại ml/data/selfplay_dataset.jsonl)
./gradlew :core:jvmTest --tests "com.karasuma.hoamen.ai.SelfPlayRunnerTest" -Dselfplay.run=true -Dselfplay.games=1000

# 2. Huấn luyện mạng policy-value & xuất file ONNX
cd ml/train && python train.py && python export_onnx.py
```

---

## 📖 Tài liệu Dự án

- [📜 Luật chơi Họa Men v2.0 (Cổ Điển & Hỏa Biến)](./docs/GAME-RULES.md)
- [🗺️ Lộ trình Phát triển Sản phẩm (Roadmap)](./docs/ROADMAP.md)
- [🤖 Tài liệu Hệ thống AI & Kiến trúc AlphaZero Hybrid](./docs/AI-DOCUMENTATION.md)
- [📘 Hướng dẫn Tự triển khai Lõi AI](./docs/AI-GUIDE.md)
- [🌐 Giao thức Mạng & Hợp đồng Client–Server (Protocol 1.4)](./docs/protocol.md)
- [🔌 Hướng dẫn Chạy thử Online khi Phát triển](./docs/online-dev.md)
- [⚙️ Hướng dẫn Vận hành & Triển khai Máy chủ (Render + Neon)](./docs/SERVER_OPERATIONS.md)
- [✅ Quy trình Phát hành & Danh mục Kiểm tra Chất lượng](./docs/RELEASE_CHECKLIST.md)

---

<div align="center">

_Sản phẩm tâm huyết mang di sản **Gốm Hoa Lam Chu Đậu** vào trải nghiệm board game chiến thuật hiện đại._  
**Chơi ngay tại [hoamen.vercel.app](https://hoamen.vercel.app)**

</div>
