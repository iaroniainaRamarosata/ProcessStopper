package com.example.processstopper.model

import android.graphics.drawable.Drawable

data class AppProcessInfo(
    val appName: String,
    val packageName: String,
    val icon: Drawable,
    val lastTimeUsed: Long,
    val isRecentlyActive: Boolean
)
