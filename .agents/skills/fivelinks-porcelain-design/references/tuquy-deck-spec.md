# Tứ Quý Porcelain Deck Specification (Zero Western Cards)

Five Links replaces Western poker suits and Jack/Queen/King clutter at the **UI
presentation layer** while keeping `core` domain classes (`Card`, `Suit`,
`Rank`), AI ONNX encoding, offline saves, and WebSocket protocol 100% intact.

## 1. Suit Mapping (4 Distinct High-Contrast Ceramic Emblems)

Two warm **Son Đất Nung (`#B83822`)** botanical emblems replace Hearts &
Diamonds; two cool **Men Lam Cổ (`#133D87`)** botanical emblems replace Spades
& Clubs. Every emblem has a unique silhouette readable at `10dp–14dp` on a
10×10 mobile board.

| Domain `Suit` | Tứ Quý Name | Color Token | Silhouette Grammar (Canvas 24×24) |
|---|---|---|---|
| `Suit.HEARTS` | **Hoa Mai** (Mai) | `PorcelainCinnabar` (`#B83822`) | 5 round petals arranged radially around a clean ivory center dot |
| `Suit.DIAMONDS` | **Hoa Cúc** (Cúc) | `PorcelainCinnabar` (`#B83822`) | 8-pointed sharp radial chrysanthemum rosette with hollow center |
| `Suit.SPADES` | **Lá Trúc** (Trúc) | `PorcelainCobalt` (`#133D87`) | 3 crisp pointed bamboo leaves splayed upward over a slim stem |
| `Suit.CLUBS` | **Tán Tùng** (Tùng) | `PorcelainCobalt` (`#133D87`) | 3-tiered sculpted Vietnamese pine canopy atop a short sturdy trunk |

> **Pair parity preserved**: `Suit.isRed()` remains `true` for `HEARTS` (Hoa Mai)
> and `DIAMONDS` (Hoa Cúc), and `false` for `SPADES` (Lá Trúc) and `CLUBS`
> (Tán Tùng).

## 2. Rank Display Mapping (Numeric Clarity for Pairs, Connectors & Straight Flush)

Tactical Crafting, Alliance *Tiếp Sức* (suited connectors), and *Thiên Phạt*
(5-card straight flush) require players to spot adjacent ranks in a split
second. Therefore non-Jack board tiles use clean, sequential numerals:

| Domain `Rank` | Display Label | Numeric Order Notes |
|---|---|---|
| `Rank.ACE` | `1` | Connects cleanly with `2` (`1–2–3–4–5`) and wraps with `12` (`10–11–12–1` in rules where K-A is adjacent; note `Rank.ACE.value == 14` connects to `KING(13)` and `TWO(2)` in `TacticalPatterns`) |
| `Rank.TWO` .. `Rank.TEN` | `2` .. `10` | Direct numerals |
| `Rank.QUEEN` | `11` | High tile (`10` is non-adjacent to `11` in `TacticalPatterns` only because `JACK` has value 11 in `core` — keep tooltip/rules clear that `11` connects with `12`, or display `Q`/`K`/`A` when Classic notation is toggled) |
| `Rank.KING` | `12` | Highest tile (`11–12–1` forms top connectors with `1`) |
| `Rank.JACK` | *(Power Tile — No Number)* | Never appears on the board; rendered as **LẬP THẾ** or **PHÁ THẾ** |

> **Important core-compatibility check**: In `core/domain/Card.kt`, `Rank.TEN.value = 10`,
> `Rank.JACK.value = 11`, `Rank.QUEEN.value = 12`, `Rank.KING.value = 13`,
> `Rank.ACE.value = 14`. Because `isSuitedConnector` checks `abs(r1.value - r2.value) == 1`,
> `Rank.TEN` and `Rank.QUEEN` differ by 2 (NOT adjacent!).
> Therefore, to prevent misleading players into thinking `10` and `11` connect:
> - **Recommended display labels for non-Jack tiles**: `1` (`ACE`), `2`..`10`, **`H`** (*Hậu* = `QUEEN`), **`V`** (*Vương* = `KING`) — OR `A`, `2..10`, `Q`, `K` — so `10` does NOT falsely look consecutive with `Q` (`11`)!
> - **Standard default in Five Links Porcelain**: Use **`1`** (`ACE`), **`2`..`10`**, **`H`** (*Hậu* — `QUEEN`), **`V`** (*Vương* — `KING`) so every rule in `TacticalPatterns.isSuitedConnector` (`1-2`, `2-3..9-10`, `H-V`, `V-1`) is 100% honest and zero players get confused!

## 3. Power Tiles (Replacing One-Eyed & Two-Eyed Jacks)

| Domain Rule | Porcelain Tile Name | Visual Design | Meaning |
|---|---|---|---|
| `card.isTwoEyedJack()` (`J♣`, `J♦`) | **LẬP THẾ** | Deep `PorcelainCobalt` glazed body, `KintsugiGold` border & 8-petal lotus placement star, ivory label `"LẬP THẾ"` | Place your ceramic token on any empty tile |
| `card.isOneEyedJack()` (`J♠`, `J♥`) | **PHÁ THẾ** | `PorcelainIvory` men rạn body with `PorcelainCinnabar` disc fractured by `KintsugiGold` Kintsugi shatter veins, label `"PHÁ THẾ"` | Remove 1 unlocked opponent token |

## 4. Corner Free Tiles (4 Corners of the 10×10 Board)

- Replace the generic 5-point yellow star with **`CornerRosetteVector`** (exposed
  under `CornerStarVector` for backwards compatibility): an authentic Bát Tràng
  cobalt-blue 4-petal porcelain floral rosette with a dashed cobalt outer halo
  and a tiny `KintsugiGold` center dot on `PorcelainIvoryWarm`.

## 5. Accessibility (`contentDescription`)

- Hand cards: `"Thẻ Lập Thế, đặt quân tự do"` / `"Thẻ Phá Thế, gỡ quân đối thủ"` /
  `"Thẻ ${rank.porcelainName()} ${suit.tuQuyName()}"` (e.g., `"Thẻ 9 Hoa Mai"`).
- Board cells: `"Ô góc tự do hoa lam"` or `"Ô ${rank.porcelainName()} ${suit.tuQuyName()}"`.
- Never alter `core` `Card.code` or `Suit`/`Rank` serialization names.
