@file:OptIn(ExperimentalCoroutinesApi::class)

package com.burhan.app.data.auth

import android.database.sqlite.SQLiteConstraintException
import android.util.Base64
import com.burhan.app.data.db.AuthProvider
import com.burhan.app.data.db.UserDao
import com.burhan.app.data.db.UserEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.withContext
import java.util.UUID

/**
 * Local (on-device) accounts. Each account has its own id; all per-account data is keyed by that id.
 * Cloud sync is NOT part of this phase.
 */
class AuthRepository(
    private val userDao: UserDao,
    private val session: SessionStore,
) {
    val currentUser: Flow<UserEntity?> = session.currentUserId.flatMapLatest { id ->
        if (id == null) flowOf(null) else userDao.observeById(id)
    }

    suspend fun register(name: String, email: String, password: String, confirm: String): AuthResult =
        withContext(Dispatchers.Default) {
            AuthValidator.validateRegistration(name, email, password, confirm)?.let {
                return@withContext AuthResult.Failure(it)
            }
            val normalized = AuthValidator.normalizeEmail(email)
            if (userDao.findByEmail(normalized) != null) {
                return@withContext AuthResult.Failure(AuthError.EmailTaken)
            }
            val salt = PasswordHasher.newSalt()
            val hash = PasswordHasher.hash(password.toCharArray(), salt)
            val user = UserEntity(
                id = UUID.randomUUID().toString(),
                email = normalized,
                displayName = name.trim(),
                passwordHash = encode(hash),
                passwordSalt = encode(salt),
                provider = AuthProvider.PASSWORD,
                googleSubject = null,
                createdAt = System.currentTimeMillis(),
            )
            try {
                userDao.insert(user)
            } catch (e: SQLiteConstraintException) {
                return@withContext AuthResult.Failure(AuthError.EmailTaken)
            }
            session.setCurrentUserId(user.id)
            AuthResult.Success(user)
        }

    suspend fun login(email: String, password: String): AuthResult = withContext(Dispatchers.Default) {
        AuthValidator.validateLogin(email, password)?.let {
            return@withContext AuthResult.Failure(it)
        }
        val user = userDao.findByEmail(AuthValidator.normalizeEmail(email))
            ?: return@withContext AuthResult.Failure(AuthError.WrongCredentials)
        val hash = user.passwordHash
        val salt = user.passwordSalt
        if (hash == null || salt == null) {
            return@withContext AuthResult.Failure(AuthError.UseGoogle)
        }
        val ok = PasswordHasher.verify(password.toCharArray(), decode(salt), decode(hash))
        if (!ok) return@withContext AuthResult.Failure(AuthError.WrongCredentials)
        session.setCurrentUserId(user.id)
        AuthResult.Success(user)
    }

    /**
     * The Google ID token is NOT verified on a server in this phase (there is no server yet), so a Google
     * account is only ever matched by its Google subject. If the e-mail already belongs to a password
     * account we refuse to merge, to avoid account takeover.
     */
    suspend fun signInWithGoogle(info: GoogleAccountInfo): AuthResult = withContext(Dispatchers.Default) {
        val existing = userDao.findByGoogleSubject(info.subject)
        if (existing != null) {
            session.setCurrentUserId(existing.id)
            return@withContext AuthResult.Success(existing)
        }
        val email = AuthValidator.normalizeEmail(info.email)
        if (userDao.findByEmail(email) != null) {
            return@withContext AuthResult.Failure(AuthError.GoogleEmailUsedByPassword)
        }
        val user = UserEntity(
            id = UUID.randomUUID().toString(),
            email = email,
            displayName = info.displayName.ifBlank { email.substringBefore('@') },
            passwordHash = null,
            passwordSalt = null,
            provider = AuthProvider.GOOGLE,
            googleSubject = info.subject,
            createdAt = System.currentTimeMillis(),
        )
        try {
            userDao.insert(user)
        } catch (e: SQLiteConstraintException) {
            return@withContext AuthResult.Failure(AuthError.GoogleEmailUsedByPassword)
        }
        session.setCurrentUserId(user.id)
        AuthResult.Success(user)
    }

    suspend fun logout() = session.clear()

    private fun encode(bytes: ByteArray): String = Base64.encodeToString(bytes, Base64.NO_WRAP)
    private fun decode(text: String): ByteArray = Base64.decode(text, Base64.NO_WRAP)
}
