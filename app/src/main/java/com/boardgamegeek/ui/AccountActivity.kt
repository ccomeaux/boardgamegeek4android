@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.boardgamegeek.ui

import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.boardgamegeek.R
import com.boardgamegeek.extensions.*
import com.boardgamegeek.model.User
import com.boardgamegeek.ui.compose.Drawer
import com.boardgamegeek.ui.compose.UpAppBarAction
import com.boardgamegeek.ui.theme.BggAppTheme
import com.boardgamegeek.ui.viewmodel.SelfUserViewModel
import com.google.firebase.Firebase
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.analytics.analytics
import com.google.firebase.analytics.logEvent
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class AccountActivity : BaseActivity() {
    private val viewModel by viewModels<SelfUserViewModel>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (savedInstanceState == null) {
            Firebase.analytics.logEvent(FirebaseAnalytics.Event.VIEW_ITEM) {
                param(FirebaseAnalytics.Param.CONTENT_TYPE, "Account")
            }
        }

        setContent {
            val context = LocalContext.current
            val snackbarHostState = remember { SnackbarHostState() }

            val username by viewModel.username.observeAsState()
            val user by viewModel.user.observeAsState()

            BggAppTheme {
                Drawer {
                    Scaffold(
                        topBar = {
                            AccountTopBar(
                                onUpClick = { context.startActivity(context.intentFor<HomeActivity>().clearTop()) },
                                onViewUserClick = { username?.let { linkToBgg("user/$it") } },
                            )
                        },
                        snackbarHost = { SnackbarHost(snackbarHostState) },
                    ) { contentPadding ->
                        AccountScreen(
                            user = user,
                            modifier = Modifier.padding(contentPadding),
                            onSignOutClick = { viewModel.signOut() },
                            onSignInClick = { context.startActivity<LoginActivity>() },
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AccountTopBar(
    modifier: Modifier = Modifier,
    onUpClick: () -> Unit = {},
    onViewUserClick: () -> Unit = {},
) {
    TopAppBar(
        title = {
            Text(stringResource(R.string.title_account))
        },
        modifier = modifier,
        navigationIcon = { UpAppBarAction { onUpClick() } },
        actions = {
            IconButton(
                onClick = { onViewUserClick() },
            ) {
                Icon(
                    painterResource(R.drawable.open_in_browser_24px),
                    contentDescription = stringResource(R.string.menu_view_in_browser)
                )
            }
        }
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class)
@Composable
private fun AccountScreen(
    user: User?,
    modifier: Modifier = Modifier,
    onSignInClick: () -> Unit = {},
    onSignOutClick: () -> Unit = {},
) {
    val context = LocalContext.current
    var showSignOutConfirmation by remember { mutableStateOf(false) }
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .background(MaterialTheme.colorScheme.surface)
            .padding(horizontal = dimensionResource(R.dimen.material_margin_horizontal)),
        verticalArrangement = Arrangement.Top,
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (user == null) {
            Button(
                onClick = onSignInClick,
                modifier = Modifier.padding(16.dp)
            ) {
                Text(text = stringResource(R.string.action_sign_in))
            }
        } else {
            Text(
                text = user.fullName,
                style = MaterialTheme.typography.displaySmall,
            )
            Text(
                text = user.username,
                style = MaterialTheme.typography.headlineSmall,
            )
            AsyncImage(
                model = ImageRequest.Builder(context).data(user.avatarUrl).crossfade(true).build(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                placeholder = painterResource(id = R.drawable.person_image_empty),
                error = painterResource(id = R.drawable.person_image_empty),
                modifier = Modifier
                    .size(88.dp)
                    .clip(CircleShape)
                    .border(1.dp, MaterialTheme.colorScheme.onBackground, CircleShape),
            )
            Button(
                onClick = { showSignOutConfirmation = true },
                modifier = Modifier.padding(16.dp)
            ) {
                Text(text = stringResource(R.string.sign_out))
            }
            OutlinedButton (
                onClick = {
                    val intent = Intent(Settings.ACTION_SYNC_SETTINGS)
                    try {
                        context.startActivity(intent)
                    } catch (_: ActivityNotFoundException) {
                        Toast.makeText(context, "Unable to find the system account activity", Toast.LENGTH_SHORT).show()
                    }
                },
                modifier = Modifier.padding(16.dp)
            ) {
                Text(text = stringResource(R.string.pref_sync_accounts))
            }
            Text(
                text = if (user.updatedTimestamp == 0L)
                    stringResource(R.string.needs_updating)
                else
                    stringResource(R.string.updated_prefix, user.updatedTimestamp.formatTimestamp(context, false).toString()),
                modifier = Modifier.fillMaxWidth(),
                style = MaterialTheme.typography.labelMedium,
                textAlign = TextAlign.End,
            )
        }
    }
    if (showSignOutConfirmation) {
        AlertDialog(
            title = { Text(stringResource(R.string.sign_out)) },
            text = { Text(stringResource(R.string.pref_sync_sign_out_are_you_sure)) },
            onDismissRequest = { showSignOutConfirmation = false },
            confirmButton = {
                TextButton(onClick = {
                    onSignOutClick()
                    showSignOutConfirmation = false
                }) {
                    Text(stringResource(R.string.sign_out))
                }
            },
            dismissButton = {
                TextButton(onClick = { showSignOutConfirmation = false }) { Text(stringResource(R.string.cancel)) }
            },
        )
    }
}

@Preview(widthDp = 480)
@Composable
private fun AccountScreenPreview() {
    val user = User(
        username = "ccomeaux",
        firstName = "Chris",
        lastName = "Comeaux",
        avatarUrl = "",
        playNickname = "Chris",
        updatedTimestamp = System.currentTimeMillis(),
    )
    BggAppTheme {
        AccountScreen(user)
    }
}
