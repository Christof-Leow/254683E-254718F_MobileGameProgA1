package com.nyp.scaffoldingapp.ui.pages

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
//import com.nyp.scaffoldingapp.CurvedBottomShape
import com.nyp.scaffoldingapp.R
import com.nyp.scaffoldingapp.ui.theme.ScaffoldingTheme
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import android.util.Patterns
import androidx.activity.compose.BackHandler
import androidx.compose.runtime.saveable.rememberSaveable


class RegisterScreen : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            ScaffoldingTheme {
                RegisterScreenContent(onRegistered = {}, onLoginClick = {})
            }
        }
    }
}

@Composable
fun RegisterScreenContent(
    onRegistered: () -> Unit,
    onLoginClick: () -> Unit,
    onBackClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    // rememberSaveable stores form data inside the saved state registry.
    // Unlike remember(), values survive configuration changes such as
    // screen rotation so users do not lose partially entered information.
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var confirmPassword by rememberSaveable { mutableStateOf("") }

    // Uses Android's built-in email validation pattern to verify
    // that the entered text follows a valid email format.
    val emailError =
        email.isNotBlank() &&
                !Patterns.EMAIL_ADDRESS.matcher(email).matches()

    // Passwords must contain at least 8 characters before registration can proceed.
    val passwordError =
        password.isNotBlank() &&
                password.length < 8

    // Confirms that both password fields contain identical values.
    // Prevents users from accidentally registering with a mistyped password.
    val confirmPasswordError =
        confirmPassword.isNotBlank() &&
                password != confirmPassword

    // Combines all validation checks into a single flag.
    // Used to enable or disable the Sign Up button until every
    // registration requirement has been satisfied.
    val isFormValid =
        email.isNotBlank() &&
                password.isNotBlank() &&
                confirmPassword.isNotBlank() &&
                !emailError &&
                !passwordError &&
                !confirmPasswordError

    // BackHandler intercepts the Android system back button and
    // routes it through the same callback as the on-screen Back
    // button to maintain consistent navigation behaviour.
    BackHandler {
        onBackClick()
    }


    Column(
        modifier = modifier
            .fillMaxSize()
            // Uses the application's theme colours rather than hardcoded values,
            // allowing the screen to automatically adapt to light and dark mode.
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 24.dp)
    ) {

        Spacer(modifier = Modifier.height(44.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End
        ) {
            TextButton(
                onClick = onBackClick
            ) {
                Text(
                    text = "Back",
                    color = MaterialTheme.colorScheme.primary
                )
            }
        }

        Spacer(modifier = Modifier.height(72.dp))

        Text(
            text = "Create an account",
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onBackground
        )

        Spacer(modifier = Modifier.height(12.dp))

        Text(
            text = "Welcome friend, enter your details to get started.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        Spacer(modifier = Modifier.height(56.dp))

        Text(
            text = "Email Address",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onBackground
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Material text input for email entry.
        // KeyboardType.Email presents a more suitable mobile keyboard,
        // while isError integrates directly with the validation system.
        OutlinedTextField(
            value = email,
            onValueChange = { email = it },
            placeholder = {
                Text("Enter email")
            },
            singleLine = true,
            isError = emailError,
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Email
            ),
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp)
        )

        // Provide validation feedback so the user can
        // correct invalid email input before attempting registration.
        if (emailError) {
            Text(
                text = "Please enter a valid email address",
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Password",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onBackground
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Password entry field using PasswordVisualTransformation
        // to mask sensitive input while still supporting validation.
        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            placeholder = {
                Text("Enter password")
            },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            isError = passwordError,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp)
        )

        // Displays password requirements when the minimum length
        // validation rule has not been met.
        if (passwordError) {
            Text(
                text = "Password must be at least 8 characters",
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Confirm Password",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onBackground
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Confirmation field used to verify password consistency.
        // Validation is driven by confirmPasswordError to ensure
        // both password fields contain matching values.
        OutlinedTextField(
            value = confirmPassword,
            onValueChange = { confirmPassword = it },
            placeholder = {
                Text("Confirm password")
            },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            isError = confirmPasswordError,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp)
        )

        // Warns the user when the confirmation password does not
        // match the original password entry.
        if (confirmPasswordError) {
            Text(
                text = "Passwords do not match",
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        Spacer(modifier = Modifier.height(40.dp))

        // Registration submission button.
        // Remains disabled until all validation checks pass to
        // prevent invalid form submissions.
        Button(
            onClick = onRegistered,
            enabled = isFormValid,
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary
            )
        ) {
            Text(
                text = "Sign Up",
                fontWeight = FontWeight.Bold

            )
        }

        Spacer(modifier = Modifier.height(20.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center
        ) {

            Text(
                text = "Already have an account? ",
                color = MaterialTheme.colorScheme.onBackground
            )

            // Allows existing users to navigate back to the login screen
            // instead of creating a new account.
            Text(
                text = "Login",
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.clickable {
                    onLoginClick()
                }
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun RegisterScreenPreview() {
    ScaffoldingTheme {
        RegisterScreenContent(onRegistered = {}, onLoginClick = {})
    }
}
