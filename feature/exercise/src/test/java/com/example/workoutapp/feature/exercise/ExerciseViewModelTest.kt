package com.example.workoutapp.feature.exercise

import androidx.lifecycle.SavedStateHandle
import com.example.workoutapp.core.model.AppRoute
import com.example.workoutapp.core.model.EquipmentType
import com.example.workoutapp.core.model.Exercise
import com.example.workoutapp.core.model.ExerciseAlternative
import com.example.workoutapp.core.model.ExerciseDefaultRecommendation
import com.example.workoutapp.core.model.ExerciseDifficulty
import com.example.workoutapp.core.model.ExerciseFilter
import com.example.workoutapp.core.model.ExerciseId
import com.example.workoutapp.core.model.ExerciseLibraryRepository
import com.example.workoutapp.core.model.ExerciseMedia
import com.example.workoutapp.core.model.ExercisePattern
import com.example.workoutapp.core.model.ExerciseQuery
import com.example.workoutapp.core.model.ExerciseTag
import com.example.workoutapp.core.model.MuscleGroup
import com.example.workoutapp.core.model.TrainingSceneTag
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.dropWhile
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import java.io.File
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class ExerciseViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @Before
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun `library view model updates list when keyword changes`() =
        runTest(dispatcher) {
            val repository = FakeExerciseLibraryRepository()
            val viewModel = ExerciseLibraryViewModel(repository)

            dispatcher.scheduler.runCurrent()
            viewModel.onSearchChanged("squat")
            dispatcher.scheduler.runCurrent()

            val uiState =
                viewModel.uiState
                    .dropWhile { it is ExerciseLibraryUiState.Loading }
                    .first() as ExerciseLibraryUiState.Content
            assertEquals(listOf("goblet_squat"), uiState.exercises.map { it.id.value })
        }

    @Test
    fun `detail view model marks recent usage`() =
        runTest(dispatcher) {
            val repository = FakeExerciseLibraryRepository()
            val viewModel =
                ExerciseDetailViewModel(
                    repository = repository,
                    savedStateHandle =
                        SavedStateHandle(
                            mapOf(AppRoute.ExerciseDetail.ARG_EXERCISE_ID to "push_up"),
                        ),
                )

            dispatcher.scheduler.runCurrent()
            viewModel.onMarkRecentlyUsed()
            dispatcher.scheduler.runCurrent()

            val uiState =
                viewModel.uiState
                    .dropWhile { it is ExerciseDetailUiState.Loading }
                    .first()

            assertEquals(listOf("push_up"), repository.markedRecentIds)
            assertTrue(uiState is ExerciseDetailUiState.Content)
        }

    @Test
    fun `library view model reports library empty when repository has no exercises`() =
        runTest(dispatcher) {
            val viewModel = ExerciseLibraryViewModel(FakeExerciseLibraryRepository(initialExercises = emptyList()))

            dispatcher.scheduler.runCurrent()

            val uiState =
                viewModel.uiState
                    .dropWhile { it is ExerciseLibraryUiState.Loading }
                    .first() as ExerciseLibraryUiState.Empty

            assertEquals(ExerciseLibraryEmptyReason.LIBRARY_EMPTY, uiState.reason)
        }

    @Test
    fun `library view model reports search no results when keyword misses`() =
        runTest(dispatcher) {
            val viewModel = ExerciseLibraryViewModel(FakeExerciseLibraryRepository())

            dispatcher.scheduler.runCurrent()
            viewModel.onSearchChanged("missing")
            dispatcher.scheduler.runCurrent()

            val uiState =
                viewModel.uiState
                    .dropWhile { it is ExerciseLibraryUiState.Loading }
                    .first() as ExerciseLibraryUiState.Empty

            assertEquals(ExerciseLibraryEmptyReason.SEARCH_NO_RESULTS, uiState.reason)
        }

    @Test
    fun `library view model reports filter no results when filters exclude all exercises`() =
        runTest(dispatcher) {
            val viewModel = ExerciseLibraryViewModel(FakeExerciseLibraryRepository())

            dispatcher.scheduler.runCurrent()
            viewModel.onFavoriteFilterChanged(true)
            dispatcher.scheduler.runCurrent()

            val uiState =
                viewModel.uiState
                    .dropWhile { it is ExerciseLibraryUiState.Loading }
                    .first() as ExerciseLibraryUiState.Empty

            assertEquals(ExerciseLibraryEmptyReason.FILTER_NO_RESULTS, uiState.reason)
        }

    @Test
    fun `library view model reports combined no results when search and filters both apply`() =
        runTest(dispatcher) {
            val viewModel = ExerciseLibraryViewModel(FakeExerciseLibraryRepository())

            dispatcher.scheduler.runCurrent()
            viewModel.onSearchChanged("missing")
            viewModel.onFavoriteFilterChanged(true)
            dispatcher.scheduler.runCurrent()

            val uiState =
                viewModel.uiState
                    .dropWhile { it is ExerciseLibraryUiState.Loading }
                    .first() as ExerciseLibraryUiState.Empty

            assertEquals(ExerciseLibraryEmptyReason.SEARCH_AND_FILTER_NO_RESULTS, uiState.reason)
        }

    @Test
    fun `library view model reports error when repository observation fails`() =
        runTest(dispatcher) {
            val viewModel = ExerciseLibraryViewModel(FakeExerciseLibraryRepository(observeLibraryError = true))

            dispatcher.scheduler.runCurrent()

            val uiState =
                viewModel.uiState
                    .dropWhile { it is ExerciseLibraryUiState.Loading }
                    .first()

            assertTrue(uiState is ExerciseLibraryUiState.Error)
        }

    @Test
    fun `exercise seed muscle groups stay aligned with model enum`() {
        val seed = loadExerciseSeed()
        val validMuscles = enumValues<MuscleGroup>().map { it.name }.toSet()

        val invalidMuscles =
            Regex("\"secondaryMuscleGroups\"\\s*:\\s*\\[(.*?)]|\"primaryMuscleGroups\"\\s*:\\s*\\[(.*?)]", RegexOption.DOT_MATCHES_ALL)
                .findAll(seed)
                .flatMap { match ->
                    val body = match.groupValues.drop(1).firstOrNull { it.isNotBlank() }.orEmpty()
                    Regex("\"([A-Z_]+)\"").findAll(body).map { it.groupValues[1] }
                }
                .filterNot(validMuscles::contains)
                .toList()

        assertTrue("Unexpected muscle groups in exercise seed: $invalidMuscles", invalidMuscles.isEmpty())
    }

    private fun loadExerciseSeed(): String {
        val candidates =
            listOf(
                File("core/database/src/main/assets/exercise_seed.json"),
                File("../core/database/src/main/assets/exercise_seed.json"),
            )

        val existing =
            candidates.firstOrNull { candidate -> candidate.exists() }
                ?: error("Unable to locate exercise_seed.json from feature tests")
        return existing.readText()
    }
}

