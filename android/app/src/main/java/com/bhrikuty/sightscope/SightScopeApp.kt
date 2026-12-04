package com.bhrikuty.sightscope

import android.app.Application
import com.bhrikuty.sightscope.data.SightScopeDatabase
import com.bhrikuty.sightscope.data.SightScopePrefs
import com.bhrikuty.sightscope.data.SightScopeRepository

class SightScopeApp : Application() {
    val database: SightScopeDatabase by lazy { SightScopeDatabase.getInstance(this) }
    val repository: SightScopeRepository by lazy { SightScopeRepository(database.testResultDao()) }
    val prefs: SightScopePrefs by lazy { SightScopePrefs(this) }
}
