package com.example.game.ads

import android.app.Activity
import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.util.Log
import com.unity3d.ads.IUnityAdsInitializationListener
import com.unity3d.ads.IUnityAdsLoadListener
import com.unity3d.ads.IUnityAdsShowListener
import com.unity3d.ads.UnityAds
import com.unity3d.ads.UnityAdsShowOptions
import com.unity3d.services.core.configuration.AdsSdkInitializer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class AdsUiState(
  val isConfigured: Boolean = false,
  val isInitialized: Boolean = false,
  val isOnline: Boolean = false,
  val isInterstitialLoaded: Boolean = false,
  val isRewardedLoaded: Boolean = false,
  val isShowingAd: Boolean = false,
  val statusMessage: String? = null,
)

interface AdsController {
  val uiState: StateFlow<AdsUiState>
  val config: UnityAdsConfig
  fun initializeIfPossible()
  fun refreshConnectivity()
  fun preloadRewarded()
  fun preloadInterstitial()
  fun onGameOverReached(): Boolean
  fun showInterstitialIfEligible(activity: Activity, onClosed: () -> Unit)
  fun showRewardedAd(
    activity: Activity,
    onRewardGranted: () -> Unit,
    onNotGranted: (String) -> Unit,
  )
}

class UnityAdsController(
  private val context: Context,
  override val config: UnityAdsConfig = UnityAdsConfig.fromBuildConfig(),
  initialGamesSinceInterstitial: Int = 0,
) : AdsController {

  private val tag = "BlockPuzzle3DAds"
  private val sessionTracker = AdSessionTracker(initialGamesSinceInterstitial = initialGamesSinceInterstitial)

  private val _uiState =
    MutableStateFlow(
      AdsUiState(
        isConfigured = config.isConfigured,
        isOnline = isNetworkAvailable(context),
      ),
    )
  override val uiState: StateFlow<AdsUiState> = _uiState.asStateFlow()

  private var initializing = false
  private var sdkStartupInitialized = false

  override fun refreshConnectivity() {
    val online = isNetworkAvailable(context)
    _uiState.value = _uiState.value.copy(isOnline = online)
    if (online && config.isConfigured && !_uiState.value.isInitialized && !initializing) {
      initializeIfPossible()
    }
  }

  override fun initializeIfPossible() {
    val online = isNetworkAvailable(context)
    _uiState.value = _uiState.value.copy(isOnline = online, isConfigured = config.isConfigured)

    if (!config.isConfigured) {
      _uiState.value =
        _uiState.value.copy(
          statusMessage = "Unity Game ID not configured. Playing in offline-safe mode.",
        )
      return
    }
    if (!online) {
      _uiState.value =
        _uiState.value.copy(
          statusMessage = "Offline mode: ads paused, gameplay unaffected.",
        )
      return
    }
    if (_uiState.value.isInitialized || initializing) return

    initializing = true
    try {
      if (!sdkStartupInitialized) {
        AdsSdkInitializer().create(context.applicationContext)
        sdkStartupInitialized = true
      }
      UnityAds.initialize(
        context.applicationContext,
        config.gameId,
        config.testMode,
        object : IUnityAdsInitializationListener {
          override fun onInitializationComplete() {
            initializing = false
            Log.d(tag, "Unity Ads initialization complete (testMode=${config.testMode})")
            _uiState.value =
              _uiState.value.copy(
                isInitialized = true,
                statusMessage = null,
              )
            preloadInterstitial()
            preloadRewarded()
          }

          override fun onInitializationFailed(
            error: UnityAds.UnityAdsInitializationError?,
            message: String?,
          ) {
            initializing = false
            Log.w(tag, "Unity Ads init failed: $error - $message")
            _uiState.value =
              _uiState.value.copy(
                isInitialized = false,
                statusMessage = "Ads unavailable right now.",
              )
          }
        },
      )
    } catch (t: Throwable) {
      initializing = false
      Log.w(tag, "Unity Ads initialize exception", t)
      _uiState.value = _uiState.value.copy(isInitialized = false)
    }
  }

  override fun preloadInterstitial() {
    if (!_uiState.value.isInitialized || !isNetworkAvailable(context)) return
    try {
      UnityAds.load(
        config.interstitialPlacementId,
        object : IUnityAdsLoadListener {
          override fun onUnityAdsAdLoaded(placementId: String) {
            _uiState.value = _uiState.value.copy(isInterstitialLoaded = true)
          }

          override fun onUnityAdsFailedToLoad(
            placementId: String,
            error: UnityAds.UnityAdsLoadError,
            message: String,
          ) {
            Log.w(tag, "Interstitial failed to load: $error - $message")
            _uiState.value = _uiState.value.copy(isInterstitialLoaded = false)
          }
        },
      )
    } catch (_: Throwable) {
      _uiState.value = _uiState.value.copy(isInterstitialLoaded = false)
    }
  }

  override fun preloadRewarded() {
    if (!_uiState.value.isInitialized || !isNetworkAvailable(context)) return
    try {
      UnityAds.load(
        config.rewardedPlacementId,
        object : IUnityAdsLoadListener {
          override fun onUnityAdsAdLoaded(placementId: String) {
            _uiState.value = _uiState.value.copy(isRewardedLoaded = true)
          }

          override fun onUnityAdsFailedToLoad(
            placementId: String,
            error: UnityAds.UnityAdsLoadError,
            message: String,
          ) {
            Log.w(tag, "Rewarded failed to load: $error - $message")
            _uiState.value = _uiState.value.copy(isRewardedLoaded = false)
          }
        },
      )
    } catch (_: Throwable) {
      _uiState.value = _uiState.value.copy(isRewardedLoaded = false)
    }
  }

  override fun onGameOverReached(): Boolean {
    sessionTracker.onGameFinished()
    val online = isNetworkAvailable(context)
    return sessionTracker.shouldShowInterstitialOnGameOver(
      isAdLoaded = _uiState.value.isInterstitialLoaded,
      isOnline = online,
    )
  }

  fun currentGamesSinceInterstitial(): Int = sessionTracker.gamesSinceInterstitial

  override fun showInterstitialIfEligible(activity: Activity, onClosed: () -> Unit) {
    val state = _uiState.value
    if (!state.isInitialized || !state.isInterstitialLoaded || !isNetworkAvailable(context)) {
      onClosed()
      return
    }
    _uiState.value = state.copy(isInterstitialLoaded = false, isShowingAd = true)
    try {
      UnityAds.show(
        activity,
        config.interstitialPlacementId,
        UnityAdsShowOptions(),
        object : IUnityAdsShowListener {
          override fun onUnityAdsShowFailure(
            placementId: String,
            error: UnityAds.UnityAdsShowError,
            message: String,
          ) {
            Log.w(tag, "Interstitial show failed: $error - $message")
            _uiState.value = _uiState.value.copy(isShowingAd = false)
            preloadInterstitial()
            onClosed()
          }

          override fun onUnityAdsShowStart(placementId: String) {
            sessionTracker.markInterstitialShown()
          }

          override fun onUnityAdsShowClick(placementId: String) = Unit

          override fun onUnityAdsShowComplete(
            placementId: String,
            state: UnityAds.UnityAdsShowCompletionState,
          ) {
            _uiState.value = _uiState.value.copy(isShowingAd = false)
            preloadInterstitial()
            onClosed()
          }
        },
      )
    } catch (_: Throwable) {
      _uiState.value = _uiState.value.copy(isShowingAd = false)
      onClosed()
    }
  }

  override fun showRewardedAd(
    activity: Activity,
    onRewardGranted: () -> Unit,
    onNotGranted: (String) -> Unit,
  ) {
    val state = _uiState.value
    if (!config.isConfigured) {
      onNotGranted("Unity Ads ID is not configured yet.")
      return
    }
    if (!isNetworkAvailable(context)) {
      onNotGranted("No internet connection. Rewarded video unavailable offline.")
      return
    }
    if (!state.isInitialized || !state.isRewardedLoaded) {
      preloadRewarded()
      onNotGranted("Rewarded video is still loading. Try again in a moment.")
      return
    }

    _uiState.value = state.copy(isRewardedLoaded = false, isShowingAd = true)
    try {
      UnityAds.show(
        activity,
        config.rewardedPlacementId,
        UnityAdsShowOptions(),
        object : IUnityAdsShowListener {
          override fun onUnityAdsShowFailure(
            placementId: String,
            error: UnityAds.UnityAdsShowError,
            message: String,
          ) {
            _uiState.value = _uiState.value.copy(isShowingAd = false)
            preloadRewarded()
            onNotGranted("Ad could not be displayed.")
          }

          override fun onUnityAdsShowStart(placementId: String) = Unit

          override fun onUnityAdsShowClick(placementId: String) = Unit

          override fun onUnityAdsShowComplete(
            placementId: String,
            completionState: UnityAds.UnityAdsShowCompletionState,
          ) {
            _uiState.value = _uiState.value.copy(isShowingAd = false)
            preloadRewarded()
            when (AdSessionTracker.evaluateRewardCompletion(completionState)) {
              RewardOutcome.GRANTED -> onRewardGranted()
              RewardOutcome.SKIPPED_OR_INCOMPLETE ->
                onNotGranted("Watch the full video to claim your reward.")
              RewardOutcome.FAILED_TO_SHOW ->
                onNotGranted("Ad playback failed.")
            }
          }
        },
      )
    } catch (_: Throwable) {
      _uiState.value = _uiState.value.copy(isShowingAd = false)
      onNotGranted("Ad playback unavailable.")
    }
  }

  companion object {
    fun isNetworkAvailable(context: Context): Boolean {
      return try {
        val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
          ?: return false
        val network = cm.activeNetwork ?: return false
        val caps = cm.getNetworkCapabilities(network) ?: return false
        caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
      } catch (_: Throwable) {
        false
      }
    }
  }
}
