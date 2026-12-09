# Design Tokens, Glazes & Chu Đậu Ceramic Grammar

All values derive directly from 15th-century Vietnamese **Chu Đậu & Bát Tràng**
museum ceramics: *men tro trấu* (rice-husk ash glaze), *lam dưới men* (cobalt
oxide brushwork), *vành miệng nâu sô-cô-la* (iron-brown kiln rim), and *gốm
Tam Thái* (second-fire three-mineral overglaze).

## 1. Authentic Vietnamese Ceramic Palette

### Underglaze Cobalt Wash Scale (Bút Pháp Lam Đậm – Nhạt)
| Token | Hex | Role |
|---|---|---|
| `CobaltInkDeep` | `#153161` | Pooled brush ink: display serif titles, deep outlines, primary active ink |
| `CobaltMid` | `#245299` | Primary brushwork pigment: *Tứ Quý* cool emblems (Trúc/Tùng), *Chỉ Lam Đôi*, Team Blue body |
| `CobaltWash` | `#5F84B8` | Watered brush wash: secondary accents, soft underglaze shading, *vảy cá* pattern |
| `CobaltMist` | `#B8CBE3` | Faintest watered wash: subtle *Bổ Ô* hover fill, soft highlight halo |
| `CobaltSpecular` | `#6994D1` | Top-left glaze reflection on Cobalt domed ceramic tokens |

### Tam Thái Mineral Overglaze Accents (Gốm Tam Thái Nung 2 Lửa)
| Token | Hex | Role |
|---|---|---|
| `TamThaiSon` | `#A83828` | Iron-oxide vermilion: *Tứ Quý* warm emblems (Mai/Cúc), Team Red body, *Phá Thế* accent |
| `TamThaiSonLight` | `#D46652` | Specular glaze highlight on Son ceramic tokens |
| `TamThaiSonDeep` | `#6D1D12` | Pooled iron-red shade & destructive actions |
| `TamThaiLuc` | `#2F6D59` | Copper-oxide celadon green: Team Green (3-team mode), ready/verified indicator |
| `TamThaiLucLight` | `#66A38E` | Specular glaze highlight on Lục ceramic tokens |
| `TamThaiLucDeep` | `#164032` | Deep celadon glaze shade |

### Natural Kiln Glaze & Iron-Brown Rim (NO Fake Gold!)
| Token | Hex | Role |
|---|---|---|
| `MenTroTrauLight` | `#F3F4EF` | Luminous rice-husk ash glaze surface (card face & porcelain plate center) |
| `MenTroTrauBase` | `#EAECE6` | Main canvas backdrop (cool-warm milky ash glaze, never yellow-beige) |
| `MenTroTrauEdge` | `#DCE0D8` | Recessed glaze pool around edges & subtle tile bevels |
| `VanhNauSoCoLa` | `#7B5C47` | Authentic iron-brown kiln lip (*vành miệng tô nâu sô-cô-la*) locking plate & board edges |
| `MenRanTeaInk` | `#786D5F` @ `8–14%` | Tea-rubbed *men rạn* hexagonal crackle network |

### Night Theme — **Phòng Trà Gỗ Gụ & Men Đêm** (Quiet Dark Tabletop)
- `BackgroundNight`: `#1A1512` — Deep aged wood-and-ink tea table (never sterile `#000000`)
- `SurfaceNight`: `#241D18` — Recessed dark ceramic/wood bed
- `SurfaceNightElevated`: `#302721` — Elevated tray surface
- `BorderNight`: `#4D3D32` — Warm iron-brown seam (`VanhNauSoCoLa` darkened)
- `TextOnNight`: `#EFF0EA` — Milky ash-glaze white ink
- `TextMutedNight`: `#ABA299` — Soft kiln-ash muted ink

> **Board Luminance Rule**: Even in Night mode, the **10×10 porcelain board
> tiles and hand tiles remain luminous `MenTroTrauLight` (`#F3F4EF`)** with a
> `VanhNauSoCoLa` outer rim so the porcelain glows authentically against the
> dark tea table.

## 2. Structural Ceramic Grammar (Replacing Material 3 Boxes)

- **Chỉ Lam Đôi (Double Cobalt Hairlines)**: Outer `1.5.dp` `CobaltMid` + inner
  `0.75.dp` `CobaltWash` spaced `3.dp` apart — used to frame the board, *Bổ Ô*
  plaques, and score rails instead of heavy drop-shadows.
- **Vành Nâu Sô-cô-la**: A crisp `1.8.dp` `VanhNauSoCoLa` outer lip around the
  main board tray and circular *Đĩa Trà Tiếp Sức* saucer.
- **Bổ Ô Cartouche Buttons**: Softly chamfered / scalloped ceramic medallions
  (`RoundedCornerShape(10.dp)` with subtle double cobalt inner line and brushed
  wash fill) — never generic Material pill buttons with `→` icons.
- **Sequence-of-5 Trail**: Painted like a single **confident wet cobalt or Tam
  Thái iron-red brushstroke** linking the 5 tokens — NOT a neon laser or
  Japanese gold wire.

## 3. Typography & `LocalReduceMotion`

- **Calligraphy Display + Clean Supporting Sans**: Bundle Vietnamese brush calligraphy (`Thư Pháp Giao Long`) for `"Họa Men"`, *Bổ Ô* titles, and ceremonial banners, paired with classical Serif for compact tile numerals (`1..12`) and `Montserrat` sans-serif for dense metadata.
- **Three Glaze Themes (`HoaMenTheme` / `GlazeTheme`)**: `HOA_LAM` (*Men Tro Trấu* light), `MEN_NGOC` (*Lý–Trần Celadon*), and `TRA_DEM` (*Phòng Trà Gỗ Gụ* night).
- **`LocalReduceMotion`**: When enabled, disable brush-reveal animations, chip
  drop springs, and pulsing halos while keeping full contrast and static beauty.
