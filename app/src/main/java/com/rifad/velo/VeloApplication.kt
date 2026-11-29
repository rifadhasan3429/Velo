package com.rifad.velo

import android.app.Application
import com.rifad.velo.data.engine.VeloEngineInitializer
import com.rifad.velo.data.repository.RealVeloDownloadRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class VeloApplication : Application() {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    lateinit var repository: RealVeloDownloadRepository
        private set

    override fun onCreate() {
        super.onCreate()
        repository = RealVeloDownloadRepository(this)
        // Pre-warm engine quietly in background so first fetch takes only 2-3s
        appScope.launch {
            VeloEngineInitializer.ensureInitialized(this@VeloApplication)
        }
    }
}
