package com.example.workoutapp.core.database

import android.content.Context
import androidx.room.withTransaction
import com.example.workoutapp.core.model.EquipmentType
import com.example.workoutapp.core.model.Exercise
import com.example.workoutapp.core.model.ExerciseAlternative
import com.example.workoutapp.core.model.ExerciseDefaultRecommendation
import com.example.workoutapp.core.model.ExerciseDifficulty
import com.example.workoutapp.core.model.ExerciseId
import com.example.workoutapp.core.model.ExerciseLibraryRepository
import com.example.workoutapp.core.model.ExerciseMedia
import com.example.workoutapp.core.model.ExercisePattern
import com.example.workoutapp.core.model.ExerciseQuery
import com.example.workoutapp.core.model.ExerciseSortOrder
import com.example.workoutapp.core.model.ExerciseTag
import com.example.workoutapp.core.model.MuscleGroup
import com.example.workoutapp.core.model.TrainingSceneTag
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONArray
import org.json.JSONObject
import java.nio.charset.StandardCharsets

class ExerciseLibraryRoomRepository(
    private val context: Context,
    private val database: AppDatabase,
) : ExerciseLibraryRepository {
    private val seedMutex = Mutex()

    override fun observeLibrary(query: ExerciseQuery): Flow<List<Exercise>> =
        flow {
            seedIfNeeded()
            emitAll(
                combine(
                    database.exerciseDao().observeExercises(),
                    database.exerciseFavoriteDao().observeFavoriteIds(),
                    database.recentExerciseDao().observeRecentExercises(),
                ) { entities, favoriteIds, recentEntities ->
                    val favorites = favoriteIds.toSet()
                    val recentMap = recentEntities.associateBy({ it.exerciseId }, { it.lastUsedAtEpochMillis })
                    entities
                        .filter { entity -> entity.matchesQuery(query, favorites) }
                        .map { entity ->
                            entity.toDomain(
                                context = context,
                                favoriteIds = favorites,
                                recentMap = recentMap,
                                alternatives = emptyList(),
                            )
                        }
                        .filterWithQuery(query)
                        .sortWith(query.sortOrder)
                },
            )
        }

    override fun observeExerciseDetail(exerciseId: ExerciseId): Flow<Exercise?> =
        flow {
            seedIfNeeded()
            emitAll(
                combine(
                    database.exerciseDao().observeExercise(exerciseId.value),
                    database.exerciseDao().observeExercises(),
                    database.exerciseAlternativeDao().observeAlternativesFor(exerciseId.value),
                    database.exerciseFavoriteDao().observeFavoriteIds(),
                    database.recentExerciseDao().observeRecentExercises(),
                ) { entity, allEntities, alternativeEntities, favoriteIds, recentEntities ->
                    val exerciseEntity = entity ?: return@combine null
                    val favorites = favoriteIds.toSet()
                    val recentMap = recentEntities.associateBy({ it.exerciseId }, { it.lastUsedAtEpochMillis })
                    val allById = allEntities.associateBy { it.id }
                    val alternatives =
                        alternativeEntities
                            .filter { it.targetExerciseId != exerciseEntity.id }
                            .mapNotNull { alternative ->
                                allById[alternative.targetExerciseId]?.let {
                                    ExerciseAlternative(
                                        exerciseId = ExerciseId(it.id),
                                        name = CatalogLocalizedTextCodec.resolve(context, it.name, ExerciseTextLocalizer::nameText),
                                        reason =
                                            CatalogLocalizedTextCodec.resolve(
                                                context,
                                                alternative.reason,
                                                ExerciseTextLocalizer::reasonText,
                                            ),
                                    )
                                }
                            }
                    exerciseEntity.toDomain(
                        context = context,
                        favoriteIds = favorites,
                        recentMap = recentMap,
                        alternatives = alternatives,
                    )
                },
            )
        }

    override suspend fun toggleFavorite(exerciseId: ExerciseId) {
        val favoriteDao = database.exerciseFavoriteDao()
        if (favoriteDao.isFavorite(exerciseId.value)) {
            favoriteDao.deleteByExerciseId(exerciseId.value)
        } else {
            favoriteDao.upsert(
                ExerciseFavoriteEntity(
                    exerciseId = exerciseId.value,
                    createdAtEpochMillis = System.currentTimeMillis(),
                ),
            )
        }
    }

    override suspend fun markRecentlyUsed(exerciseId: ExerciseId) {
        database.recentExerciseDao().upsert(
            RecentExerciseEntity(
                exerciseId = exerciseId.value,
                lastUsedAtEpochMillis = System.currentTimeMillis(),
            ),
        )
    }

    override suspend fun seedIfNeeded() {
        seedMutex.withLock {
            val seedDao = database.seedMetadataDao()
            val seedBundle = parseSeedBundle(readSeedAsset())
            val currentMetadata = seedDao.getByKey(SEED_KEY)
            val currentCount = database.exerciseDao().count()
            if (currentMetadata?.version == seedBundle.version && currentCount == seedBundle.exerciseEntities.size) {
                return
            }
            database.withTransaction {
                database.exerciseDao().clearAll()
                database.exerciseAlternativeDao().clearAll()
                database.exerciseDao().insertAll(seedBundle.exerciseEntities)
                database.exerciseAlternativeDao().insertAll(seedBundle.alternativeEntities)
                seedDao.upsert(
                    SeedMetadataEntity(
                        key = SEED_KEY,
                        version = seedBundle.version,
                        importedAtEpochMillis = System.currentTimeMillis(),
                    ),
                )
            }
        }
    }

    private fun readSeedAsset(): String =
        context.assets.open(EXERCISE_SEED_ASSET).use { input ->
            input.readBytes().toString(StandardCharsets.UTF_8)
        }
}

