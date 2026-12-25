package com.raindropstudio.coshare.core.ui.component

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.vector.PathParser
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

private fun svgPath(data: String): Path = PathParser().parsePathString(data).toPath()

private object MockupPaths {
  // Sparkles
  val homeSparkle1 = svgPath("M36 42l2.5 6 6 2.5-6 2.5L36 59l-2.5-6-6-2.5 6-2.5z")
  val homeSparkle2 = svgPath("M150 18l1.8 4 4 1.8-4 1.8-1.8 4-1.8-4-4-1.8 4-1.8z")
  val receiptSparkle = svgPath("M46 46l2 5 5 2-5 2-2 5-2-5-5-2 5-2z")
  val collectionsSparkle = svgPath("M162 38l2 4.5 4.5 2-4.5 2-2 4.5-2-4.5-4.5-2 4.5-2z")
  val partnersSparkle = svgPath("M164 46l2 4.5 4.5 2-4.5 2-2 4.5-2-4.5-4.5-2 4.5-2z")
  val welcomeSparkle = svgPath("M36 38l2.5 5.5 5.5 2.5-5.5 2.5L36 54l-2.5-5.5L28 46l5.5-2.5z")

  // HOME
  val homeEnvFlap = svgPath("M169 36l15 11 15-11")
  val homeLeftArm = svgPath("M44 108c-8 6-6 18 4 18")
  val homeLeftHair = svgPath("M44 68c2-16 36-18 38-2-5-6-16-8-38 2z")
  val homeLeftSmile = svgPath("M59 79c2.5 3 6.5 3 9 0")
  val homeRightArm = svgPath("M176 108c8 6 6 18-4 18")
  val homeRightHair = svgPath("M138 69c3-17 35-17 38-1-6-5-19-8-38 1z")
  val homeRightSmile = svgPath("M153 79c2.5 3 6.5 3 9 0")
  val homeBlueprintFold = svgPath("M96 96v48M124 96v48")
  val homeBlueprintLines = svgPath("M120 116h22M120 124h16M120 132h19")

  // RECEIPTS_FIRST
  val printerSmile = svgPath("M104 101c3 3.5 9 3.5 12 0")
  val printerSlip = svgPath("M80 123h60v24l-6-4-6 4-6-4-6 4-6-4-6 4-6-4-6 4-6-4-6 4V123z")
  val printerSlipLines = svgPath("M90 131h28M90 138h40")
  val pencilTip = svgPath("M142 40L150 34L156 42z")
  val plusSign = svgPath("M62 37v14M55 44h14")

  // RECEIPTS_FILTER
  val slipLeftLines = svgPath("M46 108h20M48 116h14")
  val slipRightLines = svgPath("M152 106h20M151 114h16")
  val detectiveCap = svgPath("M86 56c2-18 46-18 48 0z")
  val detectiveSmile = svgPath("M105 76c3-2 7-2 10 0")
  val lensGlint = svgPath("M121 76c3-4 8-5 12-4")

  // COLLECTIONS
  val jarLiquid = svgPath("M90 116c12-6 28 6 40 0v12c0 6-4 8-10 8H100c-6 0-10-2-10-8z")
  val colLeftHair = svgPath("M35 74c2-13 30-14 32-1-6-5-17-6-32 1z")
  val colLeftSmile = svgPath("M51 84c2 2 5 2 7 0")
  val colRightHair = svgPath("M153 74c2-13 30-14 32-1-6-5-17-6-32 1z")
  val colRightSmile = svgPath("M162 84c2 2 5 2 7 0")

  // PARTNERS
  val seatLeftPlus = svgPath("M52 79v14M45 86h14")
  val seatRightPlus = svgPath("M168 79v14M161 86h14")
  val partnersWaveArm = svgPath("M133 102c11-9 13-19 7-26")
  val partnersHair = svgPath("M90 66c3-16 37-16 40-1-7-5-21-7-40 1z")
  val partnersSmile = svgPath("M105 78c3 3 7 3 10 0")
  val partnersTicketLines = svgPath("M104 29h26M104 35h18")

  // INBOX_NONE
  val inboxWaveArm = svgPath("M84 106c-12-8-14-18-8-26")
  val inboxHair = svgPath("M89 67c3-16 39-16 42-1-8-6-22-8-42 1z")
  val inboxSmile = svgPath("M105 79c3 3 7 3 10 0")
  val inboxBubbleLine = svgPath("M144 58h22")

  // INBOX_CAUGHT_UP
  val caughtUpCheck = svgPath("M147 44l6 6 12-12")
  val mugHandle = svgPath("M160 107c8 0 8 14 0 14")
  val steam1 = svgPath("M142 98c-2-5 2-7 0-12")
  val steam2 = svgPath("M152 96c-2-5 2-7 0-12")
  val caughtUpHair = svgPath("M73 64c3-17 41-17 44-1-8-6-22-8-44 1z")
  val caughtUpEyes = svgPath("M84 67c2.5-3 6-3 8.5 0M98 67c2.5-3 6-3 8.5 0")
  val caughtUpSmile = svgPath("M89 77c4 4 9 4 13 0")

  // CHAT
  val chatReceiptLines = svgPath("M156 46h28M156 54h18")
  val chatWaveArm = svgPath("M138 106c14-10 16-22 8-30")
  val chatHair = svgPath("M88 64c3-17 41-17 44-1-8-5-24-7-44 1z")
  val chatSmile = svgPath("M104 77c4 4 8 4 12 0")

  // WELCOME
  val welcomeCardLines = svgPath("M188 45h26M188 53h16")
  val welcomeLeftHair = svgPath("M35 72c2-15 34-16 36-1-7-5-19-7-36 1z")
  val welcomeLeftSmile = svgPath("M49 83c3 2.8 6.5 2.8 9.5 0")
  val welcomeRightHair = svgPath("M169 72c2-15 34-16 36-1-7-5-19-7-36 1z")
  val welcomeRightSmile = svgPath("M182 83c3 2.8 6.5 2.8 9.5 0")
  val welcomeCenterHair = svgPath("M99 58c3-17 39-17 42-1-8-6-22-8-42 1z")
  val welcomeCenterSmile = svgPath("M114 70c4 4 8 4 12 0")
  val welcomeCheck = svgPath("M114 112l4 4 8-8")

