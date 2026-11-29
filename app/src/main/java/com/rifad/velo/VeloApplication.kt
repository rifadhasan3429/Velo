package com.rifad.velo

import android.app.Application
import com.rifad.velo.data.repository.Phase1PreviewRepository

class VeloApplication : Application() {

    lateinit var repository: Phase1PreviewRepository
        private set

    override fun onCreate() {
        super.onCreate()
        repository = Phase1PreviewRepository()
    }
}
