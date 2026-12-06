package com.personal.peritafield

import android.app.Application
import androidx.hilt.work.HiltWorkerFactory
import androidx.work.Configuration
import coil.ImageLoader
import coil.ImageLoaderFactory
import com.personal.peritafield.features.notifications.data.service.NotificationHelper
import dagger.hilt.android.HiltAndroidApp
import javax.inject.Inject

@HiltAndroidApp
class PeritaFieldApp : Application(), Configuration.Provider, ImageLoaderFactory {

    // Permite que los Workers reciban dependencias de Hilt. Requiere quitar el inicializador
    // por defecto de WorkManager en el manifiesto (ya incluido).
    @Inject lateinit var workerFactory: HiltWorkerFactory
    @Inject lateinit var notifications: NotificationHelper
    // Lazy: el ImageLoader (con el interceptor del token) se crea al primer uso de Coil, no al arrancar.
    @Inject lateinit var imageLoader: dagger.Lazy<ImageLoader>

    override fun onCreate() {
        super.onCreate()
        notifications.ensureChannel()
    }

    /** Coil usa este cargador en todos los AsyncImage: las fotos del servidor llevan el token Bearer. */
    override fun newImageLoader(): ImageLoader = imageLoader.get()

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder().setWorkerFactory(workerFactory).build()
}