internal fun List<Exercise>.filterWithQuery(query: ExerciseQuery): List<Exercise> {
    val keyword = query.keyword.trim().lowercase()
    val filter = query.filter
    return filter { exercise ->
        val keywordMatches = keyword.isBlank() || exercise.matchesKeyword(keyword)
        val muscleMatches =
            filter.muscleGroups.isEmpty() || exercise.primaryMuscleGroups.any(filter.muscleGroups::contains) ||
                exercise.secondaryMuscleGroups.any(filter.muscleGroups::contains)
        val equipmentMatches = filter.equipmentTypes.isEmpty() || exercise.equipmentTypes.any(filter.equipmentTypes::contains)
        val difficultyMatches = filter.difficulties.isEmpty() || filter.difficulties.contains(exercise.difficulty)
        val patternMatches = filter.patterns.isEmpty() || filter.patterns.contains(exercise.pattern)
        val sceneMatches = filter.trainingScenes.isEmpty() || exercise.trainingScenes.any(filter.trainingScenes::contains)
        val favoriteMatches = !filter.favoritesOnly || exercise.isFavorite
        keywordMatches && muscleMatches && equipmentMatches && difficultyMatches && patternMatches && sceneMatches && favoriteMatches
    }
}

internal fun List<Exercise>.sortWith(sortOrder: ExerciseSortOrder): List<Exercise> =
    when (sortOrder) {
        ExerciseSortOrder.NAME -> sortedBy { it.name }
        ExerciseSortOrder.FAVORITES_FIRST -> sortedWith(compareByDescending<Exercise> { it.isFavorite }.thenBy { it.name })
        ExerciseSortOrder.RECENTLY_USED ->
            sortedWith(
                compareByDescending<Exercise> { it.lastUsedAtEpochMillis ?: Long.MIN_VALUE }.thenBy { it.name },
            )
    }

private fun ExerciseEntity.matchesQuery(
    query: ExerciseQuery,
    favoriteIds: Set<String>,
): Boolean {
    val keyword = query.keyword.trim().lowercase()
    val filter = query.filter
    val keywordMatches = keyword.isBlank() || matchesKeyword(keyword)
    val primary = primaryMuscleGroups.decodeEnumList(MuscleGroup::valueOf)
    val secondary = secondaryMuscleGroups.decodeEnumList(MuscleGroup::valueOf)
    val equipment = equipmentTypes.decodeEnumList(EquipmentType::valueOf)
    val scenes = trainingScenes.decodeEnumList(TrainingSceneTag::valueOf)
    val muscleMatches =
        filter.muscleGroups.isEmpty() || primary.any(filter.muscleGroups::contains) || secondary.any(filter.muscleGroups::contains)
    val equipmentMatches = filter.equipmentTypes.isEmpty() || equipment.any(filter.equipmentTypes::contains)
    val difficultyMatches = filter.difficulties.isEmpty() || filter.difficulties.contains(ExerciseDifficulty.valueOf(difficulty))
    val patternMatches = filter.patterns.isEmpty() || filter.patterns.contains(ExercisePattern.valueOf(pattern))
    val sceneMatches = filter.trainingScenes.isEmpty() || scenes.any(filter.trainingScenes::contains)
    val favoriteMatches = !filter.favoritesOnly || favoriteIds.contains(id)
    return keywordMatches && muscleMatches && equipmentMatches && difficultyMatches && patternMatches && sceneMatches && favoriteMatches
}

