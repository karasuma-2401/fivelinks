# M1–M4 Screen Architecture & Authentic Chu Đậu Component Patterns

Every screen in **Họa Men** must feel like an authentic **15th-century Vietnamese
Chu Đậu ceramic artifact** — never a Material 3 Android Settings page.

## 1. Core Reusable Primitives (`ui/components/PorcelainComponents.kt`)

| Component | Cultural Source | Implementation Spec |
|---|---|---|
| `ChuDauScreenFrame` | Đĩa rồng Chu Đậu (Ảnh 1) | Full-bleed *Men Tro Trấu* glaze backdrop (`#EAECE6` / `#1A1512` Night) framed by a subtle outer `VanhNauSoCoLa` iron-brown lip + `Chỉ Lam Đôi` hairline |
| `BoOCartoucheButton` | Lối *Bổ Ô* khung mây (Ảnh 3) | Custom scalloped Chu Đậu cartouche `Path` (curved side lobes, NOT a Material rectangle) with `Chỉ Lam Đôi` double stroke; Primary filled with organic brushed cobalt wash (`#153161 → #245299 → #3B6BB0`), Secondary filled with milky `MenTroTrauLight` |
| `ChuDauHeroMedallion` | Bình hạc & đĩa hoa cúc (Ảnh 2 & 3) | Real hand-painted Chu Đậu circular medallion asset (`composeResources/drawable/`) featuring *băng cánh sen*, faint *vảy cá*, and freehand crane/chrysanthemum brushwork + 2 domed ceramic stones |
| `PorcelainRelaySaucer` | Đĩa trà sứ cổ | Circular *Men Tro Trấu* tea saucer with `VanhNauSoCoLa` outer lip + `Chỉ Lam Đôi` inner ring cradling the teammate's *Tiếp Sức* tile |
| `CeramicSettingsSheet` | Nút Cài Đặt gốm góc phải | Houses all secondary toggles (AI Difficulty, Tactical, Sound, Vibration, Reduce Motion, Night Tea-Table) so primary game screens preserve *Lưu Bạch* negative space |

## 2. Screen-by-Screen Blueprint

### A. `MenuScreen` — **Đĩa Gốm Hoa Lam Chu Đậu (Play-First)**
- **Top bar**: Single quiet ceramic Settings icon at top-right (zero inline toggles on the home screen).
- **Centerpiece (upper ~50%)**: `ChuDauHeroMedallion` breathing inside generous *Lưu Bạch* negative space, followed by calligraphic `"Họa Men"` (`CobaltInkDeep`) and `"Cờ Gốm Ngũ Liên · Gốm Hoa Lam Chu Đậu"`.
- **Resumable Match (conditional)**: Slim *Bổ Ô* porcelain strip above the main buttons only when an unfinished offline game exists.
- **Primary Navigation**: Sculpted `BoOCartoucheButton`s for **Vào Lò** (Đấu AI / 2 Người Một Máy) and **Sảnh Trực Tuyến** (1v1 Phòng mã gốm). *(Liên Minh 2v2 is intentionally hidden from the main Menu.)*
- **Bottom Ledger**: Quiet inline links (`Bảng Vinh Danh · Sổ Luật · Hướng Dẫn`).

### B. `GameScreen` & `AllianceScreen` (1v1 & 2v2 Tabletop)
- Board sits inside a *Men Tro Trấu* tray locked by `VanhNauSoCoLa` outer lip + `Chỉ Lam Đôi` inner frame.
- 4 corner cells display brushed cobalt chrysanthemum rosettes (*hoa cúc dây*).
- Completed 5-in-a-row sequences connect via a **wet cobalt or Tam Thái iron-red brushstroke** (NO Japanese Kintsugi gold wire).
- In 2v2 Alliance, `PorcelainRelaySaucer` holds the teammate's *Tiếp Sức* tile cleanly beside the hand.

### C. `OnlineLobbyScreen` & `AllianceContentScreen` (Spectator / Replay / Challenge)
- Room code rendered as 4 glazed ceramic tiles (`Chỉ Lam Đôi` frames).
- 4 Alliance seats arranged as 2 paired team *Bổ Ô* benches (Đội Men Lam vs Đội Tam Thái Son).
- Replay scrubber uses a *Chỉ Lam Đôi* timeline rail with brushed ceramic milestone beads.
