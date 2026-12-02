package com.example.game

/**
 * Single integration point for rewarded video ads.
 * Replace the body of [showRewardedAd] with your real AdMob RewardedAd SDK call later.
 */
object AdManager {
    fun showRewardedAd(onRewardEarned: () -> Unit) {
        onRewardEarned()
    }
}
