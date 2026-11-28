package com.arrowkiller.ads

import android.annotation.SuppressLint
import android.app.Activity
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.util.Log
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.RequestConfiguration
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import java.lang.ref.WeakReference
import java.security.MessageDigest

object AdMobManager {
    private const val TAG = "AdMobManager"
    private const val MAX_RETRY_ATTEMPTS = 2
    private const val ON_DEMAND_TIMEOUT_MS = 8000L
    private const val NO_FILL_COOLDOWN_MS = 30_000L

    private var rewardedAd: RewardedAd? = null
    private var isInitializing = false
    private var isSdkInitialized = false
    private var isLoadingRewarded = false
    private var isAdShowing = false

    private var rewardedRetryAttempt = 0
    private var lastRewardedNoFillMs = 0L

    private val mainHandler = Handler(Looper.getMainLooper())
    private val bgScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private var pendingRewardedShow: PendingRewardedShow? = null

    private data class PendingRewardedShow(
        val activityRef: WeakReference<Activity>,
        val onLoadingChanged: (Boolean) -> Unit,
        val onReward: () -> Unit,
        val onFailed: (String) -> Unit,
        val timeoutRunnable: Runnable
    )

    @SuppressLint("HardwareIds")
    private fun computeTestDeviceHash(context: Context): String? {
        return try {
            val androidId = Settings.Secure.getString(
                context.contentResolver,
                Settings.Secure.ANDROID_ID
            )
            if (androidId.isNullOrBlank()) return null
            val digest = MessageDigest.getInstance("MD5").digest(androidId.toByteArray())
            digest.joinToString("") { "%02X".format(it) }
        } catch (e: Exception) {
            null
        }
    }

    fun initialize(context: Context) {
        if (isInitializing || isSdkInitialized) return
        isInitializing = true
        val appCtx = context.applicationContext

        try {
            val testIds = mutableListOf(AdRequest.DEVICE_ID_EMULATOR)
            computeTestDeviceHash(appCtx)?.let { hash ->
                testIds.add(hash)
                Log.d(TAG, "Registered test device hash: $hash")
            }
            val requestConfig = RequestConfiguration.Builder()
                .setTestDeviceIds(testIds)
                .build()
            MobileAds.setRequestConfiguration(requestConfig)
        } catch (e: Exception) {
            Log.w(TAG, "Error setting RequestConfiguration: ${e.message}")
        }

        bgScope.launch {
            try {
                MobileAds.initialize(appCtx) { initStatus ->
                    isInitializing = false
                    isSdkInitialized = true
                    Log.d(TAG, "AdMob SDK initialized: ${initStatus.adapterStatusMap}")
                    mainHandler.post {
                        loadRewarded(appCtx)
                    }
                }
            } catch (e: Exception) {
                isInitializing = false
                Log.w(TAG, "Error initializing AdMob: ${e.message}")
            }
        }
    }

