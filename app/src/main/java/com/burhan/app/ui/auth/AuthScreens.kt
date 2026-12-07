package com.burhan.app.ui.auth

import androidx.annotation.StringRes
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.burhan.app.R
import com.burhan.app.data.auth.AuthError
import com.burhan.app.ui.app.AuthViewModel
import com.burhan.app.ui.components.BurhanLogo
import com.burhan.app.ui.components.BurhanMessage
import com.burhan.app.ui.components.BurhanPrimaryButton
import com.burhan.app.ui.components.BurhanScreenBackground
import com.burhan.app.ui.components.BurhanSecondaryButton
import com.burhan.app.ui.components.BurhanTextField
import com.burhan.app.ui.components.MessageType
import com.burhan.app.ui.theme.BurhanMotion
import com.burhan.app.util.findActivity

@StringRes
private fun AuthError.messageRes(): Int = when (this) {
    AuthError.NameEmpty -> R.string.err_name_empty
    AuthError.EmailInvalid -> R.string.err_email_invalid
    AuthError.PasswordEmpty -> R.string.err_password_empty
    AuthError.PasswordShort -> R.string.err_password_short
    AuthError.PasswordMismatch -> R.string.err_password_mismatch
    AuthError.EmailTaken -> R.string.err_email_taken
    AuthError.WrongCredentials -> R.string.err_wrong_credentials
    AuthError.UseGoogle -> R.string.err_use_google
    AuthError.GoogleEmailUsedByPassword -> R.string.err_google_email_password
    AuthError.GoogleNoAccount -> R.string.err_google_no_account
    AuthError.GoogleFailed -> R.string.err_google_failed
    AuthError.Unknown -> R.string.err_unknown
}

private const val ROUTE_LOGIN = "login"
private const val ROUTE_REGISTER = "register"

@Composable
fun AuthNavHost(factory: ViewModelProvider.Factory) {
    val nav = rememberNavController()
    NavHost(
        navController = nav,
        startDestination = ROUTE_LOGIN,
        enterTransition = { fadeIn(tween(BurhanMotion.Medium)) },
        exitTransition = { fadeOut(tween(BurhanMotion.Short)) },
        popEnterTransition = { fadeIn(tween(BurhanMotion.Medium)) },
        popExitTransition = { fadeOut(tween(BurhanMotion.Short)) },
    ) {
        composable(ROUTE_LOGIN) {
            LoginScreen(factory = factory, onGoRegister = { nav.navigate(ROUTE_REGISTER) })
        }
        composable(ROUTE_REGISTER) {
            RegisterScreen(factory = factory, onGoLogin = { nav.popBackStack() })
        }
    }
}

@Composable
private fun AuthScaffold(content: @Composable ColumnScope.() -> Unit) {
    BurhanScreenBackground {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 24.dp, vertical = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
            content = content,
        )
    }
}

@Composable
private fun AuthHeader(title: String, subtitle: String) {
    BurhanLogo(size = 150.dp)
    Text(
        text = title,
        style = MaterialTheme.typography.headlineLarge,
        color = MaterialTheme.colorScheme.onBackground,
        textAlign = TextAlign.Center,
    )
    Text(
        text = subtitle,
        style = MaterialTheme.typography.bodyLarge,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.Center,
    )
}

@Composable
private fun OrDivider() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        HorizontalDivider(modifier = Modifier.weight(1f))
        Text(stringResource(R.string.or_divider), style = MaterialTheme.typography.bodyMedium)
        HorizontalDivider(modifier = Modifier.weight(1f))
    }
}

