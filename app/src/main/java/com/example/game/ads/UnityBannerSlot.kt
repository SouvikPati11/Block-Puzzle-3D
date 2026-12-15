package com.example.game.ads

import android.app.Activity
import android.widget.FrameLayout
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.unity3d.services.banners.BannerErrorInfo
import com.unity3d.services.banners.BannerView
import com.unity3d.services.banners.UnityBannerSize

/**
 * Displays a real Unity BannerView at the bottom of the Home Screen when Unity Ads
 * is configured, initialized, and online. Never renders fake ads offline.
 */
@Composable
fun UnityBannerSlot(
  adsUiState: AdsUiState,
  bannerPlacementId: String,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val activity = context as? Activity
  if (!adsUiState.isConfigured || !adsUiState.isInitialized || !adsUiState.isOnline || activity == null) {
    return
  }

  var bannerLoaded by remember { mutableStateOf(false) }
  val bannerView =
    remember(activity, bannerPlacementId) {
      BannerView(activity, bannerPlacementId, UnityBannerSize(320, 50))
    }

  DisposableEffect(bannerView) {
    bannerView.listener =
      object : BannerView.IListener {
        override fun onBannerLoaded(banner: BannerView) {
          bannerLoaded = true
        }

        override fun onBannerShown(banner: BannerView) = Unit

        override fun onBannerClick(banner: BannerView) = Unit

        override fun onBannerFailedToLoad(banner: BannerView, errorInfo: BannerErrorInfo) {
          bannerLoaded = false
        }

        override fun onBannerLeftApplication(banner: BannerView) = Unit
      }
    bannerView.load()

    onDispose {
      bannerView.destroy()
    }
  }

  if (bannerLoaded) {
    Box(
      modifier = modifier.fillMaxWidth().height(54.dp).testTag("unity_banner_slot"),
      contentAlignment = Alignment.Center,
    ) {
      AndroidView(
        factory = { ctx ->
          FrameLayout(ctx).apply {
            (bannerView.parent as? android.view.ViewGroup)?.removeView(bannerView)
            addView(bannerView)
          }
        },
      )
    }
  }
}
