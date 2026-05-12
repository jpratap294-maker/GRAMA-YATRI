package com.gramayatri.di

import com.gramayatri.repository.AlertRepository
import com.gramayatri.repository.PingRepository
import com.gramayatri.repository.RouteRepository
import com.gramayatri.repository.UserRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.database.FirebaseDatabase
import com.google.firebase.firestore.FirebaseFirestore
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object RepositoryModule {

    @Provides
    @Singleton
    fun provideUserRepository(
        auth: FirebaseAuth, 
        firestore: FirebaseFirestore,
        preferenceRepository: com.gramayatri.repository.PreferenceRepository
    ): UserRepository = UserRepository(auth, firestore, preferenceRepository)

    @Provides
    @Singleton
    fun provideRouteRepository(firestore: FirebaseFirestore): RouteRepository =
        RouteRepository(firestore)

    @Provides
    @Singleton
    fun providePingRepository(database: FirebaseDatabase): PingRepository =
        PingRepository(database)

    @Provides
    @Singleton
    fun provideAlertRepository(firestore: FirebaseFirestore): AlertRepository =
        AlertRepository(firestore)
}
