package com.boardgamegeek.ui

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContract
import androidx.activity.viewModels
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.boardgamegeek.R
import com.boardgamegeek.export.Constants
import com.boardgamegeek.livedata.ProgressData
import com.boardgamegeek.ui.compose.Drawer
import com.boardgamegeek.ui.compose.DrawerItem
import com.boardgamegeek.ui.compose.MenuAppBarAction
import com.boardgamegeek.ui.theme.BggAppTheme
import com.boardgamegeek.ui.viewmodel.DataPortViewModel
import com.boardgamegeek.util.FileUtils
import com.google.firebase.Firebase
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.analytics.analytics
import com.google.firebase.analytics.logEvent
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch
import timber.log.Timber

@AndroidEntryPoint
class DataActivity : BaseActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (savedInstanceState == null) {
            Firebase.analytics.logEvent(FirebaseAnalytics.Event.VIEW_ITEM) {
                param(FirebaseAnalytics.Param.CONTENT_TYPE, "Backup")
            }
        }

        setContent {
            val coroutineScope = rememberCoroutineScope()
            val drawerState = rememberDrawerState(DrawerValue.Closed)
            val snackbarHostState = remember { SnackbarHostState() }

            val viewModel by viewModels<DataPortViewModel>()
            val message by viewModel.message.observeAsState()
            val collectionViewProgress by viewModel.collectionViewProgress.observeAsState(ProgressData())
            val gameProgress by viewModel.gameProgress.observeAsState(ProgressData())
            val userProgress by viewModel.userProgress.observeAsState(ProgressData())

            val collectionViewsExportLauncher = rememberLauncherForActivityResult(
                ExportFileContract()
            ) { uri ->
                uri?.let {
                    tryUriPermission(it)
                    viewModel.exportCollectionViews(it)
                    logAction("Export")
                }
            }
            val collectionViewsImportLauncher = rememberLauncherForActivityResult(
                ImportFileContract()
            ) { uri ->
                uri?.let {
                    tryUriPermission(it)
                    viewModel.importCollectionViews(it)
                    logAction("Import")
                }
            }

            val gamesExportLauncher = rememberLauncherForActivityResult(ExportFileContract()) { uri ->
                uri?.let {
                    tryUriPermission(it)
                    viewModel.exportGames(it)
                    logAction("Export")
                }
            }
            val gamesImportLauncher = rememberLauncherForActivityResult(ImportFileContract()) { uri ->
                uri?.let {
                    tryUriPermission(it)
                    viewModel.importGames(it)
                    logAction("Import")
                }
            }

            val usersExportLauncher = rememberLauncherForActivityResult(ExportFileContract()) { uri ->
                uri?.let {
                    tryUriPermission(it)
                    viewModel.exportUsers(it)
                    logAction("Export")
                }
            }
            val usersImportLauncher = rememberLauncherForActivityResult(ImportFileContract()) { uri ->
                uri?.let {
                    tryUriPermission(it)
                    viewModel.importUsers(it)
                    logAction("Import")
                }
            }

            BggAppTheme {
                LaunchedEffect(message) {
                    message?.getContentIfNotHandled()?.let {
                        coroutineScope.launch {
                            snackbarHostState.showSnackbar(it)
                        }
                    }
                }

                Drawer(
                    drawerState = drawerState,
                    selectedItem = DrawerItem.Backup,
                ) {
                    Scaffold(
                        topBar = {
                            TopAppBar(
                                title = { Text(stringResource(R.string.title_data)) },
                                scrollBehavior = TopAppBarDefaults.enterAlwaysScrollBehavior(rememberTopAppBarState()),
                                navigationIcon = { MenuAppBarAction { coroutineScope.launch { drawerState.open() } } },
                            )
                        },
                        snackbarHost = { SnackbarHost(snackbarHostState) },
                    ) { contentPadding ->
                        DataScreenContent(
                            collectionViewProgress = collectionViewProgress,
                            gameProgress = gameProgress,
                            userProgress = userProgress,
                            modifier = Modifier.padding(contentPadding),
                            onExportCollectionViews = { collectionViewsExportLauncher.launch(Constants.TYPE_COLLECTION_VIEWS_DESCRIPTION) },
                            onImportCollectionViews = { collectionViewsImportLauncher.launch(null) },
                            onExportGames = { gamesExportLauncher.launch(Constants.TYPE_GAMES_DESCRIPTION) },
                            onImportGames = { gamesImportLauncher.launch(null) },
                            onExportUsers = { usersExportLauncher.launch(Constants.TYPE_USERS_DESCRIPTION) },
                            onImportUsers = { usersImportLauncher.launch(null) },
                            onDeleteData = { viewModel.clearAllData() }
                        )
                    }
                }
            }
        }
    }

    private fun tryUriPermission(uri: Uri) {
        try {
            contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            )
        } catch (e: SecurityException) {
            Timber.e(e, "Could not persist URI permissions for '%s'.", uri.toString())
        }
    }

    private fun logAction(action: String) {
        Firebase.analytics.logEvent("DataManagement") {
            param("Action", action)
        }
    }
}

