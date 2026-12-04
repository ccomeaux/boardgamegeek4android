@file:OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class)

package com.boardgamegeek.ui

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import com.boardgamegeek.R
import com.boardgamegeek.extensions.link
import com.boardgamegeek.extensions.versionName
import com.boardgamegeek.ui.compose.UpAppBarAction
import com.boardgamegeek.ui.theme.BggAppTheme
import com.mikepenz.aboutlibraries.ui.compose.android.produceLibraries
import com.mikepenz.aboutlibraries.ui.compose.m3.LibrariesContainer
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class AboutActivity : BaseActivity() {
    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            BggAppTheme {
                Scaffold(
                    topBar = {
                        TopAppBar(
                            title = { Text(stringResource(R.string.pref_about)) },
                            navigationIcon = {
                                UpAppBarAction { finish() } // TODO
                            }
                        )
                    }
                ) { innerPadding ->
                    val context = LocalContext.current
                    val version = remember { context.versionName() }
                    AboutContent(
                        version,
                        modifier = Modifier.padding(innerPadding)
                    )
                }
            }
        }
    }
}

private data class Author(
    val name: String,
    val username: String,
    val imageUrl: String? = null,
)

private val AUTHORS = listOf(
    Author(
        "Chris Comeaux",
        "ccomeaux",
        "https://cf.geekdo-images.com/avatars/zVTMDFj3T0Kp8JiN1sA0GVEEjLo=/fit-in/64x64/filters:quality(85):strip_icc()/avatar_1271735501.jpg"
    ),
    Author(
        "Dennis Bond",
        "rjnfc",
    ),
    Author("John", "icesphere"),
    Author(
        "Marek Jeszka",
        "Marc6",
        "https://cf.geekdo-images.com/avatars/tqwxVC3yJYcRPE6gnh3r28pocHQ=/fit-in/64x64/filters:quality(85):strip_icc()/avatar_id6915.jpg"
    ),
    Author(
        "Gareth McSorley",
        "Capoeirista",
        "https://cf.geekdo-images.com/avatars/tRYUWRDkqYmbI6ux8I9lp7zT26Y=/fit-in/64x64/filters:quality(85):strip_icc()/avatar_id21494.jpg"
    ),
    Author(
        "Leif Norcott",
        "nibuen",
        "https://cf.geekdo-images.com/avatars/TZEugRrSU8KoD_yTOkWAcsqBZEA=/fit-in/64x64/filters:quality(85):strip_icc()/avatar_20405.jpg"
    ),
)

@Composable
private fun AboutContent(version: String, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val resources = LocalResources.current
    val libraries by produceLibraries(R.raw.aboutlibraries)
    var showBottomSheet by remember { mutableStateOf(false) }
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(
                rememberScrollState(),
                enabled = true,
                reverseScrolling = false,
                flingBehavior = null,
            )
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Image(
            painterResource(R.drawable.ic_launcher_large),
            stringResource(R.string.app_name),
            modifier = Modifier.size(128.dp)
        )
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.displayLarge
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.app_description),
            style = MaterialTheme.typography.bodyMedium
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            stringResource(R.string.pref_about_version, version),
            style = MaterialTheme.typography.labelLarge,
        )
        Button(
            onClick = {
                context.link("https://github.com/ccomeaux/boardgamegeek4android/blob/master/CHANGELOG.md")
            }
        ) {
            Text(stringResource(R.string.pref_change_log))
        }
        Spacer(Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.pref_about_authors),
            style = MaterialTheme.typography.headlineSmall,
        )
        HorizontalDivider()
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
        ) {
            AUTHORS.forEach { AuthorButton(it) }
        }
        Spacer(Modifier.weight(1f))
        Spacer(Modifier.heightIn(80.dp))
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement
                .spacedBy(
                    space = 4.dp,
                    alignment = Alignment.CenterHorizontally
                ),
        ) {
            OutlinedButton(
                onClick = {
                    showBottomSheet = true
                }
            ) {
                Text(stringResource(R.string.pref_about_licenses))
            }
            OutlinedButton(
                onClick = {
                    val intent = Intent(Intent.ACTION_SEND).apply {
                        type = "message/rfc822"
                        putExtra(Intent.EXTRA_EMAIL, arrayOf(resources.getString(R.string.pref_about_contact_us_summary)))
                        putExtra(Intent.EXTRA_SUBJECT, resources.getString(R.string.pref_feedback_title))
                    }
                    context.startActivity(intent)
                }
            ) {
                Text(stringResource(R.string.pref_about_contact_us))
            }
            OutlinedButton(
                onClick = {
                    context.link("https://github.com/ccomeaux/boardgamegeek4android/wiki/Privacy-Policy")
                }
            ) {
                Text(stringResource(R.string.pref_about_privacy_policy))
            }
            OutlinedButton(
                onClick = {
                    context.link("https://boardgamegeek.com/guild/3543")
                }
            ) {
                Text(stringResource(R.string.pref_about_bgg_guild))
            }
        }
        HorizontalDivider()
        Image(
            painterResource(R.drawable.powered_by_bgg_01_sm),
            contentDescription = stringResource(R.string.pref_about_powered_by_bgg),
            modifier = Modifier
                .clip(MaterialTheme.shapes.small)
                .clickable(onClick = { context.link("https://www.boardgamegeek.com/") })
        )
        if (showBottomSheet) {
            ModalBottomSheet(
                onDismissRequest = { showBottomSheet = false },
            ) {
                LibrariesContainer(libraries, Modifier.fillMaxSize())
            }
        }
    }
}

@Composable
private fun AuthorButton(author: Author) {
    val buttonHeight = ButtonDefaults.MediumContainerHeight
    val context = LocalContext.current
    OutlinedButton(
        onClick = {
            BuddyActivity.start(context, author.username, "")
        },
        modifier = Modifier
            .heightIn(min = buttonHeight)
            .padding(4.dp),
        shape = ButtonDefaults.shapesFor(buttonHeight).shape,
        contentPadding = PaddingValues(bottom = 6.dp, top = 6.dp, start = 20.dp, end = 20.dp)
    ) {
        author.imageUrl?.let {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(it)
                    .crossfade(true)
                    .build(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                placeholder = painterResource(R.drawable.person_24px),
                error = painterResource(R.drawable.person_24px),
                modifier = Modifier
                    .padding(end = ButtonDefaults.iconSpacingFor(buttonHeight))
                    .size(ButtonDefaults.iconSizeFor(buttonHeight))
                    .clip(CircleShape)
            )
        }
        Column {
            Text(
                text = author.name,
                style = MaterialTheme.typography.bodyMedium,
            )
            Text(
                text = author.username,
                style = MaterialTheme.typography.labelSmall,
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun AboutContentPreview() {
    AboutContent(
        "7.1.42"
    )
}