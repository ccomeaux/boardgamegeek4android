package com.boardgamegeek.ui

import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.annotation.StringRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.boardgamegeek.R
import com.boardgamegeek.model.Person
import com.boardgamegeek.ui.compose.*
import com.boardgamegeek.ui.theme.BggAppTheme
import com.boardgamegeek.ui.viewmodel.DesignersViewModel
import dagger.hilt.android.AndroidEntryPoint
import java.util.Date

@AndroidEntryPoint
class DesignersActivity : BaseActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        setContent {
            val context = LocalContext.current
            BggAppTheme {
                Drawer {
                    DesignersScreen(
                        onUpClick = { onBackPressedDispatcher.onBackPressed() },
                        onDesignerClick = { id, name -> PersonActivity.startForDesigner(context, id, name) }
                    )
                }
            }
        }
    }
}

@Composable
private fun DesignersScreen(
    onUpClick: () -> Unit,
    onDesignerClick: (id: Int, name: String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: DesignersViewModel = viewModel(),
) {
    val scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior(rememberTopAppBarState())
    val uiState by viewModel.uiState.collectAsState()

    val successState = uiState as? DesignersViewModel.UiState.Success
    val designerCount by remember { derivedStateOf { successState?.designersByHeader?.values?.sumOf { it.size } ?: 0 } }

    val calculationProgressState = successState?.statsCalculationProgress ?: 0.0f
    val animatedProgress by animateFloatAsState(
        targetValue = calculationProgressState,
        animationSpec = if (calculationProgressState == 0.0f) snap() else ProgressIndicatorDefaults.ProgressAnimationSpec,
        label = "StatsCalculationProgress",
    )

    val showProgress by remember {
        derivedStateOf { animatedProgress > 0.0f && animatedProgress < 1.0f }
    }

    Scaffold(
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            Column {
                DesignersTopBar(
                    designersCount = designerCount,
                    onUpClick = onUpClick,
                    onRefreshClick = { viewModel.calculateStats() },
                    onSortClick = { sortType -> viewModel.sort(sortType) },
                    sortBy = successState?.sortType ?: Person.SortType.Name,
                    scrollBehavior = scrollBehavior,
                )
                if (showProgress) {
                    LinearProgressIndicator(
                        progress = { animatedProgress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp),
                        strokeCap = StrokeCap.Butt,
                    )
                }
            }
        },
    ) { contentPadding ->
        DesignersContent(
            uiState = uiState,
            onDesignerClick = onDesignerClick,
            contentPadding = contentPadding,
        )
    }
}

private enum class DesignersSort(
    val type: Person.SortType,
    @param:StringRes val labelResId: Int,
) {
    Name(Person.SortType.Name, R.string.menu_sort_name),
    ItemCount(Person.SortType.ItemCount, R.string.menu_sort_item_count),
    Whitmore(Person.SortType.WhitmoreScore, R.string.menu_sort_whitmore_score)
}

@Composable
private fun DesignersTopBar(
    designersCount: Int,
    onUpClick: () -> Unit,
    onRefreshClick: () -> Unit,
    onSortClick: (Person.SortType) -> Unit,
    sortBy: Person.SortType,
    modifier: Modifier = Modifier,
    scrollBehavior: TopAppBarScrollBehavior? = null,
) {
    var expandedMenu by remember { mutableStateOf(false) }
    MediumFlexibleTopAppBar(
        title = { Text(stringResource(id = R.string.title_designers)) },
        subtitle = {
            if (designersCount > 0) {
                DesignersSort.entries.find { it.type == sortBy }?.let {
                    Text(stringResource(R.string.count_by_sort, designersCount, stringResource(it.labelResId)))
                }
            }
        },
        modifier = modifier,
        navigationIcon = { UpAppBarAction { onUpClick() } },
        actions = {
            RefreshAppBarAction(onRefreshClick)
            SortAppBarAction { expandedMenu = true }
            DropdownMenu(
                expanded = expandedMenu,
                onDismissRequest = { expandedMenu = false }
            ) {
                DesignersSort.entries.forEach { sortItem ->
                    DropdownMenuItem(
                        text = { Text(stringResource(sortItem.labelResId)) },
                        leadingIcon = {
                            RadioButton(
                                selected = (sortItem.type == sortBy),
                                onClick = null
                            )
                        },
                        onClick = {
                            expandedMenu = false
                            onSortClick(sortItem.type)
                        }
                    )
                }
            }
        },
        scrollBehavior = scrollBehavior,
    )
}

@Composable
private fun DesignersContent(
    uiState: DesignersViewModel.UiState,
    onDesignerClick: (id: Int, name: String) -> Unit,
    contentPadding: PaddingValues = PaddingValues(0.dp),
) {
    when (uiState) {
        is DesignersViewModel.UiState.Loading -> {
            BggLoadingIndicatorBox(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(contentPadding)
            )
        }
        is DesignersViewModel.UiState.Error -> {
            EmptyFullSizeScrollableContent(
                uiState.message,
                painterResource(R.drawable.designer_24px),
                padding = contentPadding,
            )
        }
        is DesignersViewModel.UiState.Success -> {
            val designers = uiState.designersByHeader
            if (designers.isEmpty()) {
                EmptyFullSizeScrollableContent(
                    R.string.empty_designers,
                    painterResource(R.drawable.designer_24px),
                    padding = contentPadding,
                )
            } else {
                LazyColumn(contentPadding = contentPadding) {
                    designers.forEach { (headerText, designerList) ->
                        stickyHeader(key = "header_$headerText") {
                            ListHeader(headerText)
                        }
                        itemsIndexed(
                            items = designerList,
                            key = { _, designer -> designer.id }
                        ) { index, designer ->
                            Column(modifier = Modifier.animateItem()) {
                                PersonListItem(
                                    person = designer,
                                    onClick = { onDesignerClick(designer.id, designer.name) },
                                )
                                if (index < designerList.lastIndex) {
                                    HorizontalDivider()
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@PreviewLightDark
@Composable
private fun DesignersHeaderPreview() {
    BggAppTheme {
        DesignersTopBar(
            designersCount = 1234,
            onUpClick = {},
            onRefreshClick = {},
            onSortClick = {},
            sortBy = Person.SortType.Name,
        )
    }
}

@Preview(heightDp = 256, showBackground = true)
@Composable
private fun DesignersContentPreview() {
    BggAppTheme {
        DesignersContent(
            uiState = DesignersViewModel.UiState.Success(
                sortType = Person.SortType.Name,
                designersByHeader = mapOf(
                    "A" to listOf(
                        Person(
                            internalId = 42L,
                            id = 1,
                            name = "Chris Comeaux",
                            description = "A dude!",
                            updatedTimestamp = null,
                            thumbnailUrl = "",
                            itemCount = 42,
                            whitmoreScore = 17,
                        ),
                        Person(
                            internalId = 43L,
                            id = 2,
                            name = "Stefan Feld",
                            description = "A dude!",
                            updatedTimestamp = Date(),
                            thumbnailUrl = "",
                            itemCount = 1,
                            whitmoreScore = 0,
                        ),
                    )
                )
            ),
            onDesignerClick = { _, _ -> },
        )
    }
}
