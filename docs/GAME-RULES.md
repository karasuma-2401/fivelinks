# Luật Chơi Họa Men (Cờ Gốm Ngũ Liên)

> Dự án: **Họa Men** (repo `fivelinks-cmp`)  
> Vị trí: `docs/GAME-RULES.md`  
> Phiên bản: 2.0 (Cập nhật Bộ Tứ Quý · Tam Quý +1 Hỏa Lực · Phối Men & Hỏa Biến Lò Nung)

---

## 1. Giới thiệu tổng quan

**Họa Men** là trò chơi board game chiến thuật thẻ mẫu kết hợp bàn gốm 10×10 lấy cảm hứng từ nghề gốm **Hoa Lam & Tam Thái Chu Đậu thế kỷ XV**. Hai nghệ nhân (hoặc hai đội) thi đấu bằng cách đặt các quân men ngọc lên bàn gốm theo bộ **Tứ Quý** để hoàn thành các đường **Ngũ Liên** (5 quân cùng màu liên tiếp theo hàng ngang, hàng dọc hoặc đường chéo).

Mục tiêu chiến thắng trong đấu **1v1 (2 đội)**: trở thành người đầu tiên hoàn thành **2 đường Ngũ Liên**.

---

## 2. Thành phần trò chơi

1. **Bàn gốm 10×10 (100 ô):**
   - **4 ô góc Hoa Cúc Lam (Ô Tự Do):** `(0,0)`, `(0,9)`, `(9,0)`, `(9,9)` được tính như quân men có sẵn của mọi phe để khép kín đường Ngũ Liên.
   - **96 ô mẫu Tứ Quý:** Gồm 48 mẫu thẻ từ `1` đến `12` của 4 loài Tứ Quý (không in thẻ quyền năng), mỗi mẫu xuất hiện **đúng 2 lần** trên bàn gốm ($48 \times 2 = 96$ ô).
2. **Bộ 104 thẻ mẫu Tứ Quý (2 bộ 52 thẻ xáo trộn chung):**
   - **4 Loài Tứ Quý:**
     - **Hoa Mai** (đỏ son — ánh xạ domain `HEARTS`)
     - **Hoa Cúc** (đỏ son — ánh xạ domain `DIAMONDS`)
     - **Lá Trúc** (xanh lam — ánh xạ domain `SPADES`)
     - **Tán Tùng** (xanh lam — ánh xạ domain `CLUBS`)
   - **Thứ bậc thẻ thường (`2` – `10`):** Các thẻ mẫu cơ bản dùng để đặt quân lên đúng 1 trong 2 ô tương ứng trên bàn gốm.
   - **Bộ Tam Quý (`1 Độc Bản · 11 Trân · 12 Kiệt`):**
     - `1 Độc Bản` (domain `ACE`), `11 Trân` (domain `QUEEN`), `12 Kiệt` (domain `KING`).
     - Có hoa văn Chu Đậu riêng (*Bổ Ô*, *Băng Cánh Sen*, *vảy cá Chu Đậu*). Trong chế độ **Hỏa Biến**, mỗi khi đánh bất kỳ thẻ **Tam Quý** nào lên bàn cờ đều được thưởng **`+1 Hỏa Lực Lò Nung`**!
   - **Thẻ Quyền Năng (8 thẻ, ánh xạ domain `JACK`):**
     - **Phóng Bút** (`J♣`, `J♦` — 4 thẻ): Đặt 1 quân men vào **bất kỳ ô trống nào** trên bàn gốm (trừ 4 ô góc).
     - **Rạn Men** (`J♠`, `J♥` — 4 thẻ): Dùng búa gốm **gỡ bỏ 1 quân men của đối thủ** khỏi bàn cờ (không áp dụng lên quân đã khóa trong đường Ngũ Liên hoàn chỉnh).
3. **Quân men ngọc (Chips):**
   - **Đội Men Lam** (Xanh lam Chu Đậu) vs **Đội Tam Thái Son** (Đỏ son đất nung) — chế độ 3 đội bổ sung **Đội Men Lục** (Xanh ngọc đồng).

---

## 3. Luật chơi Cổ Điển (Classic Mode)

### 3.1. Số thẻ trên tay (Hand Size)
- **2 người chơi (1v1):** 7 thẻ/người.
- **3 hoặc 4 người chơi:** 6 thẻ/người.
- **6 người chơi:** 5 thẻ/người.

### 3.2. Tiến trình một lượt chơi
1. **Chọn và đánh 1 thẻ** trên tay.
2. **Thực hiện nước đi** trên bàn gốm (đặt quân men hoặc gỡ quân đối thủ bằng Rạn Men).
3. **Rút bù 1 thẻ mới** từ chồng thẻ mẫu úp lưng gốm Hoa Lam.

### 3.3. Các nước đi cơ bản
- **Đặt quân thường (`Move.Place`):** Đánh 1 thẻ Tứ Quý (`1..12`) → đặt 1 quân men vào 1 trong 2 ô khớp mẫu còn trống.
- **Phóng Bút (`Move.WildPlace`):** Đặt 1 quân men vào bất kỳ ô trống nào.
- **Rạn Men (`Move.Remove`):** Gỡ 1 quân men chưa bị khóa của đối thủ.
- **Đổi thẻ chết (`Move.SwapDeadCard`):** Khi cả 2 ô khớp với một thẻ trên tay đều đã có quân chiếm, thẻ đó thành *thẻ chết*. Nếu chồng thẻ mẫu còn thẻ, bạn có thể đổi bỏ thẻ chết để rút 1 thẻ mới (kết thúc lượt).

