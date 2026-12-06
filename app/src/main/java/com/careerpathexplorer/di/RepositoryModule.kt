package com.careerpathexplorer.di

import com.careerpathexplorer.data.local.AppPreferences
import com.careerpathexplorer.data.local.AssistantSettings
import com.careerpathexplorer.data.local.DataStoreQuizProgressStore
import com.careerpathexplorer.data.local.QuizProgressStore
import com.careerpathexplorer.data.remote.AndroidNetworkMonitor
import com.careerpathexplorer.data.remote.AssistantService
import com.careerpathexplorer.data.remote.FirebaseAssistantService
import com.careerpathexplorer.data.remote.NetworkMonitor
import com.careerpathexplorer.data.repositories.AuthRepository
import com.careerpathexplorer.data.repositories.CareerRepository
import com.careerpathexplorer.data.repositories.ChatRepository
import com.careerpathexplorer.data.repositories.FirestoreChatRepository
import com.careerpathexplorer.data.repositories.FavouritesRepository
import com.careerpathexplorer.data.repositories.FirebaseAuthRepository
import com.careerpathexplorer.data.repositories.FirestoreFavouritesRepository
import com.careerpathexplorer.data.repositories.FirestoreResultsRepository
import com.careerpathexplorer.data.repositories.QuizRepository
import com.careerpathexplorer.data.repositories.ResultsRepository
import com.careerpathexplorer.data.repositories.StoreCareerRepository
import com.careerpathexplorer.data.repositories.StoreQuizRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

/** Interfaces are bound here so tests and later phases can swap implementations. */
@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {
    @Binds @Singleton abstract fun bindAuth(impl: FirebaseAuthRepository): AuthRepository
    @Binds @Singleton abstract fun bindCareers(impl: StoreCareerRepository): CareerRepository
    @Binds @Singleton abstract fun bindQuiz(impl: StoreQuizRepository): QuizRepository
    @Binds @Singleton abstract fun bindResults(impl: FirestoreResultsRepository): ResultsRepository
    @Binds @Singleton abstract fun bindFavourites(impl: FirestoreFavouritesRepository): FavouritesRepository
    @Binds @Singleton abstract fun bindQuizProgress(impl: DataStoreQuizProgressStore): QuizProgressStore
    @Binds @Singleton abstract fun bindNetworkMonitor(impl: AndroidNetworkMonitor): NetworkMonitor
    @Binds @Singleton abstract fun bindAssistant(impl: FirebaseAssistantService): AssistantService
    @Binds @Singleton abstract fun bindChat(impl: FirestoreChatRepository): ChatRepository
    @Binds @Singleton abstract fun bindAssistantSettings(impl: AppPreferences): AssistantSettings
}
