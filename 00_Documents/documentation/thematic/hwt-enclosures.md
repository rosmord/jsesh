# Hwt enclosures: layout and drawing

*Written 2026-12-15, from the code as it is on `master` (commit `d632a3b6`). The JS port does not handle the square size option nor the kerning of hwt ends yet.*

A *hwt* enclosure (`<h1-...-h2>`) is the rectangular frame used for the sign *ḥwt* ("castle", "temple"), and for the like. It has no loops: it is two long lines, one at each side of the text, closed at each end by a short line across the text. Each end may carry a small square in one of its corners.

```
  h1: no square          h2: square at the bottom
  ──────────────         ──────────────
  │                      │
  │  signs...            │  signs...
  │                      ├─┐
  ──────────────         ─┴─┘──────────
```

(In a line of text. `h2` puts the square at the bottom, `h3` at the top; in columns, left and right, see below.)

This document explains which classes take part, in which order, and the geometry behind the layout. See also `technical_glossary.md` (sections on cartouches, *Hwt squares* and *Hwt square size*).

## 1. Vocabulary

| Term | Meaning |
|---|---|
| *main axis* | the direction of the text: x in lines, y in columns |
| *cross dimension* (`cross`) | the extent of the enclosure across the text: its height in a line, its width in a column |
| *end part* | what is drawn at one end: a `CartouchePart` |
| *body* | the two long lines, along the content |
| *end line* | the short line across the text which closes an end |
| *start/end*, *low/high side* | in **layout coordinates**, the start of the enclosure is always at the low end of the main axis, also in right-to-left text |

For a hwt, the digits of `CartouchePart` mean something different from the other enclosures:

| Part | MdC | Meaning for a hwt |
|---|---|---|
| `NONE` | `0` | nothing is drawn at this end (the enclosure is open) |
| `FIRST` | `1` | closed end, no square |
| `SECOND` | `2` | closed end, square on the low side across the text (bottom in lines, left in columns) |
| `THIRD` | `3` | closed end, square on the high side across the text (top in lines, right in columns) |

## 2. Architecture

```plantuml
@startuml
skinparam classAttributeIconSize 0
hide empty members

package "jsesh.model" {
  class Cartouche {
    type : CartoucheType
    startPart, endPart : CartouchePart
    hwtSquarePercent : int
    kernLoops : boolean
  }
  enum LayoutSetting {
    HWT_SQUARE_SIZE
  }
}

package "jsesh.sharedvocabulary" {
  enum CartoucheType {
    HWT
  }
  enum CartouchePart {
    NONE, FIRST, SECOND, THIRD
  }
}

package "jsesh.render.style" {
  class GeometrySpecification {
    hwtSquareSize()
    cartoucheMargin()
    cartoucheLineWidth()
  }
  class LayoutSettingsApplier
  class CartoucheSizeHelper {
    {static} hwtSquareSize(style, percent, cross)
    {static} computeCartouchePartLength(...)
    {static} computeCartoucheSecondaryLength(...)
  }
}

package "jsesh.render.layout" {
  class Layout
  class "Layout.visitCartouche()" as VC
  class "Kerner" as Kerner {
    shiftTowardsShape(...)
  }
}

package "jsesh.render.elements.cartouche" {
  class HwtSquares {
    {static} hasSquare(part)
    {static} square(...)
    {static} obstacle(...)
  }
  class CartoucheDrawerHelper
  abstract class AbstractCartoucheDrawer {
    drawHorizontal()
    drawVertical()
    #drawHutEnd(...)
  }
  class HwtDrawer
  class SerekhDrawer
}

package "jsesh.render.draw" {
  class DefaultElementDrawer
}

Cartouche --> CartoucheType
Cartouche --> CartouchePart
LayoutSettingsApplier ..> GeometrySpecification : HWT_SQUARE_SIZE\n-> hwtSquareSize
LayoutSettingsApplier ..> LayoutSetting

Layout *-- VC
VC ..> CartoucheSizeHelper : lengths
VC ..> HwtSquares : obstacle
VC ..> Kerner : slip signs\ninto the corners

HwtSquares ..> CartoucheSizeHelper : square size

DefaultElementDrawer ..> CartoucheDrawerHelper
CartoucheDrawerHelper ..> HwtDrawer : type == HWT
AbstractCartoucheDrawer <|-- HwtDrawer
AbstractCartoucheDrawer <|-- SerekhDrawer
HwtDrawer ..> CartoucheSizeHelper
@enduml
```

