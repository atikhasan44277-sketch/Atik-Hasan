package com.example.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.LocalShipping
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.SubcomposeLayout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.theme.ExpressGreen
import com.example.ui.theme.NavyPrimary
import com.example.ui.theme.NavyRoyal
import com.example.ui.theme.NavySoft

enum class MarqueeDirection {
  /** Glides continuously from the right edge toward the left edge (←). */
  RIGHT_TO_LEFT,

  /** Glides continuously from the left edge toward the right edge (→). */
  LEFT_TO_RIGHT,
}

@Composable
fun SameDayHighlightMarquee(
  modifier: Modifier = Modifier,
  onClick: (() -> Unit)? = null,
) {
  val arabicHeadline = stringResource(R.string.marquee_arabic_same_day)
  val englishHeadline = stringResource(R.string.marquee_english_same_day)

  val containerModifier =
    modifier
      .fillMaxWidth()
      .background(
        Brush.horizontalGradient(
          colors = listOf(NavyPrimary, NavyRoyal, ExpressGreen)
        )
      )
      .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
      .semantics {
        contentDescription = "$arabicHeadline — $englishHeadline"
      }
      .testTag("top_same_day_marquee")

  Column(modifier = containerModifier) {
    // Top lane: Arabic text gliding Right-to-Left (←) purely on RenderThread via graphicsLayer
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Rtl) {
      SeamlessMarqueeStrip(
        direction = MarqueeDirection.RIGHT_TO_LEFT,
        durationMillis = 15000,
        gapWidth = 36.dp,
        modifier =
          Modifier.fillMaxWidth()
            .padding(vertical = 5.dp)
            .testTag("marquee_arabic_rtl"),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = Icons.Filled.LocalShipping,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(14.dp),
          )
          Text(
            text = arabicHeadline,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            color = Color.White,
            maxLines = 1,
            softWrap = false,
          )
        }
      }
    }

    HorizontalDivider(
      thickness = 0.5.dp,
      color = Color(0x38FFFFFF),
    )

    // Bottom lane: English text gliding Left-to-Right (→) purely on RenderThread via graphicsLayer
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
      SeamlessMarqueeStrip(
        direction = MarqueeDirection.LEFT_TO_RIGHT,
        durationMillis = 15000,
        gapWidth = 36.dp,
        modifier =
          Modifier.fillMaxWidth()
            .background(Color(0x1F000000))
            .padding(vertical = 5.dp)
            .testTag("marquee_english_ltr"),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Box(
            modifier =
              Modifier.height(14.dp)
                .background(ExpressGreen, shape = MaterialTheme.shapes.extraSmall)
                .padding(horizontal = 5.dp),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = "4–5H",
              style = MaterialTheme.typography.labelSmall,
              fontWeight = FontWeight.ExtraBold,
              color = Color.White,
              maxLines = 1,
            )
          }
          Text(
            text = englishHeadline,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.Bold,
            color = NavySoft,
            maxLines = 1,
            softWrap = false,
          )
        }
      }
    }
  }
}

@Composable
private fun SeamlessMarqueeStrip(
  direction: MarqueeDirection,
  durationMillis: Int,
  gapWidth: Dp,
  modifier: Modifier = Modifier,
  content: @Composable () -> Unit,
) {
  val density = LocalDensity.current
  val gapPx = remember(density, gapWidth) { with(density) { gapWidth.roundToPx() } }
  val infiniteTransition = rememberInfiniteTransition(label = "tts_marquee")
  // Note: progressState is intentionally NOT delegated with `by`, so reading `progressState.value`
  // inside `graphicsLayer { ... }` avoids triggering recomposition or relayout on animation frames.
  val progressState =
    infiniteTransition.animateFloat(
      initialValue = 0f,
      targetValue = 1f,
      animationSpec =
        infiniteRepeatable(
          animation = tween(durationMillis = durationMillis, easing = LinearEasing),
          repeatMode = RepeatMode.Restart,
        ),
      label = "tts_marquee_progress",
    )

  SubcomposeLayout(
    modifier = modifier.fillMaxWidth().clipToBounds(),
  ) { constraints ->
    val viewportWidth = if (constraints.hasBoundedWidth) constraints.maxWidth else 0
    val samplePlaceables =
      subcompose("sample", content).map {
        it.measure(
          Constraints(
            minWidth = 0,
            maxWidth = Constraints.Infinity,
            minHeight = 0,
            maxHeight = constraints.maxHeight,
          )
        )
      }

    val singleWidth = samplePlaceables.maxOfOrNull { it.width } ?: 0
    val height = samplePlaceables.maxOfOrNull { it.height } ?: 0

    if (singleWidth <= 0 || viewportWidth <= 0 || height <= 0) {
      return@SubcomposeLayout layout(viewportWidth, height) {}
    }

    val cycleWidth = (singleWidth + gapPx).coerceAtLeast(1)
    val copies = ((viewportWidth / cycleWidth) + 2).coerceIn(2, 16)

    val stripPlaceables =
      subcompose("strip") {
        Box(
          modifier =
            Modifier.graphicsLayer {
              val delta = progressState.value * cycleWidth.toFloat()
              translationX =
                when (direction) {
                  MarqueeDirection.RIGHT_TO_LEFT -> -delta
                  MarqueeDirection.LEFT_TO_RIGHT -> delta - cycleWidth.toFloat()
                }
            }
        ) {
          Row(
            horizontalArrangement = Arrangement.spacedBy(gapWidth),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            repeat(copies) {
              content()
            }
          }
        }
      }.map {
        it.measure(
          Constraints(
            minWidth = 0,
            maxWidth = Constraints.Infinity,
            minHeight = height,
            maxHeight = height,
          )
        )
      }

    layout(width = viewportWidth, height = height) {
      stripPlaceables.forEach { it.place(0, 0) }
    }
  }
}
