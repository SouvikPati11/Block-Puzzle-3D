package com.example.game.ads

import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.widget.FrameLayout
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView

/**
 * Displays the preloaded Unity BannerAd view cleanly in Home or Game Over safe areas
 * when Unity Ads is configured, initialized, and online. Never overlaps board controls
 * and never triggers unnecessary reloads across screen transitions.
 */
@Composable
fun UnityBannerSlot(
  adsUiState: AdsUiState,
  bannerView: View?,
  modifier: Modifier = Modifier,
) {
  if (!adsUiState.isConfigured || !adsUiState.isInitialized || !adsUiState.isOnline || bannerView == null) {
    return
  }

  val containerHolder = remember { arrayOfNulls<FrameLayout>(1) }

  DisposableEffect(bannerView) {
    onDispose {
      containerHolder[0]?.removeView(bannerView)
    }
  }

  Box(
    modifier = modifier.fillMaxWidth().height(54.dp).testTag("unity_banner_slot"),
    contentAlignment = Alignment.Center,
  ) {
    AndroidView(
      factory = { ctx ->
        FrameLayout(ctx).apply {
          containerHolder[0] = this
          (bannerView.parent as? ViewGroup)?.removeView(bannerView)
          addView(
            bannerView,
            FrameLayout.LayoutParams(
              ViewGroup.LayoutParams.WRAP_CONTENT,
              ViewGroup.LayoutParams.WRAP_CONTENT,
              Gravity.CENTER,
            ),
          )
        }
      },
      update = { container ->
        containerHolder[0] = container
        if (bannerView.parent !== container) {
          (bannerView.parent as? ViewGroup)?.removeView(bannerView)
          container.addView(
            bannerView,
            FrameLayout.LayoutParams(
              ViewGroup.LayoutParams.WRAP_CONTENT,
              ViewGroup.LayoutParams.WRAP_CONTENT,
              Gravity.CENTER,
            ),
          )
        }
      },
    )
  }
}
