package com.boardgamegeek.auth

import android.accounts.*
import android.content.Context
import android.os.Bundle
import com.boardgamegeek.extensions.AccountPreferences
import com.boardgamegeek.extensions.preferences
import com.boardgamegeek.extensions.set
import com.boardgamegeek.repository.AuthRepository
import com.boardgamegeek.ui.LoginActivity
import com.google.firebase.crashlytics.FirebaseCrashlytics
import timber.log.Timber
import java.io.IOException

class Authenticator(
    private val context: Context,
    private val authRepository: AuthRepository,
) : AbstractAccountAuthenticator(context) {

    @Throws(NetworkErrorException::class)
    override fun addAccount(
        response: AccountAuthenticatorResponse,
        accountType: String,
        authTokenType: String,
        requiredFeatures: Array<String>,
        options: Bundle
    ): Bundle {
        Timber.v("Adding account: accountType=%s, authTokenType=%s", accountType, authTokenType)
        return LoginActivity.createIntentBundle(context, response, null)
    }

    @Throws(NetworkErrorException::class)
    override fun confirmCredentials(response: AccountAuthenticatorResponse, account: Account, options: Bundle): Bundle? {
        Timber.v("confirmCredentials is not supported. If it was we would ask the user for their password.")
        return null
    }

    override fun editProperties(response: AccountAuthenticatorResponse, accountType: String): Bundle {
        Timber.v("editProperties is not supported.")
        throw UnsupportedOperationException()
    }

    @Throws(NetworkErrorException::class)
    override fun getAuthToken(response: AccountAuthenticatorResponse, account: Account, authTokenType: String, options: Bundle): Bundle {
        Timber.v("getting auth token...")

        // If the caller requested an authToken type we don't support, then return an error
        if (authTokenType != AUTH_TOKEN_TYPE) {
            return Bundle().apply {
                putString(AccountManager.KEY_ERROR_MESSAGE, "invalid authTokenType")
            }
        }

        val accountManager = AccountManager.get(context)

        // Return the cached auth token if still valid; if expired, invalidate the token
        val authToken = accountManager.peekAuthToken(account, authTokenType)
        if (!authToken.isNullOrBlank()) {
            if (isKeyExpired(accountManager, account, KEY_AUTH_TOKEN_EXPIRY)) {
                accountManager.invalidateAuthToken(authTokenType, authToken)
            } else {
                Timber.v(toDebugString())
                return createAuthTokenBundle(account, authToken)
            }
        }

        // Ensure the password is valid and not expired, then return the stored AuthToken
        val password = accountManager.getPassword(account)
        if (!password.isNullOrBlank()) {
            authRepository.authenticate(account.name, password, "Renewal")?.let { authEntity ->
                accountManager.setAuthToken(account, authTokenType, authEntity.token)
                accountManager.setUserData(account, KEY_AUTH_TOKEN_EXPIRY, authEntity.expiry.toString())
                Timber.v(toDebugString())
                return createAuthTokenBundle(account, authEntity.token)
            }
        }

        // If we get here, then we couldn't access the user's password - so we need to re-prompt them for their
        // credentials. We do that by creating an intent to display our LoginActivity panel.
        Timber.i("Expired credentials...")
        return LoginActivity.createIntentBundle(context, response, account.name)
    }

    override fun getAuthTokenLabel(authTokenType: String): String? {
        Timber.v("getAuthTokenLabel - we don't support multiple auth tokens")
        return null
    }

    @Throws(NetworkErrorException::class)
    override fun hasFeatures(response: AccountAuthenticatorResponse, account: Account, features: Array<String>): Bundle {
        Timber.v("hasFeatures - we don't support any features")
        return Bundle().apply {
            putBoolean(AccountManager.KEY_BOOLEAN_RESULT, false)
        }
    }

    @Throws(NetworkErrorException::class)
    override fun updateCredentials(response: AccountAuthenticatorResponse, account: Account, authTokenType: String, options: Bundle): Bundle? {
        Timber.v("updateCredentials is not supported. If it was we would ask the user for their password.")
        return null
    }

    private fun createAuthTokenBundle(account: Account, authToken: String?): Bundle {
        return Bundle().apply {
            putString(AccountManager.KEY_ACCOUNT_NAME, account.name)
            putString(AccountManager.KEY_ACCOUNT_TYPE, ACCOUNT_TYPE)
            putString(AccountManager.KEY_AUTHTOKEN, authToken)
        }
    }

    @Suppress("SameParameterValue")
    private fun isKeyExpired(am: AccountManager, account: Account, key: String): Boolean {
        val expiration = am.getUserData(account, key).toLongOrNull()
        return expiration == null || expiration < System.currentTimeMillis()
    }

    private fun toDebugString(): String {
        val accountManager = AccountManager.get(context) ?: return ""
        val account = getAccount(accountManager) ?: return ""
        return """
            ACCOUNT
            Name:       ${account.name}
            Type:       ${account.type}
            Password:   ${accountManager.getPassword(account)}
            """.trimIndent()
    }

    companion object {
        const val ACCOUNT_TYPE = "com.boardgamegeek"
        const val AUTH_TOKEN_TYPE = "com.boardgamegeek"

        @Suppress("SpellCheckingInspection")
        const val KEY_AUTH_TOKEN_EXPIRY = "AUTHTOKEN_EXPIRY"

        /**
         * Gets the account associated with BoardGameGeek. Returns null if there is a problem getting the account.
         */
        fun getAccount(context: Context?): Account? {
            return context?.let { getAccount(AccountManager.get(it)) }
        }

        /**
         * Gets the account associated with BoardGameGeek. Returns null if there is a problem getting the account.
         */
        fun getAccount(accountManager: AccountManager): Account? {
            val accounts = accountManager.getAccountsByType(ACCOUNT_TYPE)
            return if (accounts.isEmpty()) {
                // likely the user has never signed in
                Timber.v("No account found for $ACCOUNT_TYPE")
                null
            } else if (accounts.size > 1) {
                Timber.w("Multiple accounts found for $ACCOUNT_TYPE")
                null
            } else {
                accounts.first()
            }
        }

        /**
         * Determines if the user is signed in.
         */
        fun isSignedIn(context: Context?) = getAccount(context) != null

        fun clearPassword(context: Context?) {
            val accountManager = AccountManager.get(context)
            getAccount(accountManager)?.let { account ->
                val authToken = accountManager.peekAuthToken(account, AUTH_TOKEN_TYPE)
                if (authToken != null) {
                    accountManager.invalidateAuthToken(AUTH_TOKEN_TYPE, authToken)
                } else {
                    accountManager.clearPassword(account)
                }
            }
        }

        fun isOldAuth(context: Context?): Boolean {
            val accountManager = AccountManager.get(context)
            val account = getAccount(accountManager)
            val data = accountManager?.getUserData(account, "PASSWORD_EXPIRY")
            return data != null
        }

        fun signOut(context: Context) {
            val accountManager = AccountManager.get(context)
            getAccount(accountManager)?.let { account ->
                removeAccountCompat(context, account, true)
            }
            FirebaseCrashlytics.getInstance().setUserId("")
            context.preferences()[AccountPreferences.KEY_USERNAME] = null
            context.preferences()[AccountPreferences.KEY_FULL_NAME] = null
            context.preferences()[AccountPreferences.KEY_AVATAR_URL] = null
        }

        fun removeAccounts(context: Context) {
            val accountManager = AccountManager.get(context)
            val accounts = accountManager.getAccountsByType(ACCOUNT_TYPE)
            for (account in accounts) {
                removeAccountCompat(context, account, false)
            }
        }

        private fun removeAccountCompat(context: Context, account: Account, postEvent: Boolean) {
            removeAccountWithActivity(context, account, postEvent)
        }

        private fun removeAccountWithActivity(context: Context, account: Account, postEvent: Boolean) {
            val accountManagerCallback = AccountManagerCallback<Bundle> { future ->
                if (future.isDone) {
                    try {
                        if (postEvent && future.result.getBoolean(AccountManager.KEY_BOOLEAN_RESULT)) {
                            context.preferences()[AccountPreferences.KEY_USERNAME] = null
                        }
                    } catch (e: OperationCanceledException) {
                        Timber.e(e, "removeAccount")
                    } catch (e: AuthenticatorException) {
                        Timber.e(e, "removeAccount")
                    } catch (e: IOException) {
                        Timber.e(e, "removeAccount")
                    }
                }
            }
            AccountManager.get(context).removeAccount(account, null, accountManagerCallback, null)
        }
    }
}
