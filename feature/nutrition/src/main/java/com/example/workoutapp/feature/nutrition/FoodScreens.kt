package com.example.workoutapp.feature.nutrition

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.workoutapp.core.common.text.UiText
import com.example.workoutapp.core.designsystem.component.AppContentState
import com.example.workoutapp.core.designsystem.component.AppEmptyState
import com.example.workoutapp.core.designsystem.component.AppErrorState
import com.example.workoutapp.core.designsystem.component.AppLoadingState
import com.example.workoutapp.core.designsystem.component.CatalogBrowsePositionBar
import com.example.workoutapp.core.designsystem.component.CatalogImage
import com.example.workoutapp.core.designsystem.component.calculateCatalogBrowsePosition
import com.example.workoutapp.core.designsystem.theme.WorkoutTheme
import com.example.workoutapp.core.designsystem.theme.WorkoutThemeHost
import com.example.workoutapp.core.model.FoodCategory
import com.example.workoutapp.core.model.FoodId
import com.example.workoutapp.core.model.FoodItem
import com.example.workoutapp.core.model.FoodQuery
import com.example.workoutapp.core.model.FoodSortOrder
import com.example.workoutapp.core.model.MealNutritionSummary
import com.example.workoutapp.core.model.SavedMeal
import com.example.workoutapp.core.model.SavedMealItem

@Composable
fun FoodLibraryRoute(
    viewModel: FoodLibraryViewModel,
    onBack: () -> Unit,
    onOpenFoodDetail: (FoodId) -> Unit,
    onOpenMealEditor: (Long?) -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    FoodLibraryScreen(
        uiState = uiState,
        onBack = onBack,
        onOpenFoodDetail = onOpenFoodDetail,
        onOpenMealEditor = onOpenMealEditor,
        onSearchChanged = viewModel::onSearchChanged,
        onToggleFavorite = viewModel::onToggleFavorite,
        onSortOrderChanged = viewModel::onSortOrderChanged,
        onFavoriteFilterChanged = viewModel::onFavoriteFilterChanged,
        onCategoryToggled = viewModel::onCategoryToggled,
        onResetFilters = viewModel::onResetFilters,
        onRetry = viewModel::retry,
        modifier = modifier,
    )
}

@Composable
fun FoodDetailRoute(
    viewModel: FoodDetailViewModel,
    onBack: () -> Unit,
    onAddToMeal: (FoodId) -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    FoodDetailScreen(
        uiState = uiState,
        onBack = onBack,
        onAddToMeal = onAddToMeal,
        onToggleFavorite = viewModel::onToggleFavorite,
        onRetry = viewModel::retry,
        modifier = modifier,
    )
}

@Composable
fun MealEditorRoute(
    viewModel: MealEditorViewModel,
    onBack: () -> Unit,
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) {
        viewModel.effects.collect {
            onFinished()
        }
    }
    MealEditorScreen(
        uiState = uiState,
        onBack = onBack,
        onMealNameChanged = viewModel::onMealNameChanged,
        onSearchChanged = viewModel::onSearchChanged,
        onAddFood = viewModel::onAddFood,
        onIncreaseQuantity = viewModel::onIncreaseQuantity,
        onDecreaseQuantity = viewModel::onDecreaseQuantity,
        onRemoveFood = viewModel::onRemoveFood,
        onSaveMeal = viewModel::onSaveMeal,
        onDeleteMeal = viewModel::onDeleteMeal,
        onRetry = viewModel::retry,
        modifier = modifier,
    )
}