The important point: **layout and drawing are two independent phases which share only two things**, the size of the view (computed by `Layout`) and the size of the squares (`CartoucheSizeHelper.hwtSquareSize`). The drawer recomputes the lengths of the ends from the view, it does not receive them from the layout. This is why kerning can shorten the view without any change in the drawer.

### Who does what

| Class | Role |
|---|---|
| `jsesh.model.Cartouche` | the model element. `hwtSquarePercent` is the square size as % of `cross` (0 = default). Values outside 1..100 mean 0. |
| `jsesh.render.style.GeometrySpecification` | `hwtSquareSize` (default size of the squares, absolute), `cartoucheMargin`, `cartoucheLineWidth`. |
| `jsesh.render.style.LayoutSettingsApplier` | maps the layout setting `hwtsquaresize` (`LayoutSetting.HWT_SQUARE_SIZE`; document header or `%zone[hwtsquaresize=25](...)`) to `GeometrySpecification.hwtSquareSize`. The setting is a percentage of the *unit* (a quadrat height), not of the enclosure. |
| `jsesh.render.style.CartoucheSizeHelper` | the single source of truth for lengths: `hwtSquareSize` (percent → absolute size), `computeCartouchePartLength` (room taken by one end along the main axis), `computeCartoucheSecondaryLength` (margin + line width across the text). |
| `jsesh.render.layout.Layout.visitCartouche` | sizes and places the view; calls `kernCartoucheEnds` when the ends are kernable. |
| `jsesh.render.elements.cartouche.HwtSquares` | the geometry of the squares as **obstacles** for the layout (`hasSquare`, `square`, `obstacle`). Pure functions, no graphics. |
| `jsesh.render.layout.insert.Kerner` | generic shifting of views towards an obstacle (`shiftTowardsShape`), also used by `%hkern`/`%vkern` and by the loops of ordinary cartouches. |
| `jsesh.render.elements.cartouche.CartoucheDrawerHelper` | front end for drawing: picks a drawer from the `CartoucheType`. |
| `HwtDrawer` / `AbstractCartoucheDrawer.drawHutEnd` | draws the lines. `drawHutEnd` is shared with `SerekhDrawer`. |
| `JMDCEditorWorkflow`, `SetCartoucheHwtSquareAction` (in `jseshAppli`) | UI: set the size of the squares of the selected enclosures (Format ▸ *Hwt square size*, context menu). |

## 3. Layout algorithm

### 3.1 Overview

```plantuml
@startuml
title Layout of a hwt enclosure (Layout.visitCartouche)
participant "Layout" as L
participant "CartoucheSizeHelper" as H
participant "HwtSquares" as S
participant "Kerner" as K

note over L: the content (subView) is already laid out,\nas an ordinary sequence of quadrats

L -> H : computeCartoucheSecondaryLength(HWT)\n= margin + lineWidth
L -> L : crossDim = max(content cross, maxCadrat) + 2 * secondary
L -> H : hwtSquareSize(style, percent, crossDim)
H --> L : squareSize
L -> H : computeCartouchePartLength(start, squareSize)
L -> H : computeCartouchePartLength(end, squareSize)
L -> L : view size and position of content,\nwith the content against the "chords"

alt a part is SECOND or THIRD and kern is on
  L -> L : kernCartoucheEnds(c, content)
  L -> S : obstacle(start) / obstacle(end)
  L -> K : shiftTowardsShape(content, obstacle, ...)
  K --> L : shift
  L -> L : move content, shorten the view
end
@enduml
```

### 3.2 Step 1: room for the ends, without kerning

For a hwt, `CartoucheSizeHelper.computeCartouchePartLength` gives the length of one end along the main axis:

| Part | Length |
|---|---|
| `NONE` | 0 |
| `FIRST` | `cartoucheMargin + cartoucheLineWidth` |
| `SECOND`, `THIRD` | `cartoucheMargin + cartoucheLineWidth + squareSize` |

Across the text, each side takes `computeCartoucheSecondaryLength` = `cartoucheMargin + cartoucheLineWidth`.

