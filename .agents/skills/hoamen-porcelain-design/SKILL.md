---
name: hoamen-porcelain-design
description: >-
  Bespoke 15th-century Vietnamese Chu Đậu & Bát Tràng Blue-and-White Porcelain
  (Gốm Hoa Lam & Tam Thái) design system and UI engineering skill for the Họa
  Men (Cờ Gốm Ngũ Liên) Compose Multiplatform game. Use whenever designing,
  redesigning, reviewing, or implementing any UI screen, component, theme,
  animation, dialog, or visual asset across Menu, Cổ Điển / Hỏa Biến Game,
  Sảnh Trực Tuyến 1v1, Hướng Dẫn, Sổ Luật, and Bảng Vinh Danh.
---

# Họa Men — Gốm Hoa Lam Chu Đậu & Bát Tràng Design System

**Họa Men** (Cờ Gốm Ngũ Liên) is crafted as an authentic **15th-century Vietnamese Chu Đậu & Bát
Tràng Underglaze Blue-and-White Ceramic (*Gốm Hoa Lam & Tam Thái*)** tabletop
artifact — grounded in real museum pottery craft rather than generic digital
blue-and-gold templates.

## Reference Guides (Read Before Coding)

- [Design Tokens, Glazes & Chu Đậu Grammar](./references/design-tokens.md) —
  authentic *men tro trấu* (rice-husk ash glaze), *lam loang đậm–nhạt* cobalt
  tonal wash spectrum, *vành miệng nâu sô-cô-la* (iron-brown kiln rim), *Tam
  Thái* 3-mineral team palette, typography, and `LocalReduceMotion`.
- [Tứ Quý Porcelain Deck Specification](./references/tuquy-deck-spec.md) —
  1-to-1 domain-to-visual mapping replacing Western playing cards with brushed
  ceramic *Tứ Quý* emblems (*Hoa Mai · Hoa Cúc · Lá Trúc · Tán Tùng*), bespoke
  *Tam Quý* cards (`1 Độc Bản · 11 Trân · 12 Kiệt` → `+1 Hỏa Lực`), and power
  tiles (**Phóng Bút** / **Rạn Men**).
- [M1–M4 Screen Architecture & Component Patterns](./references/screen-patterns.md)
  — play-first, uncluttered layouts built around *Lưu Bạch* (negative space),
  *Chỉ Lam Đôi* (double cobalt rings), *Bổ Ô* (ceramic cartouche plaques),
  *Băng Cánh Sen*, and *Đĩa Trà Tiếp Sức*.

## The Five Pillars of Authentic Chu Đậu Soul (Cái Hồn Men Sứ)

1. **Men Tro Trấu & Men Rạn (Never Flat Digital Beige)**:
   - Authentic Vietnamese porcelain glaze is fired from rice-husk ash (*tro
     trấu*), yielding a luminous cool-warm milky off-white (`#EFF0EA` →
     `#E4E6DF`) with faint tea-rubbed *men rạn* craquelure — never sterile
     `#FFFFFF` cards floating with heavy Material drop-shadows.
2. **Bút Pháp Lam Dưới Men — Đậm & Nhạt (Organic Tonal Wash, Never Flat Fill)**:
   - One cobalt mineral (*chàm cổ*) yields an entire expressive scale through
     brush water control: pooled dark ink (`#153161`), vibrant mid-cobalt
     (`#245299`), and misty watered wash (`#7FA0CE` / `#C4D4E8`).
3. **Vành Miệng Nâu Sô-cô-la (Authentic Vietnamese Iron-Brown Kiln Rim)**:
   - Replace Japanese gold/Kintsugi borders with the signature **fired
     chocolate-brown iron oxide rim (`#7B5C47`)** that Vietnamese potters brush
     along plate lips and vessel rims to lock visual edges cleanly.
4. **Chu Đậu Structural Grammar (Chỉ Lam Đôi · Băng Cánh Sen · Bổ Ô · Vảy Cá)**:
   - Separate UI zones using **hand-drawn double cobalt hairlines** (one bolder
     outer stroke + one fine inner stroke), subtle **lotus-petal lappet bands**
     (*băng cánh sen*), faint **fish-scale diaper fills** (*vảy cá*), and
     **Bổ Ô cartouche frames** — NOT Material 3 `RoundedCornerShape` boxes and
     `HorizontalDivider` lists.
5. **Lưu Bạch (Breathing Negative Space) & Play-First Screens**:
   - Never dump 5 `Switch` toggles or a Material Settings form onto the Main
     Menu. Tuck settings behind a single quiet ceramic icon button (top-right
     sheet/dialog) so the primary screen breathes like a museum porcelain plate.

## Strict Anti-AI-Slop Laws (NEVER Do These)

- **NO Japanese Kintsugi gold trim or luxury dark-gold AI dashboard accents.**
  Use **Vành Nâu Sô-cô-la (`#7B5C47`)**, **Chỉ Lam Đôi**, and **Tam Thái
  Oxit Sắt (`#A83828`)** / **Oxit Đồng (`#2F6D59`)** instead.
- **NO Material 3 Settings-App layouts on game screens.** Primary game screens
  must look like tactile ceramic artifacts, not Android preferences pages.
- **NO rigid flat geometric clipart for brushwork motifs.** Hand-painted motifs
  (hero crane/chrysanthemum medallion, *Tứ Quý* emblems, *băng cánh sen*
  borders) should be authored as true brushed ceramic visual assets in
  `composeResources/drawable/` or organic tonal-wash Canvas strokes — never 5
  flat circles pretending to be a blossom.
- **NO Las Vegas casino poker chips or Western playing card suits (`♥♦♠♣`)** in
  primary game visuals.
- **NO neon glows, purple-cyan gradients, or generic glassmorphism.**

## Implementation & Verification Workflow

1. **Asset-First for Brushwork, Canvas-First for Dynamic State**:
   - Load real brushed ceramic textures, medallions, and suit brush assets from
     `composeResources/drawable/` for authentic hand-painted glaze feel.
   - Use Compose `Canvas` for dynamic board highlights, domed ceramic token
     specular glaze, brush-wash sequence trails, and `LocalReduceMotion`-safe
     animations.
2. **Typography Pairing**:
   - Use a bundled Vietnamese-capable **high-contrast Serif** for game titles,
     *Bổ Ô* mode labels, and card numerals; reserve clean sans-serif strictly
     for small secondary helper captions and dense lists.
3. **Verify on Real Device / Targets**:
   - Run `.\gradlew.bat :core:jvmTest :app:shared:jvmTest` and target builds
     (`:app:androidApp:assembleDebug`, `:app:desktopApp:compileKotlin`).
   - Capture real-device screenshots via `adb` and inspect critically against
     authentic Chu Đậu references — reject anything that still reads like a
     Material 3 form or flat AI vector UI.