@Composable
fun FoodLibraryScreen(
    uiState: FoodLibraryUiState,
    onBack: () -> Unit,
    onOpenFoodDetail: (FoodId) -> Unit,
    onOpenMealEditor: (Long?) -> Unit,
    onSearchChanged: (String) -> Unit,
    onToggleFavorite: (FoodId) -> Unit,
    onSortOrderChanged: (FoodSortOrder) -> Unit,
    onFavoriteFilterChanged: (Boolean) -> Unit,
    onCategoryToggled: (FoodCategory) -> Unit,
    onResetFilters: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when (uiState) {
        FoodLibraryUiState.Loading ->
            AppLoadingState(
                modifier = modifier,
                label = "正在加载饮食库…",
            )

        is FoodLibraryUiState.Error ->
            AppErrorState(
                error = uiState.error,
                modifier = modifier,
                onRetryClick = onRetry,
            )

        is FoodLibraryUiState.Empty ->
            FoodLibraryContent(
                query = uiState.query,
                foods = emptyList(),
                savedMeals = uiState.savedMeals,
                isEmpty = true,
                onBack = onBack,
                onOpenFoodDetail = onOpenFoodDetail,
                onOpenMealEditor = onOpenMealEditor,
                onSearchChanged = onSearchChanged,
                onToggleFavorite = onToggleFavorite,
                onSortOrderChanged = onSortOrderChanged,
                onFavoriteFilterChanged = onFavoriteFilterChanged,
                onCategoryToggled = onCategoryToggled,
                onResetFilters = onResetFilters,
                modifier = modifier,
            )

        is FoodLibraryUiState.Content ->
            FoodLibraryContent(
                query = uiState.query,
                foods = uiState.foods,
                savedMeals = uiState.savedMeals,
                isEmpty = false,
                onBack = onBack,
                onOpenFoodDetail = onOpenFoodDetail,
                onOpenMealEditor = onOpenMealEditor,
                onSearchChanged = onSearchChanged,
                onToggleFavorite = onToggleFavorite,
                onSortOrderChanged = onSortOrderChanged,
                onFavoriteFilterChanged = onFavoriteFilterChanged,
                onCategoryToggled = onCategoryToggled,
                onResetFilters = onResetFilters,
                modifier = modifier,
            )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FoodDetailScreen(
    uiState: FoodDetailUiState,
    onBack: () -> Unit,
    onAddToMeal: (FoodId) -> Unit,
    onToggleFavorite: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when (uiState) {
        FoodDetailUiState.Loading ->
            AppLoadingState(
                modifier = modifier,
                label = "正在加载食物详情…",
            )

        is FoodDetailUiState.Error ->
            AppErrorState(
                error = uiState.error,
                modifier = modifier,
                onRetryClick = onRetry,
            )

        is FoodDetailUiState.Content ->
            Scaffold(
                modifier = modifier,
                topBar = {
                    CenterAlignedTopAppBar(
                        title = { Text("食物详情") },
                        navigationIcon = {
                            IconButton(onClick = onBack) {
                                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = null)
                            }
                        },
                        actions = {
                            IconButton(onClick = onToggleFavorite) {
                                Icon(
                                    imageVector =
                                        if (uiState.food.isFavorite) {
                                            Icons.Outlined.Star
                                        } else {
                                            Icons.Outlined.StarBorder
                                        },
                                    contentDescription = null,
                                )
                            }
                        },
                    )
                },
            ) { innerPadding ->
                AppContentState(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                ) {
                    Column(
                        modifier =
                            Modifier
                                .fillMaxSize()
                                .widthIn(max = 840.dp)
                                .padding(WorkoutTheme.spacing.lg),
                        verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.md),
                    ) {
                        CatalogImage(
                            imageAssetName = uiState.food.imageAssetName,
                            placeholderLabel = uiState.food.placeholderLabel,
                            modifier = Modifier.fillMaxWidth(),
                            aspectRatio = 16f / 9f,
                            contentDescription = uiState.food.name,
                        )
                        Text(
                            text = uiState.food.name,
                            style = MaterialTheme.typography.headlineMedium,
                        )
                        Text(
                            text = uiState.food.category.label(),
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        MacroOverviewCard(
                            summary =
                                MealNutritionSummary(
                                    totalWeightGrams = uiState.food.servingSizeGrams,
                                    totalCalories = uiState.food.caloriesPerServing,
                                    totalProteinGrams = uiState.food.proteinGrams,
                                    totalCarbohydrateGrams = uiState.food.carbohydrateGrams,
                                    totalFatGrams = uiState.food.fatGrams,
                                    itemCount = 1,
                                ),
                            title = "每份营养",
                            subtitle = uiState.food.servingLabel,
                        )
                        InfoCard(
                            title = "份量信息",
                            body = "${uiState.food.servingLabel} · ${uiState.food.servingSizeGrams.prettyNumber()} g",
                        )
                        InfoCard(
                            title = "搭配建议",
                            body = "可以与蛋白类、主食类和蔬菜类食物快速组合，做成可直接保存的餐单。",
                        )
                        Button(
                            onClick = { onAddToMeal(uiState.food.id) },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("加入餐单")
                        }
                    }
                }
            }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MealEditorScreen(
    uiState: MealEditorUiState,
    onBack: () -> Unit,
    onMealNameChanged: (String) -> Unit,
    onSearchChanged: (String) -> Unit,
    onAddFood: (FoodItem) -> Unit,
    onIncreaseQuantity: (FoodId) -> Unit,
    onDecreaseQuantity: (FoodId) -> Unit,
    onRemoveFood: (FoodId) -> Unit,
    onSaveMeal: () -> Unit,
    onDeleteMeal: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when (uiState) {
        MealEditorUiState.Loading ->
            AppLoadingState(
                modifier = modifier,
                label = "正在准备餐单编辑器…",
            )

        is MealEditorUiState.Error ->
            AppErrorState(
                error = uiState.error,
                modifier = modifier,
                onRetryClick = onRetry,
            )

        is MealEditorUiState.Editing ->
            Scaffold(
                modifier = modifier,
                topBar = {
                    CenterAlignedTopAppBar(
                        title = { Text("编辑餐单") },
                        navigationIcon = {
                            IconButton(onClick = onBack) {
                                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = null)
                            }
                        },
                        actions = {
                            if (uiState.canDelete) {
                                IconButton(onClick = onDeleteMeal) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = null)
                                }
                            }
                        },
                    )
                },
            ) { innerPadding ->
                AppContentState(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .padding(innerPadding),
                ) {
                    LazyColumn(
                        modifier =
                            Modifier
                                .fillMaxSize()
                                .widthIn(max = 840.dp),
                        contentPadding = PaddingValues(WorkoutTheme.spacing.lg),
                        verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.md),
                    ) {
                        item {
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.padding(WorkoutTheme.spacing.lg),
                                    verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.md),
                                ) {
                                    OutlinedTextField(
                                        value = uiState.mealName,
                                        onValueChange = onMealNameChanged,
                                        modifier = Modifier.fillMaxWidth(),
                                        singleLine = true,
                                        label = { Text("餐单名称") },
                                    )
                                    MacroOverviewCard(
                                        summary = uiState.summary,
                                        title = "营养汇总",
                                        subtitle = "${uiState.selectedItems.size} 种食物",
                                    )
                                }
                            }
                        }
                        item {
                            Text(
                                text = "已选食物",
                                style = MaterialTheme.typography.titleLarge,
                            )
                        }
                        if (uiState.selectedItems.isEmpty()) {
                            item {
                                AppEmptyState(
                                    title = UiText.DynamicString("还没有添加食物"),
                                    message = UiText.DynamicString("从下方饮食库继续添加，系统会自动累计热量和三大营养素。"),
                                )
                            }
                        } else {
                            items(uiState.selectedItems, key = { "${it.foodId.value}-${it.orderIndex}" }) { item ->
                                MealItemCard(
                                    item = item,
                                    onIncreaseQuantity = { onIncreaseQuantity(item.foodId) },
                                    onDecreaseQuantity = { onDecreaseQuantity(item.foodId) },
                                    onRemoveFood = { onRemoveFood(item.foodId) },
                                )
                            }
                        }
                        item {
                            OutlinedTextField(
                                value = uiState.searchKeyword,
                                onValueChange = onSearchChanged,
                                modifier = Modifier.fillMaxWidth(),
                                singleLine = true,
                                label = { Text("继续添加食物") },
                                placeholder = { Text("搜索名称、别名或份量") },
                                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                            )
                        }
                        items(uiState.libraryFoods, key = { it.id.value }) { food ->
                            AddableFoodCard(
                                food = food,
                                onAddFood = { onAddFood(food) },
                            )
                        }
                        item {
                            Button(
                                onClick = onSaveMeal,
                                modifier = Modifier.fillMaxWidth(),
                                enabled = !uiState.isSaving,
                            ) {
                                Text(if (uiState.isSaving) "保存中…" else "保存餐单")
                            }
                        }
                    }
                }
            }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FoodLibraryContent(
    query: FoodQuery,
    foods: List<FoodItem>,
    savedMeals: List<SavedMeal>,
    isEmpty: Boolean,
    onBack: () -> Unit,
    onOpenFoodDetail: (FoodId) -> Unit,
    onOpenMealEditor: (Long?) -> Unit,
    onSearchChanged: (String) -> Unit,
    onToggleFavorite: (FoodId) -> Unit,
    onSortOrderChanged: (FoodSortOrder) -> Unit,
    onFavoriteFilterChanged: (Boolean) -> Unit,
    onCategoryToggled: (FoodCategory) -> Unit,
    onResetFilters: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var showFilterSheet by rememberSaveable { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val contentStartIndex = 2 + if (savedMeals.isNotEmpty()) 1 else 0
    val browsePosition by remember(foods.size, contentStartIndex, listState) {
        derivedStateOf {
            calculateCatalogBrowsePosition(
                totalCount = foods.size,
                firstVisibleItemIndex = listState.firstVisibleItemIndex,
                contentStartIndex = contentStartIndex,
            )
        }
    }
    Scaffold(
        modifier = modifier,
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text("饮食库") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = null)
                    }
                },
            )
        },
    ) { innerPadding ->
        AppContentState(
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                LazyColumn(
                    state = listState,
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .widthIn(max = 840.dp),
                    contentPadding =
                        PaddingValues(
                            start = WorkoutTheme.spacing.lg,
                            top = WorkoutTheme.spacing.lg,
                            end = WorkoutTheme.spacing.lg + 58.dp,
                            bottom = WorkoutTheme.spacing.lg,
                        ),
                    verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.md),
                ) {
                    item {
                        OutlinedTextField(
                            value = query.keyword,
                            onValueChange = onSearchChanged,
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true,
                            label = { Text("搜索食物") },
                            placeholder = { Text("例如 鸡胸肉、米饭、酸奶") },
                            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                        )
                    }
                    item {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            TextButton(onClick = { showFilterSheet = true }) {
                                Icon(Icons.Outlined.FilterList, contentDescription = null)
                                Text(
                                    text = "筛选与排序",
                                    modifier = Modifier.padding(start = WorkoutTheme.spacing.xs),
                                )
                            }
                            TextButton(onClick = { onOpenMealEditor(null) }) {
                                Text("新建餐单")
                            }
                        }
                    }
                    if (savedMeals.isNotEmpty()) {
                        item {
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Column(
                                    modifier = Modifier.padding(WorkoutTheme.spacing.lg),
                                    verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.sm),
                                ) {
                                    Text(
                                        text = "我的餐单",
                                        style = MaterialTheme.typography.titleMedium,
                                    )
                                    savedMeals.take(3).forEach { meal ->
                                        Row(
                                            modifier =
                                                Modifier
                                                    .fillMaxWidth()
                                                    .clickable { onOpenMealEditor(meal.id) }
                                                    .padding(vertical = WorkoutTheme.spacing.xs),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Column(
                                                modifier = Modifier.weight(1f),
                                                verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.xs),
                                            ) {
                                                Text(
                                                    text = meal.name,
                                                    style = MaterialTheme.typography.bodyLarge,
                                                    fontWeight = FontWeight.SemiBold,
                                                )
                                                Text(
                                                    text =
                                                        "${meal.summary.totalCalories.prettyNumber()} kcal · " +
                                                            "蛋白 ${meal.summary.totalProteinGrams.prettyNumber()} g",
                                                    style = MaterialTheme.typography.bodyMedium,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                )
                                            }
                                            Text(
                                                text = "编辑",
                                                style = MaterialTheme.typography.labelLarge,
                                                color = MaterialTheme.colorScheme.primary,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    if (isEmpty) {
                        item {
                            AppEmptyState(
                                title = UiText.DynamicString("没有匹配的食物"),
                                message = UiText.DynamicString("换个关键词，或放宽分类 / 收藏筛选试试。"),
                            )
                        }
                    } else {
                        items(foods, key = { it.id.value }) { food ->
                            FoodListItem(
                                food = food,
                                onOpenFoodDetail = { onOpenFoodDetail(food.id) },
                                onToggleFavorite = { onToggleFavorite(food.id) },
                            )
                        }
                    }
                }
                browsePosition?.let { position ->
                    CatalogBrowsePositionBar(
                        position = position,
                        modifier =
                            Modifier
                                .align(Alignment.CenterEnd)
                                .padding(end = WorkoutTheme.spacing.xs),
                    )
                }
            }
        }
    }
    if (showFilterSheet) {
        FoodFilterSheet(
            query = query,
            onDismissRequest = { showFilterSheet = false },
            onSortOrderChanged = onSortOrderChanged,
            onFavoriteFilterChanged = onFavoriteFilterChanged,
            onCategoryToggled = onCategoryToggled,
            onResetFilters = onResetFilters,
        )
    }
}