private fun ExerciseEntity.matchesKeyword(keyword: String): Boolean {
    val searchableValues =
        buildList {
            addAll(CatalogLocalizedTextCodec.searchTerms(name, ExerciseTextLocalizer::nameText))
            addAll(CatalogLocalizedTextCodec.searchTerms(shortDescription, ExerciseTextLocalizer::descriptionText))
            aliases.decodeTextList().forEach { alias ->
                addAll(CatalogLocalizedTextCodec.searchTerms(alias))
            }
            addAll(tags.decodeTextList().map { it.replace('_', ' ') })
        }
    return searchableValues.any { it.lowercase().contains(keyword) }
}

private fun Exercise.matchesKeyword(keyword: String): Boolean {
    val searchableValues =
        buildList {
            add(name)
            add(shortDescription)
            addAll(aliases)
            addAll(tags.map { it.name.replace('_', ' ') })
        }
    return searchableValues.any { it.lowercase().contains(keyword) }
}

private fun ExerciseEntity.toDomain(
    context: Context,
    favoriteIds: Set<String>,
    recentMap: Map<String, Long>,
    alternatives: List<ExerciseAlternative>,
): Exercise =
    Exercise(
        id = ExerciseId(id),
        name = CatalogLocalizedTextCodec.resolve(context, name, ExerciseTextLocalizer::nameText),
        aliases = aliases.decodeTextList().map { CatalogLocalizedTextCodec.resolve(context, it) },
        shortDescription = CatalogLocalizedTextCodec.resolve(context, shortDescription, ExerciseTextLocalizer::descriptionText),
        primaryMuscleGroups = primaryMuscleGroups.decodeEnumList(MuscleGroup::valueOf),
        secondaryMuscleGroups = secondaryMuscleGroups.decodeEnumList(MuscleGroup::valueOf),
        equipmentTypes = equipmentTypes.decodeEnumList(EquipmentType::valueOf),
        difficulty = ExerciseDifficulty.valueOf(difficulty),
        pattern = ExercisePattern.valueOf(pattern),
        trainingScenes = trainingScenes.decodeEnumList(TrainingSceneTag::valueOf),
        tags = tags.decodeEnumList(ExerciseTag::valueOf),
        media =
            ExerciseMedia(
                imageAssetName = imageAssetName,
                animationAssetName = animationAssetName,
                videoUrl = videoUrl,
                placeholderLabel =
                    CatalogLocalizedTextCodec.resolve(
                        context,
                        mediaPlaceholderLabel,
                        ExerciseTextLocalizer::mediaPlaceholderText,
                    ),
            ),
        steps = steps.decodeTextList().map { CatalogLocalizedTextCodec.resolve(context, it, ExerciseTextLocalizer::stepText) },
        breathing = CatalogLocalizedTextCodec.resolve(context, breathing, ExerciseTextLocalizer::reasonText),
        commonMistakes =
            commonMistakes.decodeTextList().map {
                CatalogLocalizedTextCodec.resolve(
                    context,
                    it,
                    ExerciseTextLocalizer::reasonText,
                )
            },
        defaultRecommendation =
            ExerciseDefaultRecommendation(
                sets = defaultSets,
                reps = defaultReps,
                restSeconds = defaultRestSeconds,
            ),
        alternatives = alternatives,
        isFavorite = favoriteIds.contains(id),
        lastUsedAtEpochMillis = recentMap[id],
    )

private data class SeedBundle(
    val version: Int,
    val exerciseEntities: List<ExerciseEntity>,
    val alternativeEntities: List<ExerciseAlternativeEntity>,
)

private data class ExerciseTemplateRecord(
    val id: String,
    val imageAssetName: String?,
    val animationAssetName: String?,
    val videoUrl: String?,
    val placeholderLabel: String,
    val steps: List<String>,
    val breathing: String,
    val commonMistakes: List<String>,
    val defaultSets: Int,
    val defaultReps: String,
    val defaultRestSeconds: Int,
)

