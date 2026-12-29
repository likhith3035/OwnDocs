package com.likhith.auradocs

import android.app.Application
import com.likhith.auradocs.pipeline.PdfEngine

class AuraDocsApp : Application() {
    override fun onCreate() {
        super.onCreate()
        PdfEngine.init(this)
    }
}
