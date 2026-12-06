package com.careerpathexplorer.di

import com.careerpathexplorer.data.repositories.AuthRepository
import com.careerpathexplorer.data.repositories.CareerRepository
import com.careerpathexplorer.data.repositories.FavouritesRepository
import com.careerpathexplorer.data.repositories.FirebaseAuthRepository
import com.careerpathexplorer.data.repositories.FirestoreFavouritesRepository
import com.careerpathexplorer.data.repositories.InMemoryResultsRepository
import com.careerpathexplorer.data.repositories.LocalCareerRepository
import com.careerpathexplorer.data.repositories.LocalQuizRepository
import com.careerpathexplorer.data.repositories.QuizRepository
import com.careerpathexplorer.data.repositories.ResultsRepository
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
    @Binds @Singleton abstract fun bindCareers(impl: LocalCareerRepository): CareerRepository
    @Binds @Singleton abstract fun bindQuiz(impl: LocalQuizRepository): QuizRepository
    @Binds @Singleton abstract fun bindResults(impl: InMemoryResultsRepository): ResultsRepository
    @Binds @Singleton abstract fun bindFavourites(impl: FirestoreFavouritesRepository): FavouritesRepository
}
