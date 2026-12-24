package com.maximasoft.ecosystemsudoku.ads

import android.app.Activity
import android.content.Context
import android.os.SystemClock
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.viewinterop.AndroidView
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.AdSize
import com.google.android.gms.ads.AdView
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import com.google.android.ump.ConsentInformation
import com.google.android.ump.ConsentRequestParameters
import com.google.android.ump.UserMessagingPlatform
import com.maximasoft.ecosystemsudoku.BuildConfig
import com.maximasoft.ecosystemsudoku.kit.RemoveAds
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.util.concurrent.atomic.AtomicBoolean

/**
 * AdMob, following Play's policies:
 * - consent first (UMP); no ad request before it allows them;
 * - an adaptive banner under the menu and under the board (never over the grid);
 * - interstitials only at a natural break (after a solved puzzle, when the player moves on),
 *   at most once every 3 minutes and never in the first 2 minutes of a session;
 * - rewarded ads are always the player's choice (extra Nature's Whisper hints);
 * - the one-time purchase switches every ad off and hands out the rewards directly.
 */
class AdsManager(private val context: Context, private val scope: CoroutineScope) {
    init {
        RemoveAds.addListener { owned ->
            if (owned) { interstitial = null; rewarded = null; _rewardedReady.value = false; _canRequest.value = false } else afterConsent()
        }
    }

    private val consent: ConsentInformation = UserMessagingPlatform.getConsentInformation(context)
    private val initialized = AtomicBoolean(false)
    private val _canRequest = MutableStateFlow(false)
    val canRequestAds: StateFlow<Boolean> = _canRequest.asStateFlow()

    private val _rewardedReady = MutableStateFlow(false)
    val rewardedReady: StateFlow<Boolean> = _rewardedReady.asStateFlow()

    private var interstitial: InterstitialAd? = null
    private var rewarded: RewardedAd? = null
    private var lastInterstitial = 0L
    private val sessionStart = SystemClock.elapsedRealtime()

    val privacyOptionsRequired: Boolean
        get() = consent.privacyOptionsRequirementStatus == ConsentInformation.PrivacyOptionsRequirementStatus.REQUIRED

    /** Call from the activity: shows the consent form if needed, then starts the SDK. */
    fun gatherConsent(activity: Activity) {
        val params = ConsentRequestParameters.Builder().build()
        consent.requestConsentInfoUpdate(activity, params, {
            UserMessagingPlatform.loadAndShowConsentFormIfRequired(activity) { _ -> afterConsent() }
        }, { _ -> afterConsent() })
        if (consent.canRequestAds()) afterConsent()
    }

    fun showPrivacyOptions(activity: Activity) {
        UserMessagingPlatform.showPrivacyOptionsForm(activity) { }
    }

    private fun afterConsent() {
        if (RemoveAds.owned() || !consent.canRequestAds()) return
        _canRequest.value = true
        if (!initialized.getAndSet(true)) {
            scope.launch(Dispatchers.IO) {
                MobileAds.initialize(context) {}
                launch(Dispatchers.Main) { loadRewarded(); loadInterstitial() }
            }
        }
    }

    private fun loadInterstitial() {
        if (RemoveAds.owned() || !_canRequest.value || interstitial != null) return
        InterstitialAd.load(context, BuildConfig.AD_INTERSTITIAL, AdRequest.Builder().build(), object : InterstitialAdLoadCallback() {
            override fun onAdLoaded(ad: InterstitialAd) { interstitial = ad }
            override fun onAdFailedToLoad(error: LoadAdError) { interstitial = null }
        })
    }

    private fun loadRewarded() {
        if (RemoveAds.owned() || !_canRequest.value || rewarded != null) return
        RewardedAd.load(context, BuildConfig.AD_REWARDED, AdRequest.Builder().build(), object : RewardedAdLoadCallback() {
            override fun onAdLoaded(ad: RewardedAd) { rewarded = ad; _rewardedReady.value = true }
            override fun onAdFailedToLoad(error: LoadAdError) { rewarded = null; _rewardedReady.value = false }
        })
    }

    /** Natural break (leaving a solved puzzle). Shows an interstitial only if every rule allows it. */
    fun onNaturalBreak(activity: Activity, then: () -> Unit) {
        val now = SystemClock.elapsedRealtime()
        val ad = interstitial
        val allowed = _canRequest.value && ad != null &&
            now - sessionStart > 120_000 && (lastInterstitial == 0L || now - lastInterstitial > 180_000)
        if (!allowed || ad == null) { then(); loadInterstitial(); return }
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() { interstitial = null; loadInterstitial(); then() }
            override fun onAdFailedToShowFullScreenContent(error: AdError) { interstitial = null; loadInterstitial(); then() }
        }
        lastInterstitial = now
        ad.show(activity)
    }

    /** Player-initiated rewarded ad. [onReward] runs only if the reward was earned. */
    fun showRewarded(activity: Activity, onReward: () -> Unit, onUnavailable: () -> Unit) {
        if (RemoveAds.owned()) { onReward(); return }
        val ad = rewarded
        if (ad == null) { onUnavailable(); loadRewarded(); return }
        var earned = false
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                rewarded = null; _rewardedReady.value = false; loadRewarded()
                if (earned) onReward()
            }
            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                rewarded = null; _rewardedReady.value = false; loadRewarded(); onUnavailable()
            }
        }
        ad.show(activity) { earned = true }
    }
}

/** Anchored adaptive banner; renders nothing until consent allows ad requests. */
@Composable
fun BannerAd(ads: AdsManager, modifier: Modifier = Modifier) {
    val can by ads.canRequestAds.collectAsState()
    if (!can) return
    val widthDp = LocalConfiguration.current.screenWidthDp
    AndroidView(
        modifier = modifier.fillMaxWidth().navigationBarsPadding(),
        factory = { ctx ->
            AdView(ctx).apply {
                setAdSize(AdSize.getCurrentOrientationAnchoredAdaptiveBannerAdSize(ctx, widthDp))
                adUnitId = BuildConfig.AD_BANNER
                loadAd(AdRequest.Builder().build())
            }
        },
        onRelease = { it.destroy() },
    )
}
