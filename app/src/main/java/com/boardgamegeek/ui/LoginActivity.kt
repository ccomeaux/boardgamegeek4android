package com.boardgamegeek.ui

import android.accounts.Account
import android.accounts.AccountAuthenticatorResponse
import android.accounts.AccountManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.runtime.livedata.observeAsState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.boardgamegeek.R
import com.boardgamegeek.auth.Authenticator
import com.boardgamegeek.extensions.*
import com.boardgamegeek.model.AuthToken
import com.boardgamegeek.ui.compose.BggLoadingIndicator
import com.boardgamegeek.ui.theme.BggAppTheme
import com.boardgamegeek.ui.viewmodel.LoginViewModel
import dagger.hilt.android.AndroidEntryPoint
import timber.log.Timber

/**
 * Activity which displays a login screen to the user, offering registration as well.
 */
@AndroidEntryPoint
class LoginActivity : BaseActivity() {
    private var accountAuthenticatorResponse: AccountAuthenticatorResponse? = null
    private var resultBundle: Bundle? = null

    private var isRequestingNewAccount = false
    private var passwordForAccountCreation: String? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        accountAuthenticatorResponse = intent.getParcelableCompat(AccountManager.KEY_ACCOUNT_AUTHENTICATOR_RESPONSE)
        accountAuthenticatorResponse?.onRequestContinued()

        val initialUsername = intent.getStringExtra(EXTRA_USERNAME)
        isRequestingNewAccount = initialUsername == null

        setContent {
            val viewModel by viewModels<LoginViewModel>()

            val isAuthenticating by viewModel.isAuthenticating.observeAsState(false)
            val authenticationResult by viewModel.authenticationResult.observeAsState()

            var usernameError by remember { mutableStateOf<String?>(null) }
            var passwordError by remember { mutableStateOf<String?>(null) }
            var loginAttempted by remember { mutableStateOf(false) }

            LaunchedEffect(authenticationResult, isAuthenticating) {
                authenticationResult?.let {
                    finishAuthentication(it)
                } ?: if (loginAttempted && !isAuthenticating) {
                    passwordError = getString(R.string.error_incorrect_password)
                } else {
                    // do nothing?
                }
            }

            BackHandler(enabled = isAuthenticating) {
                viewModel.cancel()
            }

            BggAppTheme {
                LoginScreen(
                    initialUsername = initialUsername,
                    isRequestingNewAccount = isRequestingNewAccount,
                    isAuthenticating = isAuthenticating,
                    usernameError = usernameError,
                    passwordError = passwordError,
                    onLogin = { u, p ->
                        usernameError = null
                        passwordError = null
                        if (u.isBlank()) {
                            usernameError = getString(R.string.error_field_required)
                        } else if (p.isEmpty()) {
                            passwordError = getString(R.string.error_field_required)
                        } else {
                            passwordForAccountCreation = p
                            loginAttempted = true
                            viewModel.login(u, p)
                        }
                    }
                )
            }
        }
    }

    override fun finish() {
        if (accountAuthenticatorResponse != null) {
            if (resultBundle != null) {
                accountAuthenticatorResponse?.onResult(resultBundle)
            } else {
                accountAuthenticatorResponse?.onError(
                    AccountManager.ERROR_CODE_CANCELED,
                    "canceled"
                )
            }
            accountAuthenticatorResponse = null
        }
        super.finish()
    }

    private fun finishAuthentication(authToken: AuthToken) {
        val accountManager = AccountManager.get(this)
        val account = Account(authToken.username, Authenticator.ACCOUNT_TYPE)
        try {
            accountManager.setAuthToken(account, Authenticator.AUTH_TOKEN_TYPE, authToken.token)
        } catch (_: SecurityException) {
            // TODO handle all of the errors
            AlertDialog.Builder(this)
                .setTitle(R.string.title_error)
                .setMessage(R.string.error_account_set_auth_token_security_exception)
                .show()
            return
        }
        if (isRequestingNewAccount) {
            try {
                val userData = Bundle().apply {
                    putString(Authenticator.KEY_AUTH_TOKEN_EXPIRY, authToken.expiry.toString())
                }
                var success = accountManager.addAccountExplicitly(account, passwordForAccountCreation, userData)
                if (!success) {
                    Authenticator.removeAccounts(applicationContext)
                    success = accountManager.addAccountExplicitly(account, passwordForAccountCreation, userData)
                }
                if (!success) {
                    val accounts = accountManager.getAccountsByType(Authenticator.ACCOUNT_TYPE)
                    when {
                        accounts.isEmpty() -> {
                            Timber.v("no account!")
                            return
                        }
                        accounts.size != 1 -> {
                            Timber.w("multiple accounts!")
                            return
                        }
                        else -> {
                            val existingAccount = accounts[0]
                            when {
                                existingAccount == null -> return
                                existingAccount.name != account.name -> return
                                else -> accountManager.setPassword(account, passwordForAccountCreation)
                            }
                        }
                    }
                }
            } catch (e: Exception) {
                Timber.e(e, "Error adding account")
                return
            }
        } else {
            accountManager.setPassword(account, passwordForAccountCreation)
        }
        if (authToken.username.isNotBlank()) {
            preferences()[AccountPreferences.KEY_USERNAME] = authToken.username
        } else {
            Timber.w("Username is null")
        }
        val extras = Bundle().apply {
            putString(AccountManager.KEY_ACCOUNT_NAME, authToken.username)
            putString(AccountManager.KEY_ACCOUNT_TYPE, Authenticator.ACCOUNT_TYPE)
        }
        resultBundle = extras
        setResult(RESULT_OK, Intent().putExtras(extras))
        finish()
    }

    companion object {
        private const val EXTRA_USERNAME = "USERNAME"

        fun createIntentBundle(context: Context, response: AccountAuthenticatorResponse?, accountName: String?): Bundle {
            val intent = context.intentFor<LoginActivity>(
                EXTRA_USERNAME to accountName,
                AccountManager.KEY_ACCOUNT_AUTHENTICATOR_RESPONSE to response
            )
            return Bundle().apply {
                putParcelable(AccountManager.KEY_INTENT, intent)
            }
        }
    }
}

