package com.example.workoutapp.core.database

import android.content.Context
import androidx.room.withTransaction
import com.example.workoutapp.core.model.FoodCategory
import com.example.workoutapp.core.model.FoodId
import com.example.workoutapp.core.model.FoodItem
import com.example.workoutapp.core.model.FoodLibraryRepository
import com.example.workoutapp.core.model.FoodQuery
import com.example.workoutapp.core.model.FoodSortOrder
import com.example.workoutapp.core.model.FoodTag
import com.example.workoutapp.core.model.MealNutritionSummary
import com.example.workoutapp.core.model.MealSlot
import com.example.workoutapp.core.model.SavedMeal
import com.example.workoutapp.core.model.SavedMealItem
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import org.json.JSONArray
import org.json.JSONObject
import java.nio.charset.StandardCharsets

class FoodLibraryRoomRepository(
    private val context: Context,
    private val database: AppDatabase,
) : FoodLibraryRepository {
    private val seedMutex = Mutex()

    override fun observeLibrary(query: FoodQuery): Flow<List<FoodItem>> =
        flow {
            seedIfNeeded()
            emitAll(
                combine(
                    database.foodDao().observeFoods(),
                    database.foodFavoriteDao().observeFavoriteIds(),
                ) { foods, favoriteIds ->
                    val favorites = favoriteIds.toSet()
                    foods
                        .filter { entity -> entity.matchesQuery(query, favorites) }
                        .map { entity -> entity.toDomain(context, favorites) }
                        .sortWith(query.sortOrder)
                },
            )
        }

    override fun observeFoodDetail(foodId: FoodId): Flow<FoodItem?> =
        flow {
            seedIfNeeded()
            emitAll(
                combine(
                    database.foodDao().observeFood(foodId.value),
                    database.foodFavoriteDao().observeFavoriteIds(),
                ) { entity, favoriteIds ->
                    entity?.toDomain(context, favoriteIds.toSet())
                },
            )
        }

    override fun observeSavedMeals(): Flow<List<SavedMeal>> =
        flow {
            seedIfNeeded()
            emitAll(
                combine(
                    database.savedMealDao().observeMeals(),
                    database.savedMealItemDao().observeItems(),
                ) { meals, items ->
                    meals.map { meal ->
                        meal.toDomain(items.filter { it.mealId == meal.id })
                    }
                },
            )
        }

    override fun observeSavedMeal(mealId: Long): Flow<SavedMeal?> =
        flow {
            seedIfNeeded()
            emitAll(
                combine(
                    database.savedMealDao().observeMeal(mealId),
                    database.savedMealItemDao().observeItemsForMeal(mealId),
                ) { meal, items ->
                    meal?.toDomain(items)
                },
            )
        }

    override suspend fun toggleFavorite(foodId: FoodId) {
        val favoriteDao = database.foodFavoriteDao()
        if (favoriteDao.isFavorite(foodId.value)) {
            favoriteDao.deleteByFoodId(foodId.value)
        } else {
            favoriteDao.insert(
                FoodFavoriteEntity(
                    foodId = foodId.value,
                    createdAtEpochMillis = System.currentTimeMillis(),
                ),
            )
        }
    }

    override suspend fun saveMeal(
        mealId: Long?,
        name: String,
        items: List<SavedMealItem>,
    ): Long =
        database.withTransaction {
            val mealName = name.trim().ifBlank { DEFAULT_MEAL_NAME }
            val now = System.currentTimeMillis()
            val resolvedMealId =
                if (mealId == null) {
                    database.savedMealDao().insert(
                        SavedMealEntity(
                            name = mealName,
                            updatedAtEpochMillis = now,
                        ),
                    )
                } else {
                    val existing = database.savedMealDao().getById(mealId)
                    if (existing == null) {
                        database.savedMealDao().insert(
                            SavedMealEntity(
                                name = mealName,
                                updatedAtEpochMillis = now,
                            ),
                        )
                    } else {
                        database.savedMealDao().update(
                            existing.copy(
                                name = mealName,
                                updatedAtEpochMillis = now,
                            ),
                        )
                        mealId
                    }
                }

            database.savedMealItemDao().deleteForMeal(resolvedMealId)
            if (items.isNotEmpty()) {
                database.savedMealItemDao().insertAll(
                    items.mapIndexed { index, item ->
                        item.toEntity(
                            mealId = resolvedMealId,
                            orderIndex = index,
                        )
                    },
                )
            }
            resolvedMealId
        }

    override suspend fun deleteMeal(mealId: Long) {
        database.withTransaction {
            database.savedMealItemDao().deleteForMeal(mealId)
            database.savedMealDao().deleteById(mealId)
        }
    }

    override suspend fun seedIfNeeded() {
        seedMutex.withLock {
            val seedDao = database.seedMetadataDao()
            val seedBundle = parseFoodSeedBundle(readSeedAsset())
            val currentMetadata = seedDao.getByKey(FOOD_SEED_KEY)
            val currentCount = database.foodDao().count()
            if (currentMetadata?.version == seedBundle.version && currentCount == seedBundle.foodEntities.size) {
                return
            }

            database.withTransaction {
                database.foodDao().clearAll()
                database.foodDao().insertAll(seedBundle.foodEntities)
                seedDao.upsert(
                    SeedMetadataEntity(
                        key = FOOD_SEED_KEY,
                        version = seedBundle.version,
                        importedAtEpochMillis = System.currentTimeMillis(),
                    ),
                )
            }
        }
    }

    private fun readSeedAsset(): String =
        context.assets.open(FOOD_SEED_ASSET).use { input ->
            input.readBytes().toString(StandardCharsets.UTF_8)
        }
}