private fun parseSeedBundle(source: String): SeedBundle {
    val root = JSONObject(source)
    val templateMap =
        root.getJSONArray("templates")
            .toStringObjects()
            .associateBy(
                keySelector = { it.getString("id") },
                valueTransform = { template ->
                    ExerciseTemplateRecord(
                        id = template.getString("id"),
                        imageAssetName = template.optString("imageAssetName").ifBlank { null },
                        animationAssetName = template.optString("animationAssetName").ifBlank { null },
                        videoUrl = template.optString("videoUrl").ifBlank { null },
                        placeholderLabel =
                            CatalogLocalizedTextCodec.encodeFromJsonValue(
                                value = template.get("placeholderLabel"),
                                fallback = ExerciseTextLocalizer::mediaPlaceholderText,
                            ),
                        steps =
                            CatalogLocalizedTextCodec.encodeListFromJsonArray(
                                array = template.getJSONArray("steps"),
                                fallback = ExerciseTextLocalizer::stepText,
                            ),
                        breathing =
                            CatalogLocalizedTextCodec.encodeFromJsonValue(
                                value = template.get("breathing"),
                                fallback = ExerciseTextLocalizer::reasonText,
                            ),
                        commonMistakes =
                            CatalogLocalizedTextCodec.encodeListFromJsonArray(
                                array = template.getJSONArray("commonMistakes"),
                                fallback = ExerciseTextLocalizer::reasonText,
                            ),
                        defaultSets = template.getInt("defaultSets"),
                        defaultReps = template.getString("defaultReps"),
                        defaultRestSeconds = template.getInt("defaultRestSeconds"),
                    )
                },
            )

    val exercises = mutableListOf<ExerciseEntity>()
    val alternatives = mutableListOf<ExerciseAlternativeEntity>()
    root.getJSONArray("exercises").toStringObjects().forEach { exercise ->
        val template = templateMap.getValue(exercise.getString("templateId"))
        val id = exercise.getString("id")
        exercises +=
            ExerciseEntity(
                id = id,
                name =
                    CatalogLocalizedTextCodec.encodeFromJsonValue(
                        value = exercise.get("name"),
                        fallback = ExerciseTextLocalizer::nameText,
                    ),
                aliases = CatalogLocalizedTextCodec.encodeListFromJsonArray(exercise.optJSONArray("aliases")).encodeList(),
                shortDescription =
                    CatalogLocalizedTextCodec.encodeFromJsonValue(
                        value = exercise.get("shortDescription"),
                        fallback = ExerciseTextLocalizer::descriptionText,
                    ),
                primaryMuscleGroups = exercise.getJSONArray("primaryMuscleGroups").toStringList().encodeList(),
                secondaryMuscleGroups = exercise.optJSONArray("secondaryMuscleGroups").toStringList().encodeList(),
                equipmentTypes = exercise.getJSONArray("equipmentTypes").toStringList().encodeList(),
                difficulty = exercise.getString("difficulty"),
                pattern = exercise.getString("pattern"),
                trainingScenes = exercise.getJSONArray("trainingScenes").toStringList().encodeList(),
                tags = exercise.optJSONArray("tags").toStringList().encodeList(),
                imageAssetName = template.imageAssetName,
                animationAssetName = template.animationAssetName,
                videoUrl = template.videoUrl,
                mediaPlaceholderLabel = template.placeholderLabel,
                steps = template.steps.encodeList(),
                breathing = template.breathing,
                commonMistakes = template.commonMistakes.encodeList(),
                defaultSets = template.defaultSets,
                defaultReps = template.defaultReps,
                defaultRestSeconds = template.defaultRestSeconds,
            )

        exercise.optJSONArray("alternatives")
            ?.toStringObjects()
            .orEmpty()
            .forEach { alternative ->
                alternatives +=
                    ExerciseAlternativeEntity(
                        sourceExerciseId = id,
                        targetExerciseId = alternative.getString("id"),
                        reason =
                            CatalogLocalizedTextCodec.encodeFromJsonValue(
                                value = alternative.get("reason"),
                                fallback = ExerciseTextLocalizer::reasonText,
                            ),
                    )
            }
    }

    return SeedBundle(
        version = root.getInt("version"),
        exerciseEntities = exercises,
        alternativeEntities = alternatives,
    )
}

private fun JSONArray.toStringObjects(): List<JSONObject> =
    buildList(length()) {
        for (index in 0 until length()) {
            add(getJSONObject(index))
        }
    }

private fun JSONArray?.toStringList(): List<String> {
    if (this == null) return emptyList()
    return buildList(length()) {
        for (index in 0 until length()) {
            add(getString(index))
        }
    }
}

private fun List<String>.encodeList(): String = joinToString(LIST_SEPARATOR)

private fun String.decodeTextList(): List<String> = if (isBlank()) emptyList() else split(LIST_SEPARATOR).filter { it.isNotBlank() }

private fun <T> String.decodeEnumList(constructor: (String) -> T): List<T> = decodeTextList().map(constructor)

private const val LIST_SEPARATOR: String = "\u001F"
private const val EXERCISE_SEED_ASSET: String = "exercise_seed.json"
private const val SEED_KEY: String = "exercise_seed"
