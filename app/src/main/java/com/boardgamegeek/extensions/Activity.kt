package com.boardgamegeek.extensions

import android.app.Activity
import androidx.annotation.StringRes
import androidx.core.app.ShareCompat
import com.boardgamegeek.R
import com.google.firebase.analytics.FirebaseAnalytics
import com.google.firebase.analytics.logEvent

fun Activity.shareGame(gameId: Int, gameName: String, method: String, firebaseAnalytics: FirebaseAnalytics? = null) {
    val subject = resources.getString(R.string.share_game_subject, gameName)
    val text = "${resources.getString(R.string.share_game_text)}\n\n${formatGameLink(gameId, gameName)}"
    share(subject, text, R.string.title_share_game)

    firebaseAnalytics?.logEvent(FirebaseAnalytics.Event.SHARE) {
        param(FirebaseAnalytics.Param.METHOD, method)
        param(FirebaseAnalytics.Param.ITEM_ID, gameId.toString())
        param(FirebaseAnalytics.Param.ITEM_NAME, gameName)
        param(FirebaseAnalytics.Param.CONTENT_TYPE, "Game")
    }
}

fun Activity.shareGames(games: List<Pair<Int, String>>, method: String, firebaseAnalytics: FirebaseAnalytics? = null) {
    if (games.isEmpty()) return
    if (games.size == 1) {
        games.first().let {
            this.shareGame(it.first, it.second, method, firebaseAnalytics)
        }
    } else {
        val text = StringBuilder(resources.getString(R.string.share_games_text))
        text.append("\n\n")
        val gameNames = arrayListOf<String>()
        val gameIds = arrayListOf<Int>()
        for ((id, name) in games) {
            text.append(formatGameLink(id, name))
            gameNames.add(name)
            gameIds.add(id)
        }
        share(resources.getString(R.string.share_games_subject), text.toString(), R.string.title_share_games)
        firebaseAnalytics?.logEvent(FirebaseAnalytics.Event.SHARE) {
            param(FirebaseAnalytics.Param.METHOD, method)
            param(FirebaseAnalytics.Param.ITEM_ID, gameIds.formatList())
            param(FirebaseAnalytics.Param.ITEM_NAME, gameNames.formatList())
            param(FirebaseAnalytics.Param.CONTENT_TYPE, "Games")
        }
    }
}

fun Activity.share(subject: String, text: CharSequence, @StringRes titleResId: Int = R.string.title_share) {
    startActivity(
        ShareCompat.IntentBuilder(this)
            .setType("text/plain")
            .setSubject(subject.trim())
            .setText(text)
            .setChooserTitle(titleResId)
            .createChooserIntent()
    )
}

fun formatGameLink(id: Int, name: String) = "$name (${createBggUri(BOARDGAME_PATH, id)})\n"