### 3.4. Điều kiện chiến thắng (Ngũ Liên)
- **1 đường Ngũ Liên** gồm 5 quân men cùng phe nằm liền nhau theo hàng ngang, hàng dọc hoặc đường chéo (có thể tận dụng ô góc Hoa Cúc Lam).
- Hai đường Ngũ Liên cùng phe được phép dùng chung tối đa **1 quân giao điểm**.
- **2 phe:** Hoàn thành **2 đường Ngũ Liên** để thắng ván.
- **3 phe:** Hoàn thành **1 đường Ngũ Liên** để thắng ván.

---

## 4. Luật chơi Hỏa Biến — Chiến Thuật (Tactical Mode) ⭐

> **Mục tiêu:** Giảm sự phụ thuộc vào may rủi khi rút thẻ, biến mọi thẻ trên tay thành đòn chiến thuật thông qua **Phối Men**, **Tam Quý** và **Lò Nung Hỏa Biến**.

```
┌────────────────────────────────────────────────────────────────────┐
│                    HỆ THỐNG HỎA BIẾN — HỌA MEN 2.0                 │
├─────────────────────────────────┬──────────────────────────────────┤
│  1. PHỐI MEN (Ghép 2 thẻ)       │  2. LÒ NUNG & TAM QUÝ            │
│  • Đôi cùng bậc → Phóng Bút     │  • Đánh Tam Quý (1 · 11 · 12)    │
│  • 2 thẻ nối tiếp cùng loài     │    → +1 Hỏa Lực Lò Nung (tối đa  │
│    → Rạn Men                    │    3/3)                          │
│                                 │  • Khai Lò 3/3 hoặc Ngũ Liên     │
│                                 │    Đồng Loài → Hỏa Biến lật kèo! │
└─────────────────────────────────┴──────────────────────────────────┘
```

### 4.1. Phối Men (Chế tác Quyền Năng từ 2 thẻ)
Không cần chờ rút trúng Phóng Bút hay Rạn Men tự nhiên, nghệ nhân có thể chủ động **Phối Men**:

1. **Ghép Đôi Cùng Bậc → Chế tác Phóng Bút (`Move.CraftPlace`):**
   - Chọn **2 thẻ cùng số/bậc** (ví dụ: `7 Hoa Mai + 7 Tán Tùng` hoặc `11 Trân Hoa Cúc + 11 Trân Lá Trúc`).
   - Cho phép đặt **1 quân men vào bất kỳ ô trống nào** trên bàn cờ.
   - Tiêu hao 2 thẻ và **rút bù 2 thẻ mới**.
2. **Ghép Đôi Liên Tiếp Cùng Loài → Chế tác Rạn Men (`Move.CraftRemove`):**
   - Chọn **2 thẻ liền bậc cùng loài Tứ Quý** (ví dụ: `8 Hoa Mai + 9 Hoa Mai`, `11 Trân + 12 Kiệt` cùng loài, hoặc `1 Độc Bản + 2` / `12 Kiệt + 1 Độc Bản` cùng loài).
   - Cho phép **gỡ 1 quân men chưa khóa** của đối thủ bằng búa gốm.
   - Tiêu hao 2 thẻ và **rút bù 2 thẻ mới**.

### 4.2. Thưởng Tam Quý & Hỏa Lực Lò Nung (`kilnFire`)
- Mỗi khi bạn đặt quân bằng bất kỳ thẻ **Tam Quý** nào (`1 Độc Bản`, `11 Trân`, `12 Kiệt`) lên bàn cờ (hoặc thực hiện nước đặt kích hoạt hỏa lực theo luật Lò Nung), lò gốm tự động tích lũy **`+1 Hỏa Lực`** (tối đa **`3/3`**).
- Khi đạt **`3/3` Hỏa Lực**, ngọn lửa Lò Nung bùng sáng trên bàn cờ, mở khóa khả năng tung đòn chiến thuật quyết định.

### 4.3. Tuyệt Chiêu Hỏa Biến — Ngũ Liên Đồng Loài (`Move.DivineWipe`)
- **Điều kiện:** Gom đủ **5 thẻ liên tiếp cùng một loài Tứ Quý** trên tay (ví dụ: `5–6–7–8–9 Hoa Cúc`).
- **Hiệu lực:**
  1. **Quét sạch toàn bộ quân men của đối thủ** trên bàn cờ 10×10, kể cả các đường Ngũ Liên đã khóa của đối phương.
  2. **Giữ nguyên vẹn** toàn bộ quân men và Ngũ Liên của phe bạn.
  3. Bỏ 5 thẻ đã kích hoạt và **rút bù 5 thẻ mới**.

---

## 5. Bảng so sánh Cổ Điển vs Hỏa Biến

| Đặc điểm | Chế độ Cổ Điển (Classic) | Chế độ Hỏa Biến (Tactical) |
| :--- | :--- | :--- |
| **Luật nền tảng** | Đủ 2 đường Ngũ Liên là thắng | Kế thừa 100% luật Ngũ Liên |
| **Cách dùng Phóng Bút / Rạn Men** | Chỉ rút tự nhiên từ chồng thẻ | Rút tự nhiên **HOẶC** tự Phối Men từ 2 thẻ |
| **Thẻ Tam Quý (`1 · 11 · 12`)** | Đặt quân như thẻ thường | Đặt quân **+1 Hỏa Lực Lò Nung** |
| **Khả năng xoay chuyển cục diện** | Cân bằng, dễ nắm bắt | Chiến thuật sâu, dễ lật kèo, ít kẹt thẻ rác |
| **Tuyệt chiêu tối thượng** | Không có | **Hỏa Biến (Ngũ Liên Đồng Loài quét sạch bàn)** |
