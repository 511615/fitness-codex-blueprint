package com.example.workoutapp

import android.content.Context
import androidx.room.Room
import androidx.work.WorkManager
import com.example.workoutapp.core.database.AppDatabase
import com.example.workoutapp.core.database.ExerciseLibraryRoomRepository
import com.example.workoutapp.core.database.FoodLibraryRoomRepository
import com.example.workoutapp.core.database.NutritionRoomRepository
import com.example.workoutapp.core.database.PlannerRoomRepository
import com.example.workoutapp.core.database.ReportRoomRepository
import com.example.workoutapp.core.database.UserProfileRoomRepository
import com.example.workoutapp.core.database.WorkoutSessionRoomRepository
import com.example.workoutapp.core.datastore.DefaultLanguagePreferencesRepository
import com.example.workoutapp.core.datastore.DefaultThemePreferencesRepository
import com.example.workoutapp.core.datastore.LanguagePreferencesRepository
import com.example.workoutapp.core.datastore.OnboardingDraftDataStoreRepository
import com.example.workoutapp.core.datastore.ThemePreferencesRepository
import com.example.workoutapp.core.model.DataAndDeviceRepository
import com.example.workoutapp.core.model.ExerciseLibraryRepository
import com.example.workoutapp.core.model.FoodLibraryRepository
import com.example.workoutapp.core.model.NutritionRepository
import com.example.workoutapp.core.model.OnboardingDraftRepository
import com.example.workoutapp.core.model.PlannerRepository
import com.example.workoutapp.core.model.ReportRepository
import com.example.workoutapp.core.model.UserProfileRepository
import com.example.workoutapp.core.model.WorkoutSessionRepository
import com.example.workoutapp.sync.DataAndDeviceRepositoryImpl
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import java.time.Clock
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {
    @Provides
    @Singleton
    fun provideClock(): Clock = Clock.systemDefaultZone()

    @Provides
    @Singleton
    fun provideAppDatabase(
        @ApplicationContext context: Context,
    ): AppDatabase =
        Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            "workout_app.db",
        ).addMigrations(
            AppDatabase.MIGRATION_8_9,
            AppDatabase.MIGRATION_9_10,
            AppDatabase.MIGRATION_10_11,
        ).build()

    @Provides
    @Singleton
    fun provideThemePreferencesRepository(
        @ApplicationContext context: Context,
    ): ThemePreferencesRepository = DefaultThemePreferencesRepository(context)

    @Provides
    @Singleton
    fun provideLanguagePreferencesRepository(
        @ApplicationContext context: Context,
    ): LanguagePreferencesRepository = DefaultLanguagePreferencesRepository(context)

    @Provides
    @Singleton
    fun provideWorkManager(
        @ApplicationContext context: Context,
    ): WorkManager = WorkManager.getInstance(context)

    @Provides
    @Singleton
    fun provideUserProfileRepository(appDatabase: AppDatabase): UserProfileRepository =
        UserProfileRoomRepository(
            userProfileDao = appDatabase.userProfileDao(),
            syncQueueDao = appDatabase.syncQueueDao(),
        )

    @Provides
    @Singleton
    fun provideOnboardingDraftRepository(
        @ApplicationContext context: Context,
    ): OnboardingDraftRepository = OnboardingDraftDataStoreRepository(context)

    @Provides
    @Singleton
    fun provideExerciseLibraryRepository(
        @ApplicationContext context: Context,
        appDatabase: AppDatabase,
    ): ExerciseLibraryRepository =
        ExerciseLibraryRoomRepository(
            context = context,
            database = appDatabase,
        )

    @Provides
    @Singleton
    fun providePlannerRepository(
        @ApplicationContext context: Context,
        appDatabase: AppDatabase,
    ): PlannerRepository =
        PlannerRoomRepository(
            context = context,
            database = appDatabase,
        )

    @Provides
    @Singleton
    fun provideFoodLibraryRepository(
        @ApplicationContext context: Context,
        appDatabase: AppDatabase,
    ): FoodLibraryRepository =
        FoodLibraryRoomRepository(
            context = context,
            database = appDatabase,
        )

    @Provides
    @Singleton
    fun provideWorkoutSessionRepository(appDatabase: AppDatabase): WorkoutSessionRepository =
        WorkoutSessionRoomRepository(
            database = appDatabase,
            syncQueueDao = appDatabase.syncQueueDao(),
        )

    @Provides
    @Singleton
    fun provideReportRepository(appDatabase: AppDatabase): ReportRepository =
        ReportRoomRepository(
            database = appDatabase,
            syncQueueDao = appDatabase.syncQueueDao(),
        )

    @Provides
    @Singleton
    fun provideNutritionRepository(appDatabase: AppDatabase): NutritionRepository =
        NutritionRoomRepository(
            database = appDatabase,
            syncQueueDao = appDatabase.syncQueueDao(),
        )

    @Provides
    @Singleton
    fun provideDataAndDeviceRepository(impl: DataAndDeviceRepositoryImpl): DataAndDeviceRepository = impl
}