    fun loadRewarded(context: Context, force: Boolean = false) {
        val appCtx = context.applicationContext
        if (!isSdkInitialized) {
            if (!isInitializing) initialize(appCtx)
            return
        }
        mainHandler.post {
            if (isLoadingRewarded || rewardedAd != null) return@post
            val now = System.currentTimeMillis()
            if (!force && (now - lastRewardedNoFillMs) < NO_FILL_COOLDOWN_MS) {
                return@post
            }
            isLoadingRewarded = true
            try {
                val adRequest = AdRequest.Builder().build()
                RewardedAd.load(
                    context,
                    AdConfig.ADMOB_REWARDED_ID,
                    adRequest,
                    object : RewardedAdLoadCallback() {
                        override fun onAdLoaded(ad: RewardedAd) {
                            isLoadingRewarded = false
                            rewardedRetryAttempt = 0
                            lastRewardedNoFillMs = 0L
                            rewardedAd = ad
                            Log.d(TAG, "Real AdMob Rewarded loaded (${AdConfig.ADMOB_REWARDED_ID})")

                            val pending = pendingRewardedShow
                            if (pending != null) {
                                pendingRewardedShow = null
                                mainHandler.removeCallbacks(pending.timeoutRunnable)
                                pending.onLoadingChanged(false)
                                val act = pending.activityRef.get()
                                if (act != null && !act.isFinishing && !act.isDestroyed) {
                                    presentRewarded(act, ad, pending.onReward, pending.onFailed)
                                } else {
                                    isAdShowing = false
                                    pending.onFailed("Activity unavailable")
                                }
                            }
                        }

                        override fun onAdFailedToLoad(error: LoadAdError) {
                            isLoadingRewarded = false
                            rewardedAd = null
                            Log.w(TAG, "AdMob Rewarded not filled (code=${error.code}): ${error.message}")

                            if (error.code == AdRequest.ERROR_CODE_NO_FILL) {
                                lastRewardedNoFillMs = System.currentTimeMillis()
                            }

                            val pending = pendingRewardedShow
                            if (pending != null) {
                                pendingRewardedShow = null
                                mainHandler.removeCallbacks(pending.timeoutRunnable)
                                pending.onLoadingChanged(false)
                                isAdShowing = false
                                val msg = if (error.code == AdRequest.ERROR_CODE_NO_FILL) {
                                    "AdMob No Fill (3) on cloud emulator. Install APK on a phone for real test ads."
                                } else {
                                    "Ad failed to load (${error.code}): ${error.message}"
                                }
                                pending.onFailed(msg)
                            } else if (error.code != AdRequest.ERROR_CODE_NO_FILL &&
                                rewardedRetryAttempt < MAX_RETRY_ATTEMPTS
                            ) {
                                val delayMs = 3000L shl rewardedRetryAttempt
                                rewardedRetryAttempt++
                                mainHandler.postDelayed({ loadRewarded(appCtx) }, delayMs)
                            }
                        }
                    }
                )
            } catch (e: Exception) {
                isLoadingRewarded = false
                Log.w(TAG, "Rewarded load exception: ${e.message}")
                val pending = pendingRewardedShow
                if (pending != null) {
                    pendingRewardedShow = null
                    mainHandler.removeCallbacks(pending.timeoutRunnable)
                    pending.onLoadingChanged(false)
                    isAdShowing = false
                    pending.onFailed("Ad load error: ${e.localizedMessage ?: "Unknown"}")
                }
            }
        }
    }

    fun showRewarded(
        activity: Activity,
        onLoadingChanged: (Boolean) -> Unit = {},
        onReward: () -> Unit,
        onFailed: (String) -> Unit
    ) {
        if (isAdShowing) return
        mainHandler.post {
            if (isAdShowing) return@post
            isAdShowing = true

            val readyAd = rewardedAd
            if (readyAd != null) {
                presentRewarded(activity, readyAd, onReward, onFailed)
                return@post
            }

            if (!isSdkInitialized && !isInitializing) {
                initialize(activity)
            }

            onLoadingChanged(true)
            val timeoutRunnable = Runnable {
                val pending = pendingRewardedShow ?: return@Runnable
                pendingRewardedShow = null
                pending.onLoadingChanged(false)
                isAdShowing = false
                pending.onFailed("Ad timed out. Check internet or Play Services and try again.")
            }
            pendingRewardedShow = PendingRewardedShow(
                activityRef = WeakReference(activity),
                onLoadingChanged = onLoadingChanged,
                onReward = onReward,
                onFailed = onFailed,
                timeoutRunnable = timeoutRunnable
            )
            mainHandler.postDelayed(timeoutRunnable, ON_DEMAND_TIMEOUT_MS)

            rewardedRetryAttempt = 0
            if (isSdkInitialized && !isLoadingRewarded) {
                loadRewarded(activity, force = true)
            }
        }
    }

    private fun presentRewarded(
        activity: Activity,
        ad: RewardedAd,
        onReward: () -> Unit,
        onFailed: (String) -> Unit
    ) {
        rewardedAd = null
        var earned = false
        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                isAdShowing = false
                loadRewarded(activity)
                if (earned) {
                    onReward()
                } else {
                    onFailed("Watch the full ad to earn the reward.")
                }
            }

            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                Log.w(TAG, "Rewarded failed to show: ${error.message}")
                isAdShowing = false
                loadRewarded(activity)
                onFailed("Unable to display ad: ${error.message}")
            }
        }
        try {
            ad.show(activity) { rewardItem ->
                Log.d(TAG, "User earned real AdMob reward: ${rewardItem.amount} ${rewardItem.type}")
                earned = true
            }
        } catch (e: Exception) {
            Log.w(TAG, "Rewarded show exception: ${e.message}")
            isAdShowing = false
            loadRewarded(activity)
            onFailed("Error displaying ad: ${e.localizedMessage ?: "Unknown"}")
        }
    }
}