@Composable
fun LoginScreen(factory: ViewModelProvider.Factory, onGoRegister: () -> Unit) {
    val vm: AuthViewModel = viewModel(factory = factory)
    val state by vm.state.collectAsStateWithLifecycle()
    var email by rememberSaveable { mutableStateOf("") }
    // Passwords are deliberately NOT saved in saved-instance-state.
    var password by remember { mutableStateOf("") }
    val focus = LocalFocusManager.current
    val context = LocalContext.current
    val submit = {
        focus.clearFocus()
        vm.login(email, password)
    }

    AuthScaffold {
        AuthHeader(stringResource(R.string.login_title), stringResource(R.string.login_subtitle))
        state.error?.let { BurhanMessage(stringResource(it.messageRes()), MessageType.Error) }
        BurhanTextField(
            value = email,
            onValueChange = { email = it; vm.clearError() },
            label = stringResource(R.string.field_email),
            leadingIcon = Icons.Filled.Email,
            keyboardType = KeyboardType.Email,
            imeAction = ImeAction.Next,
            onImeAction = { focus.moveFocus(FocusDirection.Down) },
        )
        BurhanTextField(
            value = password,
            onValueChange = { password = it; vm.clearError() },
            label = stringResource(R.string.field_password),
            leadingIcon = Icons.Filled.Lock,
            isPassword = true,
            imeAction = ImeAction.Done,
            onImeAction = { submit() },
        )
        BurhanPrimaryButton(
            text = stringResource(R.string.action_login),
            onClick = { submit() },
            loading = state.busy,
        )
        OrDivider()
        BurhanSecondaryButton(
            text = stringResource(R.string.action_google),
            onClick = { context.findActivity()?.let { vm.signInWithGoogle(it) } },
            enabled = vm.googleAvailable && !state.busy,
        )
        if (!vm.googleAvailable) {
            Text(
                text = stringResource(R.string.google_not_configured),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
        TextButton(onClick = onGoRegister) {
            Text(stringResource(R.string.action_go_register), style = MaterialTheme.typography.labelLarge)
        }
    }
}

@Composable
fun RegisterScreen(factory: ViewModelProvider.Factory, onGoLogin: () -> Unit) {
    val vm: AuthViewModel = viewModel(factory = factory)
    val state by vm.state.collectAsStateWithLifecycle()
    var name by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf("") }
    val focus = LocalFocusManager.current
    val submit = {
        focus.clearFocus()
        vm.register(name, email, password, confirm)
    }

    AuthScaffold {
        AuthHeader(stringResource(R.string.register_title), stringResource(R.string.register_subtitle))
        state.error?.let { BurhanMessage(stringResource(it.messageRes()), MessageType.Error) }
        BurhanTextField(
            value = name,
            onValueChange = { name = it; vm.clearError() },
            label = stringResource(R.string.field_name),
            leadingIcon = Icons.Filled.Person,
            onImeAction = { focus.moveFocus(FocusDirection.Down) },
        )
        BurhanTextField(
            value = email,
            onValueChange = { email = it; vm.clearError() },
            label = stringResource(R.string.field_email),
            leadingIcon = Icons.Filled.Email,
            keyboardType = KeyboardType.Email,
            onImeAction = { focus.moveFocus(FocusDirection.Down) },
        )
        BurhanTextField(
            value = password,
            onValueChange = { password = it; vm.clearError() },
            label = stringResource(R.string.field_password),
            leadingIcon = Icons.Filled.Lock,
            isPassword = true,
            supportingText = stringResource(R.string.password_hint),
            onImeAction = { focus.moveFocus(FocusDirection.Down) },
        )
        BurhanTextField(
            value = confirm,
            onValueChange = { confirm = it; vm.clearError() },
            label = stringResource(R.string.field_password_confirm),
            leadingIcon = Icons.Filled.Lock,
            isPassword = true,
            imeAction = ImeAction.Done,
            onImeAction = { submit() },
        )
        BurhanPrimaryButton(
            text = stringResource(R.string.action_register),
            onClick = { submit() },
            loading = state.busy,
        )
        TextButton(onClick = onGoLogin) {
            Text(stringResource(R.string.action_go_login), style = MaterialTheme.typography.labelLarge)
        }
    }
}