  // ACTIVITY
  val activityLines = svgPath("M63 86h34M63 96h26M63 106h30M122 86h34M122 96h24")
  val activityCheck = svgPath("M140.5 112l3 3 6-6")
  val activityPenNib = svgPath("M118 52L130 36L137 43z")
  val activityHair = svgPath("M92 50c2-14 34-14 36-1-7-5-19-6-36 1z")
  val activitySmile = svgPath("M106 62c2.5 2.5 5.5 2.5 8 0")

  // MEDIA HUB (Tier 2 matching scenes)
  val mountain = svgPath("M68 104l16-18 14 14 12-10 18 14z")
  val docFold = svgPath("M118 48v16h16")
  val linkCheck = svgPath("M156 54l4 4 8-8")
  val ribbon = svgPath("M82 44h56v84l-28-18-28 18V44z")
  val starShape = svgPath("M110 68l4.2 8.8 9.8 1.2-7.2 6.8 1.8 9.6-8.6-4.7-8.6 4.7 1.8-9.6-7.2-6.8 9.8-1.2z")
  val mediaDocLines = svgPath("M86 80h40M86 92h32M86 104h36M86 116h24")
  val mediaSparkle = svgPath("M166 44l2 4.5 4.5 2-4.5 2-2 4.5-2-4.5-4.5-2 4.5-2z")
  val mediaSparkleLeft = svgPath("M48 56l2 4.5 4.5 2-4.5 2-2 4.5-2-4.5-4.5-2 4.5-2z")
}

internal fun DrawScope.drawCoShareIllustration(
  kind: CoShareIllustrationKind,
  palette: CoShareIllustrationPalette,
  motion: IllustrationMotion,
  textMeasurer: TextMeasurer,
  currencySymbol: String,
) {
  when (kind) {
    CoShareIllustrationKind.HOME -> drawHome(palette, motion, textMeasurer, currencySymbol)
    CoShareIllustrationKind.RECEIPTS_FIRST -> drawReceiptsFirst(palette, motion)
    CoShareIllustrationKind.RECEIPTS_FILTER -> drawReceiptsFilter(palette, motion, textMeasurer)
    CoShareIllustrationKind.COLLECTIONS -> drawCollections(palette, motion, textMeasurer, currencySymbol)
    CoShareIllustrationKind.PARTNERS -> drawPartners(palette, motion)
    CoShareIllustrationKind.INBOX_NONE -> drawInboxNone(palette, motion)
    CoShareIllustrationKind.INBOX_CAUGHT_UP -> drawInboxCaughtUp(palette, motion)
    CoShareIllustrationKind.CHAT -> drawChat(palette, motion, textMeasurer)
    CoShareIllustrationKind.ACTIVITY -> drawActivity(palette, motion)
    CoShareIllustrationKind.WELCOME -> drawWelcome(palette, motion, textMeasurer, currencySymbol)
    CoShareIllustrationKind.MEDIA_PHOTOS -> drawMediaPhotos(palette, motion)
    CoShareIllustrationKind.MEDIA_DOCS -> drawMediaDocs(palette, motion)
    CoShareIllustrationKind.MEDIA_LINKS -> drawMediaLinks(palette, motion)
    CoShareIllustrationKind.MEDIA_BOOKMARKS -> drawMediaBookmarks(palette, motion)
  }
}

private fun DrawScope.drawOvalShadow(cx: Float, cy: Float, rx: Float, ry: Float, color: Color, alpha: Float = 0.14f) {
  drawOval(
    color = color.copy(alpha = alpha),
    topLeft = Offset(cx - rx, cy - ry),
    size = Size(rx * 2f, ry * 2f),
  )
}

private fun DrawScope.drawCenteredText(
  textMeasurer: TextMeasurer,
  text: String,
  centerX: Float,
  centerY: Float,
  maxViewBoxFontSize: Float,
  color: Color,
  fontWeight: FontWeight = FontWeight.ExtraBold,
  maxCharsBeforeShrink: Int = 1,
) {
  val fittedViewBoxPx = when {
    text.length <= maxCharsBeforeShrink -> maxViewBoxFontSize
    text.length == 2 -> maxViewBoxFontSize * 0.78f
    else -> maxViewBoxFontSize * 0.56f
  }
  // Convert viewBox units directly into sp so 1 text unit == 1 Canvas unit across all DPIs and font scales.
  val viewBoxSp = (fittedViewBoxPx / (density * fontScale)).sp
  val result = textMeasurer.measure(
    text = text,
    style = TextStyle(
      fontSize = viewBoxSp,
      fontWeight = fontWeight,
      color = color,
    ),
  )
  drawText(
    textLayoutResult = result,
    topLeft = Offset(
      x = centerX - result.size.width / 2f,
      y = centerY - result.size.height / 2f,
    ),
  )
}

private fun DrawScope.drawCoin(
  cx: Float,
  cy: Float,
  r: Float,
  palette: CoShareIllustrationPalette,
  textMeasurer: TextMeasurer,
  currencySymbol: String,
  strokeWidth: Float = 2f,
) {
  drawCircle(color = palette.coinFill, radius = r, center = Offset(cx, cy))
  drawCircle(color = palette.coinStroke, radius = r, center = Offset(cx, cy), style = Stroke(strokeWidth))
  drawCenteredText(
    textMeasurer = textMeasurer,
    text = currencySymbol,
    centerX = cx,
    centerY = cy,
    maxViewBoxFontSize = r * 1.0f,
    color = palette.coinText,
  )
}

private fun DrawScope.drawSparkle(path: Path, color: Color, scaleVal: Float, alphaVal: Float) {
  val bounds = path.getBounds()
  val pivot = Offset(bounds.center.x, bounds.center.y)
  scale(scaleX = scaleVal, scaleY = scaleVal, pivot = pivot) {
    drawPath(path = path, color = color.copy(alpha = alphaVal.coerceIn(0f, 1f)))
  }
}

