package com.rifad.velo

import android.app.Application
import com.rifad.velo.data.repository.RealVeloDownloadRepository

class VeloApplication : Application() {

    lateinit var repository: RealVeloDownloadRepository
        private set

    override fun onCreate() {
        super.onCreate()
        repository = RealVeloDownloadRepository(this)
    }
}