`visitCartouche` therefore computes, for a line of text (the column case swaps width and height):

```
smallDim   = 2 * (margin + lineWidth)
crossDim   = max(content.height, maxCadratHeight) + smallDim       // the final height
squareSize = percent > 0 ? crossDim * percent / 100               // [square=N]
                         : style.hwtSquareSize                     // default
dLong      = length(startPart)                                     // offset of the content
width      = content.width + length(startPart) + length(endPart)
height     = crossDim
content.position = (dLong, dSmall = margin + lineWidth)
```

Note the order, which matters: *the size of the squares depends on `crossDim`, and the lengths of the ends depend on the size of the squares.* So `crossDim` is computed first, which is the reason why `visitCartouche` computes it explicitly instead of reading it from the view (not yet set at that point).

At the end the view is shifted (`setDeltaBaseY(-dSmall)`) so that the content sits on the baseline of the line.

At this stage the content is "against the chords": the *chord* of an end is the line across the text where the body stops and the end begins (here, at `dLong` and at `dLong + content.width`).

### 3.3 Step 2: letting signs slip into the corners (kerning)

An end with a square leaves an empty corner at the opposite side of the line, which a ordinary enclosure would waste. For example in `<h1-H-bit-t:.-h2>` the `t` is raised by the space under it, and could be moved closer to the end line, above the square. `kernCartoucheEnds` does this. It is enabled by `hasKernableEnds` — `type == HWT` and at least one end `hasSquare` — and by `Cartouche.isKernLoops()` (on by default, `[kern=no]` turns it off). A hwt whose ends are all `h1`/`h0` is never kerned.

```plantuml
@startuml
title kernCartoucheEnds (one hwt, horizontal text)
start
:cross = view height;\nskip = cartoucheMargin + lineWidth;\nspaces = STANDALONE;
:squareSize = hwtSquareSize(percent, cross);\nstartLength, endLength = part lengths;
:contentStart = content.x (= startLength);

if (start part has a square?) then (yes)
  :obstacle = HwtSquares.obstacle(start, lowSide = true,\n   length = contentStart + contentLength + endLength);
  :startShift = Kerner.shiftTowardsShape(content, obstacle,\n   obstacleFirst = true, skip, maxShift = contentStart);
  :contentStart -= startShift\ncontent.x = contentStart;
endif

:length = contentStart + contentLength + endLength;

if (end part has a square?) then (yes)
  :obstacle = HwtSquares.obstacle(end, lowSide = false, length);
  :endShift = Kerner.shiftTowardsShape(content, obstacle,\n   obstacleFirst = false, skip,\n   maxShift = contentStart + contentLength - startLength);
  :length -= endShift;
endif
:view.width = length;
stop
@enduml
```

Details:

