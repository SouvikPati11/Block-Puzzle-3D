package com.example.game.ads

import android.app.Activity
import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.os.Handler
import android.os.Looper
import android.util.Log
import android.view.View
import com.example.BuildConfig
import com.unity3d.ads.AdExpiredListener
import com.unity3d.ads.BannerAd
import com.unity3d.ads.BannerConfiguration
import com.unity3d.ads.BannerShowListener
import com.unity3d.ads.BannerSize
import com.unity3d.ads.InitializationConfiguration
import com.unity3d.ads.InitializationListener
import com.unity3d.ads.InterstitialAd
import com.unity3d.ads.InterstitialShowListener
import com.unity3d.ads.LoadConfiguration
import com.unity3d.ads.LoadListener
import com.unity3d.ads.LogLevel
import com.unity3d.ads.RewardedAd
import com.unity3d.ads.RewardedShowListener
import com.unity3d.ads.ShowConfiguration
import com.unity3d.ads.ShowFinishState
import com.unity3d.ads.UnityAds
import com.unity3d.ads.UnityAdsError
import com.unity3d.services.core.configuration.AdsSdkInitializer
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

data class AdsUiState(
  val isConfigured: Boolean = false,
  val isInitialized: Boolean = false,
  val isOnline: Boolean = false,
  val isBannerLoaded: Boolean = false,
  val isInterstitialLoaded: Boolean = false,
  val isRewardedLoaded: Boolean = false,
  val isShowingAd: Boolean = false,
  val statusMessage: String? = null,
)

interface AdsController {
  val uiState: StateFlow<AdsUiState>
  val bannerView: StateFlow<View?>
  val config: UnityAdsConfig
  fun syncPersistedGamesCount(count: Int)
  fun currentGamesSinceInterstitial(): Int
  fun initializeIfPossible()
  fun refreshConnectivity()
  fun preloadBanner()
  fun preloadRewarded()
  fun preloadInterstitial()
  fun onGameOverReached(): Boolean
  fun showInterstitialIfEligible(activity: Activity, onClosed: () -> Unit)
  fun showRewardedAd(
    activity: Activity,
    onRewardGranted: () -> Unit,
    onNotGranted: (String) -> Unit,
  )
  fun release()
}