@Composable
private fun DataScreenContent(
    collectionViewProgress: ProgressData,
    gameProgress: ProgressData,
    userProgress: ProgressData,
    modifier: Modifier = Modifier,
    onExportCollectionViews: () -> Unit = {},
    onImportCollectionViews: () -> Unit = {},
    onExportGames: () -> Unit = {},
    onImportGames: () -> Unit = {},
    onExportUsers: () -> Unit = {},
    onImportUsers: () -> Unit = {},
    onDeleteData: () -> Unit = {},
) {
    var showDeleteConfirmation by remember { mutableStateOf(false) }
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(dimensionResource(R.dimen.material_margin_horizontal))
    ) {
        Text(
            text = stringResource(R.string.description_backup),
            style = MaterialTheme.typography.bodyMedium,
            modifier = Modifier.padding(bottom = dimensionResource(R.dimen.padding_extra)),
        )

        DataStepRow(
            title = stringResource(R.string.backup_type_collection_view),
            description = stringResource(R.string.backup_description_collection_view),
            progressData = collectionViewProgress,
            onExportClick = onExportCollectionViews,
            onImportClick = onImportCollectionViews,
        )

        DataStepRow(
            title = stringResource(R.string.backup_type_game),
            description = stringResource(R.string.backup_description_game),
            progressData = gameProgress,
            onExportClick = onExportGames,
            onImportClick = onImportGames,
        )

        DataStepRow(
            title = stringResource(R.string.backup_type_user),
            description = stringResource(R.string.backup_description_user),
            progressData = userProgress,
            onExportClick = onExportUsers,
            onImportClick = onImportUsers,
        )

        HorizontalDivider(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(8.dp),
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = dimensionResource(R.dimen.padding_standard)),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedButton(
                onClick = { showDeleteConfirmation = true }
            ) {
                Text(stringResource(R.string.delete_all_data))
            }
        }

        if (showDeleteConfirmation) {
            AlertDialog(
                onDismissRequest = { showDeleteConfirmation = false },
                title = { Text(text = stringResource(id = R.string.delete_all_data_title)) },
                text = { Text(text = stringResource(id = R.string.delete_all_data_message)) },
                confirmButton = {
                    TextButton(onClick = {
                        onDeleteData()
                        showDeleteConfirmation = false
                    }) {
                        Text(text = stringResource(id = R.string.delete))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { showDeleteConfirmation = false }) {
                        Text(text = stringResource(id = R.string.cancel))
                    }
                }
            )
        }
    }
}

private class ExportFileContract : ActivityResultContract<String, Uri?>() {
    override fun createIntent(context: Context, input: String): Intent {
        return Intent(Intent.ACTION_CREATE_DOCUMENT)
            .addCategory(Intent.CATEGORY_OPENABLE)
            .setType("application/*")
            .putExtra(Intent.EXTRA_TITLE, FileUtils.getExportFileName(input))
    }

    override fun parseResult(resultCode: Int, intent: Intent?): Uri? {
        return if (resultCode == Activity.RESULT_OK) intent?.data else null
    }
}

private class ImportFileContract : ActivityResultContract<Unit?, Uri?>() {
    override fun createIntent(context: Context, input: Unit?): Intent {
        return Intent(Intent.ACTION_OPEN_DOCUMENT)
            .addCategory(Intent.CATEGORY_OPENABLE)
            .setType("application/*")
    }

    override fun parseResult(resultCode: Int, intent: Intent?): Uri? {
        return if (resultCode == Activity.RESULT_OK) intent?.data else null
    }
}

@Preview(showBackground = true)
@Composable
private fun DataScreenPreview() {
    BggAppTheme {
        DataScreenContent(
            collectionViewProgress = ProgressData(current = 50, max = 100, mode = ProgressData.Mode.DETERMINATE),
            gameProgress = ProgressData(mode = ProgressData.Mode.INDETERMINATE),
            userProgress = ProgressData(mode = ProgressData.Mode.OFF),
            onExportCollectionViews = {},
            onImportCollectionViews = {},
            onExportGames = {},
            onImportGames = {},
            onExportUsers = {},
            onImportUsers = {}
        )
    }
}

@Composable
private fun DataStepRow(
    title: String,
    description: String,
    progressData: ProgressData,
    modifier: Modifier = Modifier,
    onExportClick: () -> Unit = {},
    onImportClick: () -> Unit = {},
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = dimensionResource(R.dimen.padding_half))
            .heightIn(min = dimensionResource(R.dimen.view_row_height)),
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = description,
            style = MaterialTheme.typography.bodyMedium
        )

        when (progressData.mode) {
            ProgressData.Mode.OFF -> {
                Spacer(modifier = Modifier.height(dimensionResource(R.dimen.progress_bar_height) + (dimensionResource(R.dimen.padding_half) * 2)))
            }
            ProgressData.Mode.INDETERMINATE -> {
                LinearProgressIndicator(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = dimensionResource(R.dimen.padding_half))
                        .height(dimensionResource(R.dimen.progress_bar_height)),
                    strokeCap = StrokeCap.Butt,
                )
            }
            ProgressData.Mode.DETERMINATE -> {
                LinearProgressIndicator(
                    progress = { progressData.progress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = dimensionResource(R.dimen.padding_half))
                        .height(dimensionResource(R.dimen.progress_bar_height)),
                    strokeCap = StrokeCap.Butt,
                )
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = dimensionResource(R.dimen.padding_standard)),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = onExportClick,
                enabled = !progressData.running,
            ) {
                Text(text = stringResource(R.string.title_export))
            }

            Spacer(modifier = Modifier.width(24.dp))

            Button(
                onClick = onImportClick,
                enabled = !progressData.running,
            ) {
                Text(text = stringResource(R.string.title_import))
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun DataStepRowPreview() {
    BggAppTheme {
        DataStepRow(
            title = "Game",
            description = "All kinds of stuff goes here.",
            progressData = ProgressData(current = 35, max = 100, mode = ProgressData.Mode.DETERMINATE),
        )
    }
}