internal fun List<FoodItem>.filterWithQuery(query: FoodQuery): List<FoodItem> {
    val keyword = query.keyword.trim().lowercase()
    val filter = query.filter
    return filter { food ->
        val keywordMatches =
            keyword.isBlank() ||
                food.name.lowercase().contains(keyword) ||
                food.aliases.any { alias -> alias.lowercase().contains(keyword) } ||
                food.servingLabel.lowercase().contains(keyword)
        val categoryMatches = filter.categories.isEmpty() || filter.categories.contains(food.category)
        val tagMatches = filter.tags.isEmpty() || food.tags.any(filter.tags::contains)
        val favoriteMatches = !filter.favoritesOnly || food.isFavorite
        keywordMatches && categoryMatches && tagMatches && favoriteMatches
    }
}

internal fun List<FoodItem>.sortWith(sortOrder: FoodSortOrder): List<FoodItem> =
    when (sortOrder) {
        FoodSortOrder.NAME -> sortedBy { it.name }
        FoodSortOrder.CALORIES_ASC -> sortedWith(compareBy<FoodItem> { it.caloriesPerServing }.thenBy { it.name })
        FoodSortOrder.PROTEIN_DESC -> sortedWith(compareByDescending<FoodItem> { it.proteinGrams }.thenBy { it.name })
        FoodSortOrder.FAVORITES_FIRST -> sortedWith(compareByDescending<FoodItem> { it.isFavorite }.thenBy { it.name })
    }

internal fun buildMealNutritionSummary(items: List<SavedMealItem>): MealNutritionSummary =
    MealNutritionSummary(
        totalWeightGrams = items.sumOf { it.servingSizeGrams * it.quantity },
        totalCalories = items.sumOf { it.caloriesPerServing * it.quantity },
        totalProteinGrams = items.sumOf { it.proteinGrams * it.quantity },
        totalCarbohydrateGrams = items.sumOf { it.carbohydrateGrams * it.quantity },
        totalFatGrams = items.sumOf { it.fatGrams * it.quantity },
        itemCount = items.size,
    )

private fun FoodEntity.matchesQuery(
    query: FoodQuery,
    favoriteIds: Set<String>,
): Boolean {
    val keyword = query.keyword.trim().lowercase()
    val filter = query.filter
    val keywordMatches = keyword.isBlank() || matchesKeyword(keyword)
    val categoryMatches = filter.categories.isEmpty() || filter.categories.contains(FoodCategory.valueOf(category))
    val tagValues = tags.decodeCatalogEnumSet(FoodTag::valueOf)
    val tagMatches = filter.tags.isEmpty() || tagValues.any(filter.tags::contains)
    val favoriteMatches = !filter.favoritesOnly || favoriteIds.contains(id)
    return keywordMatches && categoryMatches && tagMatches && favoriteMatches
}

private fun FoodEntity.matchesKeyword(keyword: String): Boolean {
    val searchTerms =
        buildList {
            addAll(CatalogLocalizedTextCodec.searchTerms(name, FoodTextLocalizer::nameText))
            aliases.decodeTextList().forEach { alias -> addAll(CatalogLocalizedTextCodec.searchTerms(alias)) }
            addAll(CatalogLocalizedTextCodec.searchTerms(servingLabel, FoodTextLocalizer::servingLabelText))
            addAll(CatalogLocalizedTextCodec.searchTerms(placeholderLabel, FoodTextLocalizer::placeholderLabelText))
            addAll(tags.decodeTextList().map { it.replace('_', ' ') })
        }
    return searchTerms.any { it.lowercase().contains(keyword) }
}

internal fun FoodEntity.toDomain(
    context: Context,
    favorites: Set<String>,
): FoodItem =
    FoodItem(
        id = FoodId(id),
        name = CatalogLocalizedTextCodec.resolve(context = context, raw = name, fallback = FoodTextLocalizer::nameText),
        aliases = aliases.decodeTextList().map { CatalogLocalizedTextCodec.resolve(context = context, raw = it) },
        category = FoodCategory.valueOf(category),
        tags = tags.decodeCatalogEnumSet(FoodTag::valueOf),
        recommendedMealSlots = recommendedMealSlots.decodeCatalogEnumList(MealSlot::valueOf),
        servingSizeGrams = servingSizeGrams,
        servingLabel =
            CatalogLocalizedTextCodec.resolve(
                context = context,
                raw = servingLabel,
                fallback = FoodTextLocalizer::servingLabelText,
            ),
        caloriesPerServing = caloriesPerServing,
        proteinGrams = proteinGrams,
        carbohydrateGrams = carbohydrateGrams,
        fatGrams = fatGrams,
        imageAssetName = imageAssetName,
        placeholderLabel =
            CatalogLocalizedTextCodec.resolve(
                context = context,
                raw = placeholderLabel,
                fallback = FoodTextLocalizer::placeholderLabelText,
            ),
        isFavorite = favorites.contains(id),
    )