private fun DrawScope.drawBlinkEyes(
  cx1: Float,
  cx2: Float,
  cy: Float,
  r: Float,
  ink: Color,
  blinkScaleY: Float,
  withHighlights: Boolean = false,
) {
  val midX = (cx1 + cx2) / 2f
  scale(scaleX = 1f, scaleY = blinkScaleY, pivot = Offset(midX, cy)) {
    drawCircle(color = ink, radius = r, center = Offset(cx1, cy))
    drawCircle(color = ink, radius = r, center = Offset(cx2, cy))
    if (withHighlights) {
      drawCircle(color = Color.White, radius = r * 0.35f, center = Offset(cx1 + 1.5f, cy - 1.5f))
      drawCircle(color = Color.White, radius = r * 0.35f, center = Offset(cx2 + 1.5f, cy - 1.5f))
    }
  }
}

private fun DrawScope.drawHome(
  p: CoShareIllustrationPalette,
  m: IllustrationMotion,
  tm: TextMeasurer,
  symbol: String,
) {
  drawOvalShadow(110f, 144f, 82f, 12f, p.primary)
  drawCircle(color = p.primary.copy(alpha = 0.08f), radius = 56f, center = Offset(110f, 78f))

  // Floating coin
  translate(top = m.floatY) {
    drawCoin(110f, 24f, 13f, p, tm, symbol, strokeWidth = 2f)
  }

  // Floating envelope
  withTransform({
    translate(top = m.floatSlowY)
    rotate(degrees = m.floatSlowRot, pivot = Offset(184f, 45f))
  }) {
    drawRoundRect(p.card, Offset(168f, 34f), Size(32f, 22f), CornerRadius(5f, 5f))
    drawRoundRect(p.primary, Offset(168f, 34f), Size(32f, 22f), CornerRadius(5f, 5f), style = Stroke(2f))
    drawPath(MockupPaths.homeEnvFlap, p.primary, style = Stroke(2f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawCircle(p.emerald, radius = 4f, center = Offset(198f, 36f))
  }

  drawSparkle(MockupPaths.homeSparkle1, p.primaryLight, m.sparkleScale, m.sparkleAlpha)
  drawSparkle(MockupPaths.homeSparkle2, p.amber, m.sparkleDelayedScale, m.sparkleDelayedAlpha)

  // Left partner
  translate(top = m.bobY) {
    drawRoundRect(p.primary, Offset(44f, 92f), Size(38f, 44f), CornerRadius(14f, 14f))
    drawPath(MockupPaths.homeLeftArm, p.skin1, style = Stroke(8f, cap = StrokeCap.Round))
    drawCircle(p.skin1, radius = 19f, center = Offset(63f, 70f))
    drawPath(MockupPaths.homeLeftHair, p.hair1)
    drawBlinkEyes(57f, 69f, 71f, 2.3f, p.ink, m.blinkScaleY)
    drawPath(MockupPaths.homeLeftSmile, p.ink, style = Stroke(2f, cap = StrokeCap.Round))
    drawCircle(p.blush.copy(alpha = 0.45f), radius = 2.8f, center = Offset(51f, 76f))
  }

  // Right partner
  translate(top = m.bobDelayedY) {
    drawRoundRect(p.primaryDark, Offset(138f, 92f), Size(38f, 44f), CornerRadius(14f, 14f))
    drawPath(MockupPaths.homeRightArm, p.skin2, style = Stroke(8f, cap = StrokeCap.Round))
    drawCircle(p.skin2, radius = 19f, center = Offset(157f, 70f))
    drawPath(MockupPaths.homeRightHair, p.hair2)
    drawBlinkEyes(151f, 163f, 71f, 2.3f, p.ink, m.blinkScaleY)
    drawPath(MockupPaths.homeRightSmile, p.ink, style = Stroke(2f, cap = StrokeCap.Round))
    drawCircle(p.blush.copy(alpha = 0.45f), radius = 2.8f, center = Offset(169f, 76f))
  }

  // Shared blueprint
  translate(top = m.bobY) {
    drawRoundRect(p.card, Offset(68f, 96f), Size(84f, 48f), CornerRadius(8f, 8f))
    drawRoundRect(p.primary, Offset(68f, 96f), Size(84f, 48f), CornerRadius(8f, 8f), style = Stroke(2.2f))
    drawPath(
      MockupPaths.homeBlueprintFold,
      p.muted,
      style = Stroke(1.4f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(3f, 3f))),
    )
    drawRoundRect(p.primaryLight.copy(alpha = 0.6f), Offset(78f, 124f), Size(8f, 10f), CornerRadius(2f, 2f))
    drawRoundRect(p.primary.copy(alpha = 0.85f), Offset(91f, 116f), Size(8f, 18f), CornerRadius(2f, 2f))
    drawRoundRect(p.emerald, Offset(104f, 109f), Size(8f, 25f), CornerRadius(2f, 2f))
    drawPath(MockupPaths.homeBlueprintLines, p.muted, style = Stroke(3f, cap = StrokeCap.Round))
    drawCircle(p.skin1, radius = 6f, center = Offset(69f, 116f))
    drawCircle(p.card, radius = 6f, center = Offset(69f, 116f), style = Stroke(1.5f))
    drawCircle(p.skin2, radius = 6f, center = Offset(151f, 116f))
    drawCircle(p.card, radius = 6f, center = Offset(151f, 116f), style = Stroke(1.5f))
  }
}

private fun DrawScope.drawReceiptsFirst(p: CoShareIllustrationPalette, m: IllustrationMotion) {
  drawOvalShadow(110f, 144f, 70f, 10f, p.primary)
  drawCircle(color = p.primary.copy(alpha = 0.08f), radius = 52f, center = Offset(110f, 78f))
  drawSparkle(MockupPaths.receiptSparkle, p.primaryLight, m.sparkleScale, m.sparkleAlpha)

  translate(top = m.bobY) {
    drawRoundRect(p.primary, Offset(58f, 68f), Size(104f, 68f), CornerRadius(20f, 20f))
    drawRoundRect(p.card, Offset(68f, 78f), Size(84f, 34f), CornerRadius(12f, 12f))
    drawBlinkEyes(94f, 126f, 94f, 4f, p.ink, m.blinkScaleY, withHighlights = true)
    drawPath(MockupPaths.printerSmile, p.ink, style = Stroke(2.2f, cap = StrokeCap.Round))
    drawCircle(p.blush.copy(alpha = 0.45f), radius = 3.5f, center = Offset(84f, 100f))
    drawCircle(p.blush.copy(alpha = 0.45f), radius = 3.5f, center = Offset(136f, 100f))
    drawRoundRect(p.primaryDark, Offset(74f, 120f), Size(72f, 6f), CornerRadius(3f, 3f))

    translate(top = m.slipY) {
      drawPath(MockupPaths.printerSlip, p.card)
      drawPath(MockupPaths.printerSlip, p.muted, style = Stroke(1.5f))
      drawPath(
        MockupPaths.printerSlipLines,
        p.muted,
        style = Stroke(2.5f, cap = StrokeCap.Round, pathEffect = PathEffect.dashPathEffect(floatArrayOf(4f, 4f))),
      )
    }

    scale(scaleX = m.pulseScale, scaleY = m.pulseScale, pivot = Offset(144f, 76f)) {
      drawCircle(p.emerald.copy(alpha = m.pulseAlpha), radius = 4f, center = Offset(144f, 76f))
    }
  }

  // Pencil buddy
  withTransform({
    translate(left = m.penX, top = m.penY)
    rotate(degrees = m.penRot, pivot = Offset(142f, 42f))
  }) {
    rotate(degrees = -35f, pivot = Offset(150f, 34f)) {
      drawRoundRect(p.coinFill, Offset(150f, 34f), Size(38f, 10f), CornerRadius(3f, 3f))
      drawRoundRect(p.coinStroke, Offset(150f, 34f), Size(38f, 10f), CornerRadius(3f, 3f), style = Stroke(1.5f))
    }
    drawPath(MockupPaths.pencilTip, p.pencilLight)
    drawPath(MockupPaths.pencilTip, p.coinStroke, style = Stroke(1f))
  }

  // Plus badge
  translate(top = m.floatY) {
    drawCircle(p.primaryLight, radius = 14f, center = Offset(62f, 44f))
    drawPath(MockupPaths.plusSign, p.white, style = Stroke(3f, cap = StrokeCap.Round))
  }
}

private fun DrawScope.drawReceiptsFilter(p: CoShareIllustrationPalette, m: IllustrationMotion, tm: TextMeasurer) {
  drawOvalShadow(110f, 144f, 70f, 10f, p.primary)

  // Scattered blank slips
  rotate(degrees = -12f, pivot = Offset(38f, 96f)) {
    drawRoundRect(p.card, Offset(38f, 96f), Size(38f, 44f), CornerRadius(6f, 6f))
    drawRoundRect(p.muted, Offset(38f, 96f), Size(38f, 44f), CornerRadius(6f, 6f), style = Stroke(2f))
  }
  drawPath(MockupPaths.slipLeftLines, p.muted, style = Stroke(2.2f, cap = StrokeCap.Round))

  rotate(degrees = 11f, pivot = Offset(144f, 94f)) {
    drawRoundRect(p.card, Offset(144f, 94f), Size(38f, 44f), CornerRadius(6f, 6f))
    drawRoundRect(p.muted, Offset(144f, 94f), Size(38f, 44f), CornerRadius(6f, 6f), style = Stroke(2f))
  }
  drawPath(MockupPaths.slipRightLines, p.muted, style = Stroke(2.2f, cap = StrokeCap.Round))

  // Detective character
  translate(top = m.bobY) {
    drawRoundRect(p.primaryDark, Offset(82f, 90f), Size(56f, 50f), CornerRadius(18f, 18f))
    drawCircle(p.skin1, radius = 22f, center = Offset(110f, 64f))
    drawPath(MockupPaths.detectiveCap, p.primary)
    drawRoundRect(p.primaryDark, Offset(80f, 54f), Size(60f, 7f), CornerRadius(3.5f, 3.5f))
    drawBlinkEyes(102f, 118f, 66f, 2.6f, p.ink, m.blinkScaleY)
    drawPath(MockupPaths.detectiveSmile, p.ink, style = Stroke(2f, cap = StrokeCap.Round))
  }

  // Magnifying glass
  withTransform({
    translate(left = m.scanX, top = m.scanY)
    rotate(degrees = m.scanRot, pivot = Offset(138f, 94f))
  }) {
    drawCircle(p.primary.copy(alpha = 0.16f), radius = 20f, center = Offset(132f, 84f))
    drawCircle(p.primary, radius = 20f, center = Offset(132f, 84f), style = Stroke(4f))
    drawPath(MockupPaths.lensGlint, p.white.copy(alpha = 0.8f), style = Stroke(2.5f, cap = StrokeCap.Round))
    drawLine(p.primaryDark, Offset(147f, 99f), Offset(165f, 117f), strokeWidth = 6f, cap = StrokeCap.Round)
  }

  translate(top = m.floatY) {
    drawCenteredText(tm, "?", 76f, 36f, 18f, p.primary)
  }
}

private fun DrawScope.drawCollections(
  p: CoShareIllustrationPalette,
  m: IllustrationMotion,
  tm: TextMeasurer,
  symbol: String,
) {
  drawOvalShadow(110f, 144f, 78f, 11f, p.primary)

  // Dropping coin
  translate(top = m.coinDropY) {
    drawCircle(p.coinFill.copy(alpha = m.coinDropAlpha), radius = 11f, center = Offset(110f, 40f))
    drawCircle(p.coinStroke.copy(alpha = m.coinDropAlpha), radius = 11f, center = Offset(110f, 40f), style = Stroke(2f))
    drawCenteredText(tm, symbol, 110f, 40f, 11f, p.coinText.copy(alpha = m.coinDropAlpha))
  }

  // Shared pool jar
  drawRoundRect(p.primary.copy(alpha = 0.15f), Offset(82f, 64f), Size(56f, 72f), CornerRadius(18f, 18f))
  drawRoundRect(p.primary, Offset(82f, 64f), Size(56f, 72f), CornerRadius(18f, 18f), style = Stroke(2.6f))
  drawRoundRect(p.primary, Offset(88f, 56f), Size(44f, 10f), CornerRadius(5f, 5f))
  drawPath(MockupPaths.jarLiquid, p.primary.copy(alpha = 0.28f))
  drawCenteredText(tm, "POOL", 110f, 98f, 10.5f, p.primary.copy(alpha = 0.85f), maxCharsBeforeShrink = 4)

  // Left partner
  translate(top = m.bobY) {
    drawRoundRect(p.primaryLight, Offset(34f, 96f), Size(34f, 40f), CornerRadius(13f, 13f))
    drawCircle(p.skin1, radius = 16f, center = Offset(51f, 76f))
    drawPath(MockupPaths.colLeftHair, p.hair1)
    drawCircle(p.ink, radius = 2f, center = Offset(56f, 77f))
    drawPath(MockupPaths.colLeftSmile, p.ink, style = Stroke(1.8f, cap = StrokeCap.Round))
  }

  // Right partner
  translate(top = m.bobDelayedY) {
    drawRoundRect(p.primaryDark, Offset(152f, 96f), Size(34f, 40f), CornerRadius(13f, 13f))
    drawCircle(p.skin2, radius = 16f, center = Offset(169f, 76f))
    drawPath(MockupPaths.colRightHair, p.hair2)
    drawCircle(p.ink, radius = 2f, center = Offset(164f, 77f))
    drawPath(MockupPaths.colRightSmile, p.ink, style = Stroke(1.8f, cap = StrokeCap.Round))
  }

  drawSparkle(MockupPaths.collectionsSparkle, p.emerald, m.sparkleScale, m.sparkleAlpha)
}

private fun DrawScope.drawPartners(p: CoShareIllustrationPalette, m: IllustrationMotion) {
  drawOvalShadow(110f, 144f, 80f, 11f, p.primary)
  val dash = PathEffect.dashPathEffect(floatArrayOf(4f, 4f))

  // Left waiting seat
  translate(top = m.bobDelayedY) {
    drawCircle(p.primary.copy(alpha = 0.06f), radius = 19f, center = Offset(52f, 86f))
    drawCircle(p.primary, radius = 19f, center = Offset(52f, 86f), style = Stroke(2f, pathEffect = dash))
    drawPath(MockupPaths.seatLeftPlus, p.primary.copy(alpha = 0.7f), style = Stroke(2.4f, cap = StrokeCap.Round))
    drawRoundRect(p.primary.copy(alpha = 0.06f), Offset(36f, 110f), Size(32f, 22f), CornerRadius(11f, 11f))
    drawRoundRect(p.primary, Offset(36f, 110f), Size(32f, 22f), CornerRadius(11f, 11f), style = Stroke(1.8f, pathEffect = dash))
  }

  // Right waiting seat
  translate(top = m.bobY) {
    drawCircle(p.primary.copy(alpha = 0.06f), radius = 19f, center = Offset(168f, 86f))
    drawCircle(p.primary, radius = 19f, center = Offset(168f, 86f), style = Stroke(2f, pathEffect = dash))
    drawPath(MockupPaths.seatRightPlus, p.primary.copy(alpha = 0.7f), style = Stroke(2.4f, cap = StrokeCap.Round))
    drawRoundRect(p.primary.copy(alpha = 0.06f), Offset(152f, 110f), Size(32f, 22f), CornerRadius(11f, 11f))
    drawRoundRect(p.primary, Offset(152f, 110f), Size(32f, 22f), CornerRadius(11f, 11f), style = Stroke(1.8f, pathEffect = dash))
  }

  // Solo organizer waving
  translate(top = m.bobY) {
    drawRoundRect(p.primary, Offset(85f, 92f), Size(50f, 44f), CornerRadius(16f, 16f))
    rotate(degrees = m.waveRot, pivot = Offset(133f, 102f)) {
      drawPath(MockupPaths.partnersWaveArm, p.skin1, style = Stroke(8f, cap = StrokeCap.Round))
    }
    drawCircle(p.skin1, radius = 20f, center = Offset(110f, 68f))
    drawPath(MockupPaths.partnersHair, p.hair1)
    drawBlinkEyes(103f, 117f, 69f, 2.4f, p.ink, m.blinkScaleY)
    drawPath(MockupPaths.partnersSmile, p.ink, style = Stroke(2.1f, cap = StrokeCap.Round))
  }

  // Invite ticket
  translate(top = m.floatY) {
    drawRoundRect(p.card, Offset(80f, 20f), Size(60f, 24f), CornerRadius(7f, 7f))
    drawRoundRect(p.primary, Offset(80f, 20f), Size(60f, 24f), CornerRadius(7f, 7f), style = Stroke(2f))
    drawCircle(p.emerald, radius = 4f, center = Offset(94f, 32f))
    drawPath(MockupPaths.partnersTicketLines, p.muted, style = Stroke(2.4f, cap = StrokeCap.Round))
  }

  drawSparkle(MockupPaths.partnersSparkle, p.amber, m.sparkleScale, m.sparkleAlpha)
}

private fun DrawScope.drawInboxNone(p: CoShareIllustrationPalette, m: IllustrationMotion) {
  drawOvalShadow(110f, 144f, 70f, 10f, p.primary)

  translate(top = m.floatY) {
    drawRoundRect(p.card, Offset(38f, 34f), Size(54f, 28f), CornerRadius(14f, 14f))
    drawRoundRect(p.primary, Offset(38f, 34f), Size(54f, 28f), CornerRadius(14f, 14f), style = Stroke(2f))
    drawCircle(p.primary.copy(alpha = 0.5f), radius = 3f, center = Offset(55f, 48f))
    drawCircle(p.primary.copy(alpha = 0.8f), radius = 3f, center = Offset(65f, 48f))
    drawCircle(p.primary.copy(alpha = 0.5f), radius = 3f, center = Offset(75f, 48f))
  }

  withTransform({
    translate(top = m.floatSlowY)
    rotate(degrees = m.floatSlowRot, pivot = Offset(155f, 58f))
  }) {
    drawRoundRect(p.primary.copy(alpha = 0.2f), Offset(132f, 46f), Size(46f, 24f), CornerRadius(12f, 12f))
    drawRoundRect(p.primary, Offset(132f, 46f), Size(46f, 24f), CornerRadius(12f, 12f), style = Stroke(1.8f))
    drawPath(MockupPaths.inboxBubbleLine, p.primary, style = Stroke(2.6f, cap = StrokeCap.Round))
  }

  translate(top = m.bobY) {
    drawRoundRect(p.primary, Offset(82f, 94f), Size(56f, 44f), CornerRadius(18f, 18f))
    rotate(degrees = m.waveRot, pivot = Offset(84f, 106f)) {
      drawPath(MockupPaths.inboxWaveArm, p.skin1, style = Stroke(9f, cap = StrokeCap.Round))
    }
    drawCircle(p.skin1, radius = 21f, center = Offset(110f, 69f))
    drawPath(MockupPaths.inboxHair, p.hair1)
    drawBlinkEyes(103f, 117f, 70f, 2.4f, p.ink, m.blinkScaleY)
    drawPath(MockupPaths.inboxSmile, p.ink, style = Stroke(2.2f, cap = StrokeCap.Round))
  }
}

private fun DrawScope.drawInboxCaughtUp(p: CoShareIllustrationPalette, m: IllustrationMotion) {
  drawOvalShadow(110f, 144f, 72f, 10f, p.emerald, alpha = 0.16f)

  translate(top = m.floatY) {
    drawCircle(p.emerald, radius = 18f, center = Offset(156f, 44f))
    drawPath(MockupPaths.caughtUpCheck, p.white, style = Stroke(3.5f, cap = StrokeCap.Round, join = StrokeJoin.Round))
  }

  translate(top = m.bobY) {
    drawRoundRect(p.card, Offset(134f, 102f), Size(26f, 24f), CornerRadius(6f, 6f))
    drawRoundRect(p.amber, Offset(134f, 102f), Size(26f, 24f), CornerRadius(6f, 6f), style = Stroke(2.4f))
    drawPath(MockupPaths.mugHandle, p.amber, style = Stroke(2.4f))
    translate(top = m.steamY) {
      drawPath(MockupPaths.steam1, p.steam.copy(alpha = m.steamAlpha), style = Stroke(2f, cap = StrokeCap.Round))
    }
    translate(top = m.steamDelayedY) {
      drawPath(MockupPaths.steam2, p.steam.copy(alpha = m.steamDelayedAlpha), style = Stroke(2f, cap = StrokeCap.Round))
    }
  }

  translate(top = m.bobDelayedY) {
    drawRoundRect(p.primary, Offset(66f, 92f), Size(58f, 46f), CornerRadius(18f, 18f))
    drawCircle(p.skin2, radius = 22f, center = Offset(95f, 66f))
    drawPath(MockupPaths.caughtUpHair, p.hair2)
    drawPath(MockupPaths.caughtUpEyes, p.ink, style = Stroke(2.3f, cap = StrokeCap.Round))
    drawPath(MockupPaths.caughtUpSmile, p.ink, style = Stroke(2.2f, cap = StrokeCap.Round))
    drawCircle(p.blush.copy(alpha = 0.45f), radius = 3f, center = Offset(81f, 73f))
    drawCircle(p.blush.copy(alpha = 0.45f), radius = 3f, center = Offset(109f, 73f))
  }
}

private fun DrawScope.drawChat(p: CoShareIllustrationPalette, m: IllustrationMotion, tm: TextMeasurer) {
  drawOvalShadow(110f, 144f, 74f, 10f, p.primary)

  translate(top = m.floatY) {
    drawCircle(p.primary, radius = 16f, center = Offset(52f, 48f))
    drawCenteredText(tm, "@", 52f, 47.5f, 15.5f, p.white)
  }

  withTransform({
    translate(top = m.floatSlowY)
    rotate(degrees = m.floatSlowRot, pivot = Offset(170f, 50f))
  }) {
    drawRoundRect(p.card, Offset(148f, 34f), Size(44f, 32f), CornerRadius(8f, 8f))
    drawRoundRect(p.primary, Offset(148f, 34f), Size(44f, 32f), CornerRadius(8f, 8f), style = Stroke(2f))
    drawPath(MockupPaths.chatReceiptLines, p.muted, style = Stroke(2.5f, cap = StrokeCap.Round))
    drawCircle(p.emerald, radius = 3f, center = Offset(182f, 54f))
  }

  translate(top = m.bobY) {
    drawRoundRect(p.primaryDark, Offset(80f, 92f), Size(60f, 46f), CornerRadius(18f, 18f))
    rotate(degrees = m.waveRot, pivot = Offset(138f, 106f)) {
      drawPath(MockupPaths.chatWaveArm, p.skin1, style = Stroke(9f, cap = StrokeCap.Round))
    }
    drawCircle(p.skin1, radius = 22f, center = Offset(110f, 66f))
    drawPath(MockupPaths.chatHair, p.hair1)
    drawBlinkEyes(102f, 118f, 67f, 2.5f, p.ink, m.blinkScaleY)
    drawPath(MockupPaths.chatSmile, p.ink, style = Stroke(2.3f, cap = StrokeCap.Round))
    drawCircle(p.white.copy(alpha = 0.22f), radius = 9f, center = Offset(110f, 115f))
  }
}

private fun DrawScope.drawActivity(p: CoShareIllustrationPalette, m: IllustrationMotion) {
  drawOvalShadow(110f, 144f, 74f, 10f, p.primary)

  // Open ledger book
  translate(top = m.bobY) {
    drawRoundRect(p.primary, Offset(46f, 76f), Size(128f, 62f), CornerRadius(10f, 10f))
    drawRoundRect(p.card, Offset(53f, 70f), Size(55f, 60f), CornerRadius(5f, 5f))
    drawRoundRect(p.muted, Offset(53f, 70f), Size(55f, 60f), CornerRadius(5f, 5f), style = Stroke(1.5f))
    drawRoundRect(p.card, Offset(112f, 70f), Size(55f, 60f), CornerRadius(5f, 5f))
    drawRoundRect(p.muted, Offset(112f, 70f), Size(55f, 60f), CornerRadius(5f, 5f), style = Stroke(1.5f))
    drawPath(MockupPaths.activityLines, p.muted, style = Stroke(2.5f, cap = StrokeCap.Round))

    scale(scaleX = m.pulseScale, scaleY = m.pulseScale, pivot = Offset(145f, 112f)) {
      drawCircle(p.emerald.copy(alpha = 0.18f), radius = 10f, center = Offset(145f, 112f))
      drawCircle(p.emerald.copy(alpha = m.pulseAlpha), radius = 10f, center = Offset(145f, 112f), style = Stroke(1.8f))
    }
    drawPath(MockupPaths.activityCheck, p.emerald, style = Stroke(2f, cap = StrokeCap.Round, join = StrokeJoin.Round))
  }

  // Fountain pen
  withTransform({
    translate(left = m.penX, top = m.penY)
    rotate(degrees = m.penRot, pivot = Offset(118f, 52f))
  }) {
    rotate(degrees = -40f, pivot = Offset(130f, 34f)) {
      drawRoundRect(p.primaryLight, Offset(130f, 34f), Size(44f, 10f), CornerRadius(4f, 4f))
      drawRoundRect(p.primaryDark, Offset(130f, 34f), Size(44f, 10f), CornerRadius(4f, 4f), style = Stroke(1.8f))
    }
    drawPath(MockupPaths.activityPenNib, p.coinFill)
    drawPath(MockupPaths.activityPenNib, p.primaryDark, style = Stroke(1.2f))
  }

  // Peeking mascot
  translate(top = m.bobDelayedY) {
    drawCircle(p.skin2, radius = 18f, center = Offset(110f, 52f))
    drawPath(MockupPaths.activityHair, p.hair2)
    drawBlinkEyes(104f, 116f, 54f, 2.2f, p.ink, m.blinkScaleY)
    drawPath(MockupPaths.activitySmile, p.ink, style = Stroke(1.8f, cap = StrokeCap.Round))
  }
}

private fun DrawScope.drawWelcome(
  p: CoShareIllustrationPalette,
  m: IllustrationMotion,
  tm: TextMeasurer,
  symbol: String,
) {
  drawOvalShadow(120f, 146f, 96f, 11f, p.primary)
  drawCircle(p.primary.copy(alpha = 0.08f), radius = 62f, center = Offset(120f, 78f))

  translate(top = m.floatY) {
    drawCoin(120f, 22f, 14f, p, tm, symbol, strokeWidth = 2f)
  }

  withTransform({
    translate(top = m.floatSlowY)
    rotate(degrees = m.floatSlowRot, pivot = Offset(201f, 49f))
  }) {
    drawRoundRect(p.card, Offset(180f, 34f), Size(42f, 30f), CornerRadius(8f, 8f))
    drawRoundRect(p.primary, Offset(180f, 34f), Size(42f, 30f), CornerRadius(8f, 8f), style = Stroke(2f))
    drawPath(MockupPaths.welcomeCardLines, p.muted, style = Stroke(2.5f, cap = StrokeCap.Round))
    drawCircle(p.emerald, radius = 4f, center = Offset(212f, 53f))
  }

  drawSparkle(MockupPaths.welcomeSparkle, p.primaryLight, m.sparkleScale, m.sparkleAlpha)

  // Left partner
  translate(top = m.bobDelayedY) {
    drawRoundRect(p.primaryLight, Offset(34f, 96f), Size(38f, 42f), CornerRadius(14f, 14f))
    drawCircle(p.skin1, radius = 18f, center = Offset(53f, 74f))
    drawPath(MockupPaths.welcomeLeftHair, p.hair1)
    drawBlinkEyes(48f, 59f, 75f, 2.2f, p.ink, m.blinkScaleY)
    drawPath(MockupPaths.welcomeLeftSmile, p.ink, style = Stroke(1.9f, cap = StrokeCap.Round))
  }

  // Right partner
  translate(top = m.bobDelayedY) {
    drawRoundRect(p.primaryDark, Offset(168f, 96f), Size(38f, 42f), CornerRadius(14f, 14f))
    drawCircle(p.skin2, radius = 18f, center = Offset(187f, 74f))
    drawPath(MockupPaths.welcomeRightHair, p.hair2)
    drawBlinkEyes(181f, 192f, 75f, 2.2f, p.ink, m.blinkScaleY)
    drawPath(MockupPaths.welcomeRightSmile, p.ink, style = Stroke(1.9f, cap = StrokeCap.Round))
  }

  // Center partner
  translate(top = m.bobY) {
    drawRoundRect(p.primary, Offset(92f, 84f), Size(56f, 54f), CornerRadius(18f, 18f))
    drawCircle(p.skin2, radius = 21f, center = Offset(120f, 60f))
    drawPath(MockupPaths.welcomeCenterHair, p.hair1)
    drawBlinkEyes(113f, 127f, 61f, 2.5f, p.ink, m.blinkScaleY)
    drawPath(MockupPaths.welcomeCenterSmile, p.ink, style = Stroke(2.2f, cap = StrokeCap.Round))

    scale(scaleX = m.pulseScale, scaleY = m.pulseScale, pivot = Offset(120f, 112f)) {
      drawCircle(p.white.copy(alpha = 0.22f * m.pulseAlpha), radius = 13f, center = Offset(120f, 112f))
    }
    drawPath(MockupPaths.welcomeCheck, p.white, style = Stroke(3f, cap = StrokeCap.Round, join = StrokeJoin.Round))
  }
}

// === Tier 2 Matching Media Hub Illustrations ===

private fun DrawScope.drawMediaPhotos(p: CoShareIllustrationPalette, m: IllustrationMotion) {
  drawOvalShadow(110f, 142f, 74f, 10f, p.primary)
  drawCircle(p.primary.copy(alpha = 0.08f), radius = 52f, center = Offset(110f, 78f))
  drawSparkle(MockupPaths.mediaSparkle, p.amber, m.sparkleScale, m.sparkleAlpha)
  drawSparkle(MockupPaths.mediaSparkleLeft, p.primaryLight, m.sparkleDelayedScale, m.sparkleDelayedAlpha)

  // Tilted back photo frame
  rotate(degrees = -10f, pivot = Offset(92f, 86f)) {
    drawRoundRect(p.card, Offset(60f, 44f), Size(74f, 86f), CornerRadius(12f, 12f))
    drawRoundRect(p.muted, Offset(60f, 44f), Size(74f, 86f), CornerRadius(12f, 12f), style = Stroke(2f))
    drawRoundRect(p.primary.copy(alpha = 0.14f), Offset(68f, 52f), Size(58f, 56f), CornerRadius(8f, 8f))
  }

  // Front polaroid buddy
  translate(top = m.bobY) {
    rotate(degrees = 6f, pivot = Offset(112f, 86f)) {
      drawRoundRect(p.card, Offset(70f, 40f), Size(78f, 92f), CornerRadius(14f, 14f))
      drawRoundRect(p.primary, Offset(70f, 40f), Size(78f, 92f), CornerRadius(14f, 14f), style = Stroke(2.4f))
      drawRoundRect(p.primary.copy(alpha = 0.14f), Offset(78f, 48f), Size(62f, 56f), CornerRadius(8f, 8f))
      drawCircle(p.coinFill, radius = 8f, center = Offset(124f, 64f))
      drawPath(MockupPaths.mountain, p.primary.copy(alpha = 0.72f))
      drawRoundRect(p.muted, Offset(84f, 113f), Size(38f, 5f), CornerRadius(2.5f, 2.5f))
    }
  }

  // Floating camera shutter badge
  translate(top = m.floatY) {
    drawCircle(p.emerald, radius = 15f, center = Offset(154f, 98f))
    drawCircle(p.white, radius = 6f, center = Offset(154f, 98f), style = Stroke(2.2f))
    drawCircle(p.white, radius = 2.5f, center = Offset(154f, 98f))
  }
}

private fun DrawScope.drawMediaDocs(p: CoShareIllustrationPalette, m: IllustrationMotion) {
  drawOvalShadow(110f, 142f, 74f, 10f, p.primary)
  drawCircle(p.primary.copy(alpha = 0.08f), radius = 52f, center = Offset(110f, 78f))
  drawSparkle(MockupPaths.mediaSparkle, p.primaryLight, m.sparkleScale, m.sparkleAlpha)

  // Back sheet
  rotate(degrees = -7f, pivot = Offset(102f, 90f)) {
    drawRoundRect(p.primary.copy(alpha = 0.18f), Offset(66f, 46f), Size(68f, 84f), CornerRadius(12f, 12f))
    drawRoundRect(p.primary, Offset(66f, 46f), Size(68f, 84f), CornerRadius(12f, 12f), style = Stroke(1.8f))
  }

  // Front document card
  translate(top = m.bobY) {
    drawRoundRect(p.card, Offset(74f, 42f), Size(66f, 88f), CornerRadius(12f, 12f))
    drawRoundRect(p.primary, Offset(74f, 42f), Size(66f, 88f), CornerRadius(12f, 12f), style = Stroke(2.4f))
    drawPath(MockupPaths.docFold, p.primary, style = Stroke(2f, cap = StrokeCap.Round, join = StrokeJoin.Round))
    drawRoundRect(p.primarySoftOrFill(), Offset(86f, 56f), Size(22f, 12f), CornerRadius(4f, 4f))
    drawPath(MockupPaths.mediaDocLines, p.muted, style = Stroke(3f, cap = StrokeCap.Round))
  }

  // Floating plus badge
  translate(top = m.floatY) {
    drawCircle(p.amber, radius = 13f, center = Offset(148f, 104f))
    drawLine(p.white, Offset(148f, 98f), Offset(148f, 110f), strokeWidth = 2.6f, cap = StrokeCap.Round)
    drawLine(p.white, Offset(142f, 104f), Offset(154f, 104f), strokeWidth = 2.6f, cap = StrokeCap.Round)
  }
}

private fun CoShareIllustrationPalette.primarySoftOrFill(): Color = primary.copy(alpha = 0.2f)

private fun DrawScope.drawMediaLinks(p: CoShareIllustrationPalette, m: IllustrationMotion) {
  drawOvalShadow(110f, 142f, 74f, 10f, p.primary)
  drawCircle(p.primary.copy(alpha = 0.08f), radius = 52f, center = Offset(110f, 78f))
  drawSparkle(MockupPaths.mediaSparkleLeft, p.amber, m.sparkleDelayedScale, m.sparkleDelayedAlpha)

  // Left link ring
  translate(top = m.bobY) {
    rotate(degrees = -28f, pivot = Offset(94f, 84f)) {
      drawRoundRect(p.primary.copy(alpha = 0.12f), Offset(64f, 66f), Size(60f, 34f), CornerRadius(17f, 17f))
      drawRoundRect(p.primary, Offset(64f, 66f), Size(60f, 34f), CornerRadius(17f, 17f), style = Stroke(7f))
    }
  }

  // Right link ring
  translate(top = m.bobDelayedY) {
    rotate(degrees = -28f, pivot = Offset(128f, 76f)) {
      drawRoundRect(p.card, Offset(98f, 58f), Size(60f, 34f), CornerRadius(17f, 17f))
      drawRoundRect(p.primaryDark, Offset(98f, 58f), Size(60f, 34f), CornerRadius(17f, 17f), style = Stroke(7f))
    }
  }

  // Floating check badge
  translate(top = m.floatY) {
    drawCircle(p.emerald, radius = 15f, center = Offset(162f, 54f))
    drawPath(MockupPaths.linkCheck, p.white, style = Stroke(2.8f, cap = StrokeCap.Round, join = StrokeJoin.Round))
  }
}

private fun DrawScope.drawMediaBookmarks(p: CoShareIllustrationPalette, m: IllustrationMotion) {
  drawOvalShadow(110f, 142f, 68f, 10f, p.primary)
  drawCircle(p.primary.copy(alpha = 0.08f), radius = 52f, center = Offset(110f, 78f))
  drawSparkle(MockupPaths.mediaSparkle, p.amber, m.sparkleScale, m.sparkleAlpha)
  drawSparkle(MockupPaths.mediaSparkleLeft, p.primaryLight, m.sparkleDelayedScale, m.sparkleDelayedAlpha)

  translate(top = m.bobY) {
    drawPath(MockupPaths.ribbon, p.primary.copy(alpha = 0.16f))
    drawPath(MockupPaths.ribbon, p.primary, style = Stroke(3f, join = StrokeJoin.Round))
    scale(scaleX = m.pulseScale, scaleY = m.pulseScale, pivot = Offset(110f, 82f)) {
      drawPath(MockupPaths.starShape, p.coinFill)
      drawPath(MockupPaths.starShape, p.coinStroke, style = Stroke(1.8f, join = StrokeJoin.Round))
    }
  }
}