@Composable
private fun FoodListItem(
    food: FoodItem,
    onOpenFoodDetail: () -> Unit,
    onToggleFavorite: () -> Unit,
) {
    Card(
        modifier =
            Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpenFoodDetail),
    ) {
        Row(
            modifier = Modifier.padding(WorkoutTheme.spacing.lg),
            horizontalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CatalogImage(
                imageAssetName = food.imageAssetName,
                placeholderLabel = food.placeholderLabel,
                modifier = Modifier.width(104.dp),
                contentDescription = food.name,
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.xs),
            ) {
                Text(
                    text = food.name,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = food.category.label(),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = "${food.servingLabel} · ${food.servingSizeGrams.prettyNumber()} g",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Text(
                    text =
                        "${food.caloriesPerServing.prettyNumber()} kcal · " +
                            "P ${food.proteinGrams.prettyNumber()} / " +
                            "C ${food.carbohydrateGrams.prettyNumber()} / " +
                            "F ${food.fatGrams.prettyNumber()}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = onToggleFavorite) {
                Icon(
                    imageVector = if (food.isFavorite) Icons.Outlined.Star else Icons.Outlined.StarBorder,
                    contentDescription = null,
                )
            }
        }
    }
}

@Composable
private fun AddableFoodCard(
    food: FoodItem,
    onAddFood: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.padding(WorkoutTheme.spacing.lg),
            horizontalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.md),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CatalogImage(
                imageAssetName = food.imageAssetName,
                placeholderLabel = food.placeholderLabel,
                modifier = Modifier.width(88.dp),
                contentDescription = food.name,
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.xs),
            ) {
                Text(text = food.name, style = MaterialTheme.typography.titleSmall)
                Text(
                    text = "${food.caloriesPerServing.prettyNumber()} kcal · ${food.servingLabel}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = onAddFood) {
                Icon(Icons.Outlined.Add, contentDescription = null)
            }
        }
    }
}