- **The obstacle** (`HwtSquares.obstacle`) is the union of the square, *considered as filled*, and of the whole half-plane beyond the end line (a huge rectangle, `1e4` wide, so that the end line itself stops the signs). It is expressed in layout coordinates.
- **The square** (`HwtSquares.square`) sits at the end of the view (`main = 0` at the low side, `length - size` at the high side) and at one corner across the text. Which corner depends only on the part and on the orientation: `highAcross = (part == SECOND) == horizontal`. So in a line, `SECOND` is at the bottom (high y), in a column, on the left (low x). This is the same at both ends of the enclosure.
- **`Kerner.shiftTowardsShape`** works on profiles. The cross range is cut into bands; for each band it finds the extreme position of the content, and of the obstacle (dilated by `skip`), and the shift is the smallest gap, minus `skip`, clipped to `maxShift`. The obstacle is much taller than the content, so only the part of its cross range within `skip` of the content is considered.
- **`skip`** is `cartoucheMargin + cartoucheLineWidth`, the margin of an ordinary hwt end. Thus signs which actually reach the square find themselves where they would have been without kerning: *the layout of a content which touches the square does not change*.
- **`Spaces.STANDALONE`**: spaces count as obstacles only if they make a whole quadrat (`..` at the end of the enclosure: room the user asked for). The space of a stack such as `t:.` only lifts the sign, so it counts for nothing and the `t` can slip over the square. (Ordinary cartouches use `Spaces.ALL`.)
- **The two ends do not interact**: the start is kerned first, then the end is kerned, with the content in its new position. `maxShift` for the end ensures the chords never cross (the end chord can't pass the start chord).
- **When computing the start obstacle, the length used is `contentStart + contentLength + endLength`**: the content is supposed to be against the end chord, at the very place where the unkerned layout would put the end line. It is only needed to place the high-side obstacle; the start obstacle is at the low side, and does not depend on it.
- After the shift, only the **width of the view** changes (and the position of the content). The drawer doesn't need to know.

## 4. Drawing

`DefaultElementDrawer.visitCartouche` (in the *postfix* pass, so the frame is drawn above the content) builds a `CartoucheDrawerHelper`, which creates a `HwtDrawer` and calls `drawHorizontal` or `drawVertical`.

`HwtDrawer` works in **screen coordinates**, from the view's final size:

1. `squareSize = hwtSquareSize(style, percent, cross)` with `cross` = view height (lines) or width (columns): the same formula as in the layout.
2. `w1`, `w2` = `computeCartouchePartLength` for the left/right (or top/bottom) end. In right-to-left lines the two parts are swapped first (`leftElement = endPart`).
3. Corners of the body: in a line, `p1 = (w1, dy)`, `p2 = (w1, h-dy)`, `p3 = (w-w2, dy)`, `p4 = (w-w2, h-dy)`, with `dx = dy = lineWidth/2` (so the bounding box is tight). The body is `p1–p3` and `p2–p4`.
4. For each end which is not `NONE`, `drawHutEnd(part, squareSize, pa, pb, p1, p2)` draws the end line `pa–pb`, the two short stubs `pa–p1` and `pb–p2`, then, for `SECOND` (on the `pb–p2` side) or `THIRD` (on the `pa–p1` side), the two sides of the square, of length `squareSize − lineWidth/2`.
5. In columns, the sides `p1–pa` / `p2–pb` have no relation with the direction of the text, so `drawHutEnd` swaps `SECOND` and `THIRD` for right-to-left columns. The layout, which always uses layout coordinates, doesn't need to: `HwtSquares.square` was written to give the same rectangle as the drawer.

Note that the drawer never looks at `kernLoops` or at the content: it only sees `Cartouche`, the view's size and the style.

## 5. Invariants (and where they are tested)

- The layout and the drawer must agree on where the squares are. `HwtSquaresTest` (`jsesh/src/test/java/jsesh/render/elements/cartouche/`) compares `HwtSquares.square` with what `HwtDrawer` draws, in lines and columns, left-to-right and right-to-left.
- A content which reaches a square keeps the unkerned layout; a hwt whose ends have no square is not kerned; a space in a stack doesn't count, a stand-alone one does: `CartoucheKerningLayoutTest` (`<h1-H-bit-t:.-h2>`, `<h1-t-..-h2>`, `<h1-ra-h1>`…).
- The size of the squares: `[square=N]` (% of `cross`), then the zone/document setting `hwtsquaresize`, then the style default (`HwtSquareSizeSettingTest`).

## 6. Where to change what

| I want to… | Look at |
|---|---|
| change the room taken by an end, or the margin | `CartoucheSizeHelper` (and the drawer reads the same values) |
| change how big the squares are by default | `GeometrySpecification.hwtSquareSize`, `LayoutSetting.HWT_SQUARE_SIZE` |
| change the shape of an end | `drawHutEnd` **and** `HwtSquares` (they must stay in sync) |
| change how signs slip into the corners | `Layout.kernCartoucheEnds`, `Kerner.shiftTowardsShape`, `ViewOutlineExtractor.Spaces` |
| add another kind of end | a new `CartouchePart`, `CartoucheSizeHelper`, `HwtDrawer`, `HwtSquares` (and the JS port) |
| add a UI for a hwt option | `JMDCEditorWorkflow` + an action in `jseshAppli` (see `SetCartoucheHwtSquareAction`), and the label in `jseshLabels` |

## 7. Known limits

- Only the content *between* the chords can slip into a corner; the signs are never allowed to cross the end line, even where there is no square (the end line is part of the obstacle).
- The outline used by the kerning is the one of the standard body of the signs (`ViewOutlineExtractor` approximations), not necessarily the one drawn at a given zoom.
- The JS port (`jsesh-js`) does not support `[square=N]` nor the kerning of hwt ends yet.