@Composable
private fun LoginScreen(
    initialUsername: String?,
    isRequestingNewAccount: Boolean,
    isAuthenticating: Boolean,
    onLogin: (String, String) -> Unit,
    modifier: Modifier = Modifier,
    usernameError: String? = null,
    passwordError: String? = null,
) {
    var username by remember { mutableStateOf(initialUsername ?: "") }
    var password by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp), // M3 ExtraLarge shape
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 6.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(24.dp)
                .verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                stringResource(R.string.title_login),
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(16.dp))
            AnimatedContent(isAuthenticating) { isAuthenticating ->
                if (isAuthenticating) {
                    Box {
                        Column(
                            modifier = Modifier.align(Alignment.Center),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            BggLoadingIndicator()
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = stringResource(R.string.login_progress_signing_in),
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                } else {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        OutlinedTextField(
                            value = username,
                            onValueChange = { if (isRequestingNewAccount) username = it },
                            label = { Text(stringResource(R.string.prompt_username)) },
                            enabled = isRequestingNewAccount,
                            modifier = Modifier.fillMaxWidth(),
                            isError = usernameError != null,
                            supportingText = usernameError?.let { { Text(it) } },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next)
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = password,
                            onValueChange = { password = it },
                            label = { Text(stringResource(R.string.prompt_password)) },
                            modifier = Modifier.fillMaxWidth(),
                            isError = passwordError != null,
                            supportingText = passwordError?.let { { Text(it) } },
                            singleLine = true,
                            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = { onLogin(username, password) }),
                            trailingIcon = {
                                val image =
                                    if (passwordVisible) painterResource(R.drawable.visibility_24px) else painterResource(R.drawable.visibility_off_24px)
                                IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                    Icon(painter = image, contentDescription = null)
                                }
                            }
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = { onLogin(username, password) },
                        ) {
                            Text(stringResource(R.string.action_sign_in))
                        }
                    }
                }
            }
        }
    }
}

@Preview(showBackground = true)
@Composable
private fun LoginScreenPreview() {
    BggAppTheme {
        LoginScreen(
            initialUsername = "Username",
            isRequestingNewAccount = true,
            isAuthenticating = false,
            onLogin = { _, _ -> }
        )
    }
}