@Composable
private fun MealItemCard(
    item: SavedMealItem,
    onIncreaseQuantity: () -> Unit,
    onDecreaseQuantity: () -> Unit,
    onRemoveFood: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(WorkoutTheme.spacing.lg),
            verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.sm),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.md),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                CatalogImage(
                    imageAssetName = item.imageAssetName,
                    placeholderLabel = item.placeholderLabel,
                    modifier = Modifier.width(88.dp),
                    contentDescription = item.foodName,
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.xs),
                ) {
                    Text(text = item.foodName, style = MaterialTheme.typography.titleSmall)
                    Text(
                        text =
                            "${item.servingLabel} · 数量 ${item.quantity.prettyNumber()} · " +
                                "${(item.caloriesPerServing * item.quantity).prettyNumber()} kcal",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.xs),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onDecreaseQuantity) {
                        Icon(Icons.Outlined.Remove, contentDescription = null)
                    }
                    Text(item.quantity.prettyNumber(), style = MaterialTheme.typography.titleMedium)
                    IconButton(onClick = onIncreaseQuantity) {
                        Icon(Icons.Outlined.Add, contentDescription = null)
                    }
                }
                TextButton(onClick = onRemoveFood) {
                    Text("移除")
                }
            }
        }
    }
}

@Composable
private fun MacroOverviewCard(
    summary: MealNutritionSummary,
    title: String,
    subtitle: String,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(WorkoutTheme.spacing.lg),
            verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.sm),
        ) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = "${summary.totalCalories.prettyNumber()} kcal",
                style = MaterialTheme.typography.headlineSmall,
            )
            Text(
                text =
                    "蛋白 ${summary.totalProteinGrams.prettyNumber()} g · " +
                        "碳水 ${summary.totalCarbohydrateGrams.prettyNumber()} g · " +
                        "脂肪 ${summary.totalFatGrams.prettyNumber()} g",
                style = MaterialTheme.typography.bodyLarge,
            )
            Text(
                text = "总重量 ${summary.totalWeightGrams.prettyNumber()} g",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun InfoCard(
    title: String,
    body: String,
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier.padding(WorkoutTheme.spacing.lg),
            verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.xs),
        ) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Text(
                text = body,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun FoodFilterSheet(
    query: FoodQuery,
    onDismissRequest: () -> Unit,
    onSortOrderChanged: (FoodSortOrder) -> Unit,
    onFavoriteFilterChanged: (Boolean) -> Unit,
    onCategoryToggled: (FoodCategory) -> Unit,
    onResetFilters: () -> Unit,
) {
    ModalBottomSheet(onDismissRequest = onDismissRequest) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = WorkoutTheme.spacing.lg),
            verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.md),
        ) {
            Text(
                text = "筛选饮食库",
                style = MaterialTheme.typography.titleLarge,
            )
            FilterSection(title = "排序") {
                FoodSortOrder.entries.forEach { value ->
                    FilterChip(
                        selected = query.sortOrder == value,
                        onClick = { onSortOrderChanged(value) },
                        label = { Text(value.label()) },
                    )
                }
            }
            FilterSection(title = "分类") {
                FoodCategory.entries.forEach { value ->
                    FilterChip(
                        selected = value in query.filter.categories,
                        onClick = { onCategoryToggled(value) },
                        label = { Text(value.label()) },
                    )
                }
            }
            FilterSection(title = "收藏") {
                FilterChip(
                    selected = query.filter.favoritesOnly,
                    onClick = { onFavoriteFilterChanged(!query.filter.favoritesOnly) },
                    label = { Text("只看收藏") },
                )
            }
            Row(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(bottom = WorkoutTheme.spacing.lg),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                TextButton(onClick = onResetFilters) {
                    Text("重置")
                }
                TextButton(onClick = onDismissRequest) {
                    Text("完成")
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FilterSection(
    title: String,
    content: @Composable () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.sm)) {
        Text(text = title, style = MaterialTheme.typography.titleMedium)
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.sm),
            verticalArrangement = Arrangement.spacedBy(WorkoutTheme.spacing.sm),
        ) {
            content()
        }
    }
}