class UnityAdsController(
  context: Context,
  override val config: UnityAdsConfig = UnityAdsConfig.fromBuildConfig(),
  initialGamesSinceInterstitial: Int = 0,
) : AdsController {

  private val appContext = context.applicationContext
  private val tag = "BlockPuzzle3DAds"
  private val mainHandler = Handler(Looper.getMainLooper())
  private val sessionTracker =
    AdSessionTracker(initialGamesSinceInterstitial = initialGamesSinceInterstitial)

  private val _uiState =
    MutableStateFlow(
      AdsUiState(
        isConfigured = config.isConfigured,
        isOnline = isNetworkAvailable(appContext),
      ),
    )
  override val uiState: StateFlow<AdsUiState> = _uiState.asStateFlow()

  private val _bannerView = MutableStateFlow<View?>(null)
  override val bannerView: StateFlow<View?> = _bannerView.asStateFlow()

  private var initializing = false
  private var sdkStartupInitialized = false
  private var loadingBanner = false
  private var loadingInterstitial = false
  private var loadingRewarded = false

  private var loadedBannerAd: BannerAd? = null
  private var loadedInterstitialAd: InterstitialAd? = null
  private var loadedRewardedAd: RewardedAd? = null

  private var networkCallbackRegistered = false
  private val networkCallback =
    object : ConnectivityManager.NetworkCallback() {
      override fun onAvailable(network: Network) {
        mainHandler.post { refreshConnectivity() }
      }

      override fun onLost(network: Network) {
        mainHandler.post {
          val online = isNetworkAvailable(appContext)
          _uiState.value =
            _uiState.value.copy(
              isOnline = online,
              statusMessage = if (online) null else "Offline mode: ads paused, gameplay unaffected.",
            )
        }
      }
    }

  init {
    registerConnectivityMonitor()
  }

  private fun registerConnectivityMonitor() {
    if (networkCallbackRegistered) return
    try {
      val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
      if (cm != null) {
        cm.registerDefaultNetworkCallback(networkCallback)
        networkCallbackRegistered = true
      }
    } catch (t: Throwable) {
      Log.d(tag, "NetworkCallback unavailable: ${t.message}")
    }
  }

  override fun syncPersistedGamesCount(count: Int) {
    sessionTracker.syncPersistedCount(count)
  }

  override fun currentGamesSinceInterstitial(): Int = sessionTracker.gamesSinceInterstitial

  override fun refreshConnectivity() {
    val online = isNetworkAvailable(appContext)
    _uiState.value =
      _uiState.value.copy(
        isOnline = online,
        statusMessage = if (online) null else "Offline mode: ads paused, gameplay unaffected.",
      )
    if (online && config.isConfigured) {
      if (!_uiState.value.isInitialized && !initializing) {
        initializeIfPossible()
      } else if (_uiState.value.isInitialized) {
        preloadMissingAds()
      }
    }
  }

  override fun initializeIfPossible() {
    val online = isNetworkAvailable(appContext)
    _uiState.value = _uiState.value.copy(isOnline = online, isConfigured = config.isConfigured)

    if (!config.isConfigured) {
      val missingKeys = config.missingOrInvalidFields.joinToString(", ")
      _uiState.value =
        _uiState.value.copy(
          statusMessage =
            if (missingKeys.isNotEmpty()) {
              "Unity Ads configuration incomplete ($missingKeys). Playing in offline-safe mode."
            } else {
              "Unity Ads ID is not configured. Playing in offline-safe mode."
            },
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

    if (UnityAds.isInitialized) {
      initializing = false
      if (!_uiState.value.isInitialized) {
        _uiState.value = _uiState.value.copy(isInitialized = true, statusMessage = null)
      }
      preloadMissingAds()
      return
    }

    if (_uiState.value.isInitialized || initializing) return

    initializing = true
    try {
      if (!sdkStartupInitialized) {
        AdsSdkInitializer().create(appContext)
        sdkStartupInitialized = true
      }

      val initConfig =
        InitializationConfiguration.Builder(config.gameId)
          .withContext(appContext)
          .withTestMode(config.testMode)
          .withLogLevel(if (BuildConfig.DEBUG) LogLevel.DEBUG else LogLevel.ERROR)
          .build()

      UnityAds.initialize(
        initConfig,
        InitializationListener { error: UnityAdsError? ->
          mainHandler.post {
            initializing = false
            if (error == null) {
              Log.d(tag, "Unity Ads initialized (testMode=${config.testMode})")
              _uiState.value =
                _uiState.value.copy(
                  isInitialized = true,
                  statusMessage = null,
                )
              preloadMissingAds()
            } else {
              Log.w(tag, "Unity Ads init failed (${error.code}): ${error.message}")
              _uiState.value =
                _uiState.value.copy(
                  isInitialized = false,
                  statusMessage = "Ads unavailable right now.",
                )
            }
          }
        },
      )
    } catch (t: Throwable) {
      initializing = false
      Log.w(tag, "Unity Ads initialize exception", t)
      _uiState.value = _uiState.value.copy(isInitialized = false)
    }
  }

  private fun preloadMissingAds() {
    if (loadedBannerAd == null) preloadBanner()
    if (loadedInterstitialAd == null) preloadInterstitial()
    if (loadedRewardedAd == null) preloadRewarded()
  }

  override fun preloadBanner() {
    if (!_uiState.value.isInitialized || !isNetworkAvailable(appContext)) return
    if (loadedBannerAd != null || loadingBanner) return
    loadingBanner = true

    try {
      val showListener =
        object : BannerShowListener {
          override fun onImpression(bannerAd: BannerAd) = Unit

          override fun onClicked(bannerAd: BannerAd) = Unit

          override fun onFailedToShow(bannerAd: BannerAd, error: UnityAdsError) {
            Log.w(tag, "Banner failed to show (${error.code}): ${error.message}")
            mainHandler.post {
              if (loadedBannerAd === bannerAd) {
                loadedBannerAd = null
                _bannerView.value = null
                _uiState.value = _uiState.value.copy(isBannerLoaded = false)
              }
            }
          }
        }

      val bannerConfig =
        BannerConfiguration.Builder(config.bannerPlacementId, BannerSize.standard, showListener)
          .build()

      BannerAd.load(
        bannerConfig,
        LoadListener<BannerAd> { ad, error ->
          mainHandler.post {
            loadingBanner = false
            if (ad != null && error == null) {
              ad.onAdExpired =
                AdExpiredListener<BannerAd> { expiredAd ->
                  mainHandler.post {
                    if (loadedBannerAd === expiredAd) {
                      loadedBannerAd = null
                      _bannerView.value = null
                      _uiState.value = _uiState.value.copy(isBannerLoaded = false)
                      preloadBanner()
                    }
                  }
                }
              loadedBannerAd = ad
              _bannerView.value = ad.view
              _uiState.value = _uiState.value.copy(isBannerLoaded = true)
            } else {
              Log.w(tag, "Banner failed to load (${error?.code}): ${error?.message}")
              loadedBannerAd = null
              _bannerView.value = null
              _uiState.value = _uiState.value.copy(isBannerLoaded = false)
            }
          }
        },
      )
    } catch (t: Throwable) {
      loadingBanner = false
      Log.w(tag, "Banner load exception", t)
      _uiState.value = _uiState.value.copy(isBannerLoaded = false)
    }
  }

  override fun preloadInterstitial() {
    if (!_uiState.value.isInitialized || !isNetworkAvailable(appContext)) return
    if (loadedInterstitialAd != null || loadingInterstitial) return
    loadingInterstitial = true

    try {
      val loadConfig = LoadConfiguration.Builder(config.interstitialPlacementId).build()
      InterstitialAd.load(
        loadConfig,
        LoadListener<InterstitialAd> { ad, error ->
          mainHandler.post {
            loadingInterstitial = false
            if (ad != null && error == null) {
              ad.onAdExpired =
                AdExpiredListener<InterstitialAd> { expiredAd ->
                  mainHandler.post {
                    if (loadedInterstitialAd === expiredAd) {
                      loadedInterstitialAd = null
                      _uiState.value = _uiState.value.copy(isInterstitialLoaded = false)
                      preloadInterstitial()
                    }
                  }
                }
              loadedInterstitialAd = ad
              _uiState.value = _uiState.value.copy(isInterstitialLoaded = true)
            } else {
              Log.w(tag, "Interstitial failed to load (${error?.code}): ${error?.message}")
              loadedInterstitialAd = null
              _uiState.value = _uiState.value.copy(isInterstitialLoaded = false)
            }
          }
        },
      )
    } catch (t: Throwable) {
      loadingInterstitial = false
      Log.w(tag, "Interstitial load exception", t)
      _uiState.value = _uiState.value.copy(isInterstitialLoaded = false)
    }
  }

  override fun preloadRewarded() {
    if (!_uiState.value.isInitialized || !isNetworkAvailable(appContext)) return
    if (loadedRewardedAd != null || loadingRewarded) return
    loadingRewarded = true

    try {
      val loadConfig = LoadConfiguration.Builder(config.rewardedPlacementId).build()
      RewardedAd.load(
        loadConfig,
        LoadListener<RewardedAd> { ad, error ->
          mainHandler.post {
            loadingRewarded = false
            if (ad != null && error == null) {
              ad.onAdExpired =
                AdExpiredListener<RewardedAd> { expiredAd ->
                  mainHandler.post {
                    if (loadedRewardedAd === expiredAd) {
                      loadedRewardedAd = null
                      _uiState.value = _uiState.value.copy(isRewardedLoaded = false)
                      preloadRewarded()
                    }
                  }
                }
              loadedRewardedAd = ad
              _uiState.value = _uiState.value.copy(isRewardedLoaded = true)
            } else {
              Log.w(tag, "Rewarded failed to load (${error?.code}): ${error?.message}")
              loadedRewardedAd = null
              _uiState.value = _uiState.value.copy(isRewardedLoaded = false)
            }
          }
        },
      )
    } catch (t: Throwable) {
      loadingRewarded = false
      Log.w(tag, "Rewarded load exception", t)
      _uiState.value = _uiState.value.copy(isRewardedLoaded = false)
    }
  }

  override fun onGameOverReached(): Boolean {
    sessionTracker.onGameFinished()
    refreshConnectivity()
    val online = isNetworkAvailable(appContext)
    return sessionTracker.shouldShowInterstitialOnGameOver(
      isAdLoaded = loadedInterstitialAd != null && _uiState.value.isInterstitialLoaded,
      isOnline = online,
    )
  }

  override fun showInterstitialIfEligible(activity: Activity, onClosed: () -> Unit) {
    val state = _uiState.value
    val ad = loadedInterstitialAd
    if (
      activity.isFinishing ||
      activity.isDestroyed ||
      !state.isInitialized ||
      !state.isInterstitialLoaded ||
      ad == null ||
      !isNetworkAvailable(appContext)
    ) {
      onClosed()
      return
    }

    loadedInterstitialAd = null
    _uiState.value = state.copy(isInterstitialLoaded = false, isShowingAd = true)

    var callbackInvoked = false
    fun completeOnce() {
      if (callbackInvoked) return
      callbackInvoked = true
      _uiState.value = _uiState.value.copy(isShowingAd = false)
      preloadInterstitial()
      onClosed()
    }

    try {
      ad.show(
        activity,
        ShowConfiguration.Builder().build(),
        object : InterstitialShowListener {
          override fun onStarted(ad: InterstitialAd) {
            sessionTracker.markInterstitialShown()
          }

          override fun onClicked(ad: InterstitialAd) = Unit

          override fun onCompleted(ad: InterstitialAd, state: ShowFinishState) {
            mainHandler.post { completeOnce() }
          }

          override fun onFailed(ad: InterstitialAd, error: UnityAdsError) {
            Log.w(tag, "Interstitial show failed (${error.code}): ${error.message}")
            mainHandler.post { completeOnce() }
          }
        },
      )
    } catch (t: Throwable) {
      Log.w(tag, "Interstitial show exception", t)
      completeOnce()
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
    if (!isNetworkAvailable(appContext)) {
      onNotGranted("No internet connection. Rewarded video unavailable offline.")
      return
    }
    val ad = loadedRewardedAd
    if (!state.isInitialized || !state.isRewardedLoaded || ad == null) {
      preloadRewarded()
      onNotGranted("Rewarded video is still loading. Try again in a moment.")
      return
    }
    if (activity.isFinishing || activity.isDestroyed) {
      onNotGranted("Ad playback unavailable.")
      return
    }

    loadedRewardedAd = null
    _uiState.value = state.copy(isRewardedLoaded = false, isShowingAd = true)

    var rewardVerified = false
    var finished = false

    fun notifyOutcomeOnce(outcome: RewardOutcome, failureMsg: String) {
      if (finished) return
      finished = true
      _uiState.value = _uiState.value.copy(isShowingAd = false)
      preloadRewarded()
      when (outcome) {
        RewardOutcome.GRANTED -> onRewardGranted()
        RewardOutcome.SKIPPED_OR_INCOMPLETE ->
          onNotGranted("Watch the full video to claim your reward.")
        RewardOutcome.FAILED_TO_SHOW -> onNotGranted(failureMsg)
      }
    }

    try {
      ad.show(
        activity,
        ShowConfiguration.Builder().build(),
        object : RewardedShowListener {
          override fun onStarted(ad: RewardedAd) = Unit

          override fun onClicked(ad: RewardedAd) = Unit

          override fun onRewarded(ad: RewardedAd) {
            rewardVerified = true
          }

          override fun onCompleted(ad: RewardedAd, state: ShowFinishState) {
            val outcome =
              if (rewardVerified) {
                RewardOutcome.GRANTED
              } else {
                AdSessionTracker.evaluateShowFinishState(state)
              }
            mainHandler.post {
              notifyOutcomeOnce(outcome, "Ad could not be displayed.")
            }
          }

          override fun onFailed(ad: RewardedAd, error: UnityAdsError) {
            Log.w(tag, "Rewarded show failed (${error.code}): ${error.message}")
            mainHandler.post {
              notifyOutcomeOnce(RewardOutcome.FAILED_TO_SHOW, "Ad could not be displayed.")
            }
          }
        },
      )
    } catch (t: Throwable) {
      Log.w(tag, "Rewarded show exception", t)
      notifyOutcomeOnce(RewardOutcome.FAILED_TO_SHOW, "Ad playback unavailable.")
    }
  }

  override fun release() {
    if (networkCallbackRegistered) {
      try {
        val cm = appContext.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
        cm?.unregisterNetworkCallback(networkCallback)
      } catch (_: Throwable) {
      }
      networkCallbackRegistered = false
    }
    loadedBannerAd = null
    loadedInterstitialAd = null
    loadedRewardedAd = null
    _bannerView.value = null
  }

  companion object {
    fun isNetworkAvailable(context: Context): Boolean {
      return try {
        val cm =
          context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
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
