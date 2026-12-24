package com.maximasoft.ecosystemsudoku

import android.app.Application
import com.maximasoft.ecosystemsudoku.ads.AdsManager
import com.maximasoft.ecosystemsudoku.audio.Music
import com.maximasoft.ecosystemsudoku.audio.SoundFx
import com.maximasoft.ecosystemsudoku.data.EcoDatabase
import com.maximasoft.ecosystemsudoku.data.SettingsStore
import com.maximasoft.ecosystemsudoku.kit.RemoveAds
import com.maximasoft.ecosystemsudoku.ui.art.Pics
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/** Application-wide singletons (a tiny manual DI container). */
class EcoApp : Application() {
    val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
    val db by lazy { EcoDatabase.create(this) }
    val settings by lazy { SettingsStore(this) }
    val sound by lazy { SoundFx(this, appScope) }
    val music by lazy { Music(this) }
    val ads by lazy { AdsManager(this, appScope) }

    override fun onCreate() {
        super.onCreate()
        Pics.init(this)
        RemoveAds.init(this)
        sound.warmUp()
    }
}