private fun FoodSortOrder.label(): String =
    when (this) {
        FoodSortOrder.NAME -> "名称"
        FoodSortOrder.CALORIES_ASC -> "热量从低到高"
        FoodSortOrder.PROTEIN_DESC -> "蛋白质优先"
        FoodSortOrder.FAVORITES_FIRST -> "收藏优先"
    }

private fun FoodCategory.label(): String =
    when (this) {
        FoodCategory.PROTEIN -> "蛋白质"
        FoodCategory.CARBOHYDRATE -> "主食碳水"
        FoodCategory.VEGETABLE -> "蔬菜"
        FoodCategory.FRUIT -> "水果"
        FoodCategory.DAIRY -> "乳制品"
        FoodCategory.FAT_SOURCE -> "脂肪来源"
        FoodCategory.BEVERAGE -> "饮品"
        FoodCategory.SNACK -> "零食"
        FoodCategory.READY_MEAL -> "即食组合"
    }

private fun Double.prettyNumber(): String =
    if (this % 1.0 == 0.0) {
        toInt().toString()
    } else {
        String.format("%.1f", this)
    }

@Preview(showBackground = true)
@Composable
private fun FoodLibraryPreview() {
    WorkoutThemeHost.AppTheme {
        FoodLibraryScreen(
            uiState =
                FoodLibraryUiState.Content(
                    query = FoodQuery(),
                    foods = sampleFoods(),
                    savedMeals = listOf(sampleMeal()),
                ),
            onBack = {},
            onOpenFoodDetail = {},
            onOpenMealEditor = {},
            onSearchChanged = {},
            onToggleFavorite = {},
            onSortOrderChanged = {},
            onFavoriteFilterChanged = {},
            onCategoryToggled = {},
            onResetFilters = {},
            onRetry = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun FoodDetailPreview() {
    WorkoutThemeHost.AppTheme {
        FoodDetailScreen(
            uiState = FoodDetailUiState.Content(sampleFoods().first()),
            onBack = {},
            onAddToMeal = {},
            onToggleFavorite = {},
            onRetry = {},
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun MealEditorPreview() {
    WorkoutThemeHost.AppTheme {
        MealEditorScreen(
            uiState =
                MealEditorUiState.Editing(
                    mealId = 1L,
                    mealName = "训练后恢复餐",
                    selectedItems = sampleMeal().items,
                    searchKeyword = "",
                    libraryFoods = sampleFoods(),
                    summary = sampleMeal().summary,
                    isSaving = false,
                    canDelete = true,
                ),
            onBack = {},
            onMealNameChanged = {},
            onSearchChanged = {},
            onAddFood = {},
            onIncreaseQuantity = {},
            onDecreaseQuantity = {},
            onRemoveFood = {},
            onSaveMeal = {},
            onDeleteMeal = {},
            onRetry = {},
        )
    }
}

private fun sampleFoods(): List<FoodItem> =
    listOf(
        FoodItem(
            id = FoodId("chicken_breast"),
            name = "鸡胸肉",
            category = FoodCategory.PROTEIN,
            servingSizeGrams = 120.0,
            servingLabel = "1 份",
            caloriesPerServing = 198.0,
            proteinGrams = 37.0,
            carbohydrateGrams = 0.0,
            fatGrams = 4.0,
            placeholderLabel = "Protein",
            isFavorite = true,
        ),
        FoodItem(
            id = FoodId("rice"),
            name = "米饭",
            category = FoodCategory.CARBOHYDRATE,
            servingSizeGrams = 150.0,
            servingLabel = "1 碗",
            caloriesPerServing = 174.0,
            proteinGrams = 3.0,
            carbohydrateGrams = 38.0,
            fatGrams = 0.3,
            placeholderLabel = "Carb",
        ),
    )

private fun sampleMeal(): SavedMeal {
    val items =
        listOf(
            SavedMealItem(
                foodId = FoodId("chicken_breast"),
                foodName = "鸡胸肉",
                quantity = 1.0,
                orderIndex = 0,
                servingSizeGrams = 120.0,
                servingLabel = "1 份",
                caloriesPerServing = 198.0,
                proteinGrams = 37.0,
                carbohydrateGrams = 0.0,
                fatGrams = 4.0,
                placeholderLabel = "Protein",
            ),
            SavedMealItem(
                foodId = FoodId("rice"),
                foodName = "米饭",
                quantity = 1.0,
                orderIndex = 1,
                servingSizeGrams = 150.0,
                servingLabel = "1 碗",
                caloriesPerServing = 174.0,
                proteinGrams = 3.0,
                carbohydrateGrams = 38.0,
                fatGrams = 0.3,
                placeholderLabel = "Carb",
            ),
        )
    return SavedMeal(
        id = 1L,
        name = "恢复餐",
        items = items,
        summary =
            MealNutritionSummary(
                totalWeightGrams = 270.0,
                totalCalories = 372.0,
                totalProteinGrams = 40.0,
                totalCarbohydrateGrams = 38.0,
                totalFatGrams = 4.3,
                itemCount = 2,
            ),
        updatedAtEpochMillis = 0L,
    )
}