internal fun SavedMealEntity.toDomain(items: List<SavedMealItemEntity>): SavedMeal {
    val domainItems = items.sortedBy { it.orderIndex }.map(SavedMealItemEntity::toDomain)
    return SavedMeal(
        id = id,
        name = name,
        items = domainItems,
        summary = buildMealNutritionSummary(domainItems),
        updatedAtEpochMillis = updatedAtEpochMillis,
    )
}

private fun SavedMealItem.toEntity(
    mealId: Long,
    orderIndex: Int,
): SavedMealItemEntity =
    SavedMealItemEntity(
        mealId = mealId,
        foodId = foodId.value,
        foodName = foodName,
        quantity = quantity,
        orderIndex = orderIndex,
        servingSizeGrams = servingSizeGrams,
        servingLabel = servingLabel,
        caloriesPerServing = caloriesPerServing,
        proteinGrams = proteinGrams,
        carbohydrateGrams = carbohydrateGrams,
        fatGrams = fatGrams,
        imageAssetName = imageAssetName,
        placeholderLabel = placeholderLabel,
    )

internal fun SavedMealItemEntity.toDomain(): SavedMealItem =
    SavedMealItem(
        id = id,
        foodId = FoodId(foodId),
        foodName = foodName,
        quantity = quantity,
        orderIndex = orderIndex,
        servingSizeGrams = servingSizeGrams,
        servingLabel = servingLabel,
        caloriesPerServing = caloriesPerServing,
        proteinGrams = proteinGrams,
        carbohydrateGrams = carbohydrateGrams,
        fatGrams = fatGrams,
        imageAssetName = imageAssetName,
        placeholderLabel = placeholderLabel,
    )

private data class FoodSeedBundle(
    val version: Int,
    val foodEntities: List<FoodEntity>,
)

private fun parseFoodSeedBundle(source: String): FoodSeedBundle {
    val root = JSONObject(source)
    val foods =
        root.getJSONArray("foods").toObjects().map { food ->
            FoodEntity(
                id = food.getString("id"),
                name =
                    CatalogLocalizedTextCodec.encodeFromJsonValue(
                        food.get("name"),
                        fallback = FoodTextLocalizer::nameText,
                    ),
                aliases = CatalogLocalizedTextCodec.encodeListFromJsonArray(food.optJSONArray("aliases")).encodeList(),
                category = food.getString("category"),
                tags = food.optJSONArray("tags").toStringList().encodeList(),
                recommendedMealSlots = food.optJSONArray("recommendedMealSlots").toStringList().encodeList(),
                servingSizeGrams = food.getDouble("servingSizeGrams"),
                servingLabel =
                    CatalogLocalizedTextCodec.encodeFromJsonValue(
                        food.get("servingLabel"),
                        fallback = FoodTextLocalizer::servingLabelText,
                    ),
                caloriesPerServing = food.getDouble("caloriesPerServing"),
                proteinGrams = food.getDouble("proteinGrams"),
                carbohydrateGrams = food.getDouble("carbohydrateGrams"),
                fatGrams = food.getDouble("fatGrams"),
                imageAssetName = food.optString("imageAssetName").ifBlank { null },
                placeholderLabel =
                    CatalogLocalizedTextCodec.encodeFromJsonValue(
                        food.get("placeholderLabel"),
                        fallback = FoodTextLocalizer::placeholderLabelText,
                    ),
            )
        }
    return FoodSeedBundle(
        version = root.getInt("version"),
        foodEntities = foods,
    )
}

private fun JSONArray.toObjects(): List<JSONObject> =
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

private fun List<String>.encodeList(): String = joinToString(FOOD_LIST_SEPARATOR)

private fun String.decodeTextList(): List<String> =
    if (isBlank()) {
        emptyList()
    } else {
        split(FOOD_LIST_SEPARATOR).filter { it.isNotBlank() }
    }

internal fun <T> String.decodeCatalogEnumList(constructor: (String) -> T): List<T> = decodeTextList().map(constructor)

internal fun <T> String.decodeCatalogEnumSet(constructor: (String) -> T): Set<T> = decodeCatalogEnumList(constructor).toSet()

private const val FOOD_LIST_SEPARATOR: String = "\u001F"
private const val FOOD_SEED_ASSET: String = "food_seed.json"
private const val FOOD_SEED_KEY: String = "food_seed"
private const val DEFAULT_MEAL_NAME: String = "My Meal"