private class FakeExerciseLibraryRepository : ExerciseLibraryRepository {
    constructor(
        initialExercises: List<Exercise> = defaultExercises(),
        observeLibraryError: Boolean = false,
    ) {
        this.observeLibraryError = observeLibraryError
        exercises.value = initialExercises
    }

    private val exercises =
        MutableStateFlow(defaultExercises())
    private var observeLibraryError: Boolean = false

    val markedRecentIds = mutableListOf<String>()

    override fun observeLibrary(query: ExerciseQuery): Flow<List<Exercise>> =
        if (observeLibraryError) {
            flow { throw IllegalStateException("boom") }
        } else {
            exercises.map { list ->
                val keyword = query.keyword.lowercase()
                list.filter { exercise ->
                    val keywordMatches =
                        keyword.isBlank() ||
                            exercise.name.lowercase().contains(keyword) ||
                            exercise.aliases.any { it.lowercase().contains(keyword) }
                    val favoritesMatch = !query.filter.favoritesOnly || exercise.isFavorite
                    keywordMatches && favoritesMatch
                }
            }
        }

    override fun observeExerciseDetail(exerciseId: ExerciseId): Flow<Exercise?> =
        exercises.map { list -> list.firstOrNull { it.id == exerciseId } }

    override suspend fun toggleFavorite(exerciseId: ExerciseId) = Unit

    override suspend fun markRecentlyUsed(exerciseId: ExerciseId) {
        markedRecentIds += exerciseId.value
    }

    override suspend fun seedIfNeeded() = Unit
}

private fun defaultExercises(): List<Exercise> =
    listOf(
        Exercise(
            id = ExerciseId("push_up"),
            name = "Push-Up",
            aliases = listOf("Press-up"),
            shortDescription = "Bodyweight chest press",
            primaryMuscleGroups = listOf(MuscleGroup.CHEST),
            secondaryMuscleGroups = listOf(MuscleGroup.TRICEPS, MuscleGroup.CORE),
            equipmentTypes = listOf(EquipmentType.BODYWEIGHT),
            difficulty = ExerciseDifficulty.BEGINNER,
            pattern = ExercisePattern.PUSH,
            trainingScenes = listOf(TrainingSceneTag.HOME),
            tags = listOf(ExerciseTag.COMPOUND),
            media = ExerciseMedia(placeholderLabel = "Placeholder"),
            steps = listOf("Step 1"),
            breathing = "Exhale up",
            commonMistakes = listOf("Hips sag"),
            defaultRecommendation = ExerciseDefaultRecommendation(3, "8-15", 60),
            alternatives =
                listOf(
                    ExerciseAlternative(
                        exerciseId = ExerciseId("incline_push_up"),
                        name = "Incline Push-Up",
                        reason = "Reduce the load.",
                    ),
                ),
        ),
        Exercise(
            id = ExerciseId("goblet_squat"),
            name = "Goblet Squat",
            shortDescription = "Front-loaded squat",
            primaryMuscleGroups = listOf(MuscleGroup.QUADS),
            equipmentTypes = listOf(EquipmentType.DUMBBELL),
            difficulty = ExerciseDifficulty.BEGINNER,
            pattern = ExercisePattern.SQUAT,
            trainingScenes = listOf(TrainingSceneTag.HOME),
            tags = listOf(ExerciseTag.COMPOUND),
            media = ExerciseMedia(placeholderLabel = "Placeholder"),
            steps = listOf("Step 1"),
            breathing = "Exhale up",
            commonMistakes = listOf("Knees collapse"),
            defaultRecommendation = ExerciseDefaultRecommendation(4, "6-12", 90),
        ),
    )
