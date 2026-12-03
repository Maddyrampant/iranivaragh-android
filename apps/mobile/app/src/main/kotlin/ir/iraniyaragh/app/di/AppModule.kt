package ir.iraniyaragh.app.di

import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import ir.iraniyaragh.app.BuildConfig
import ir.iraniyaragh.core.model.PaymentRedirectPolicy
import java.net.URI
import javax.inject.Named
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {
    @Provides
    @Singleton
    fun apiBaseUrl(): String = BuildConfig.API_BASE_URL

    @Provides
    @Singleton
    @Named("appOrigin")
    fun appOrigin(): String = URI(BuildConfig.API_BASE_URL).let { "${it.scheme}://${it.authority}" }

    @Provides
    @Singleton
    fun paymentRedirectPolicy(): PaymentRedirectPolicy = object : PaymentRedirectPolicy {
        override val allowedHosts: Set<String> = setOf(
            "zarinpal.com",
            "www.zarinpal.com",
            "sandbox.zarinpal.com",
            "www.sandbox.zarinpal.com",
        )
    }
}
