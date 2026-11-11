package me.rutrackersearch.app.weblogin

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import flow.auth.api.WebLoginService

@Module
@InstallIn(SingletonComponent::class)
internal interface WebLoginModule {
    @Binds
    fun webLoginService(impl: WebLoginServiceImpl): WebLoginService
}
