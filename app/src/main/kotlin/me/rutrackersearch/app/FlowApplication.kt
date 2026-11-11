package me.rutrackersearch.app

import android.app.Application
import android.os.StrictMode
import dagger.hilt.android.HiltAndroidApp
import flow.network.api.ImageLoader
import flow.network.api.ProxyController
import me.rutrackersearch.app.webview.WebViewProxy
import javax.inject.Inject

@HiltAndroidApp
class FlowApplication : Application() {
    @Inject
    lateinit var imageLoader: ImageLoader

    @Inject
    lateinit var proxyController: ProxyController

    @Inject
    lateinit var webViewProxy: WebViewProxy

    override fun onCreate() {
        if (BuildConfig.DEBUG) {
            StrictMode.setThreadPolicy(
                StrictMode.ThreadPolicy.Builder()
                    .detectAll()
                    .penaltyLog()
                    .build(),
            )
            StrictMode.setVmPolicy(
                StrictMode.VmPolicy.Builder()
                    .detectAll()
                    .penaltyLog()
                    .build(),
            )
        }
        super.onCreate()
        imageLoader.setup()
        proxyController.setup()
        webViewProxy.setup()
    }
}
