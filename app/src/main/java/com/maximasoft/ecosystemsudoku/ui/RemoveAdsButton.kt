package com.maximasoft.ecosystemsudoku.ui

import androidx.activity.compose.LocalActivity
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.maximasoft.ecosystemsudoku.kit.RemoveAds

/** True once the one-time purchase is owned; recomposes when that changes. */
@Composable
fun adsRemoved(): Boolean {
    var owned by remember { mutableStateOf(RemoveAds.owned()) }
    DisposableEffect(Unit) {
        val l = RemoveAds.Changed { owned = it }
        owned = RemoveAds.owned()
        RemoveAds.addListener(l)
        onDispose { RemoveAds.removeListener(l) }
    }
    return owned
}

/** "Buy once, turn off all ads" */
@Composable
fun RemoveAdsButton(modifier: Modifier = Modifier, hideWhenOwned: Boolean = false) {
    val activity = LocalActivity.current
    val owned = adsRemoved()
    if (owned && hideWhenOwned) return
    EcoButton(RemoveAds.label(LocalContext.current), modifier, color = Color(0xFFB4552D), textColor = Color.White, icon = Icons.Rounded.Block) {
        activity?.let { RemoveAds.open(it) }
    }
}
