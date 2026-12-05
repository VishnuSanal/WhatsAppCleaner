/*
 * Copyright (C) 2025 Vishnu Sanal T
 *
 * This file is part of WhatsAppCleaner.
 *
 * WhatsAppCleaner is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU General Public License for more details.
 *
 * You should have received a copy of the GNU General Public License
 * along with this program.  If not, see <http://www.gnu.org/licenses/>.
 */

package com.vishnu.whatsappcleaner.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.bumptech.glide.integration.compose.ExperimentalGlideComposeApi
import com.bumptech.glide.integration.compose.GlideImage
import com.bumptech.glide.integration.compose.placeholder
import com.vishnu.whatsappcleaner.R

@OptIn(ExperimentalGlideComposeApi::class)
@Composable
fun PermissionScreen(
    isAccessGranted: Boolean,
    homePath: String?,
    requestAccess: () -> Unit,
    chooseDirectory: () -> Unit
) {
    Scaffold(
        Modifier.background(MaterialTheme.colorScheme.background)
    ) { contentPadding ->
        Column(
            Modifier
                .padding(contentPadding)
                .verticalScroll(rememberScrollState())
        ) {
            Text(
                modifier = Modifier.padding(16.dp, 32.dp, 16.dp, 0.dp),
                text = "Welcome!",
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Start,
                color = MaterialTheme.colorScheme.onBackground,
            )

            Text(
                modifier = Modifier.padding(top = 16.dp, start = 16.dp, end = 16.dp, bottom = 0.dp),
                text = "Thanks for installing WhatsAppCleaner. Please follow this quick setup to get started.",
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Start,
                color = MaterialTheme.colorScheme.onBackground,
            )

            Text(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, start = 16.dp, end = 16.dp, bottom = 0.dp),
                text = "Please grant storage access so the app can find your WhatsApp media. This is the only permission the app needs.",
                textAlign = TextAlign.Justify,
                style = MaterialTheme.typography.bodyMedium,
            )

            OutlinedButton(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                enabled = !isAccessGranted,
                content = {
                    Text(
                        if (!isAccessGranted)
                            "Grant access"
                        else
                            "Access granted"
                    )
                },
                onClick = {
                    requestAccess()
                },
            )

            if (isAccessGranted) {
                Text(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 16.dp, start = 16.dp, end = 16.dp, bottom = 0.dp),
                    text = "Choose the directory where WhatsApp stores its media. Make sure it contains the Media directory as shown in the image below. " +
                        "The button points to default directory, feel free to switch to another one!",
                    textAlign = TextAlign.Justify,
                    style = MaterialTheme.typography.bodyMedium,
                )

                OutlinedButton(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    content = {
                        Text("Choose WhatsApp folder")
                    },
                    onClick = {
                        chooseDirectory()
                    },
                )

                if (homePath != null) {
                    Text(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                        text = "Using folder: $homePath",
                        style = MaterialTheme.typography.bodyMedium,
                        textAlign = TextAlign.Center,
                        color = MaterialTheme.colorScheme.primary,
                    )
                } else {
                    GlideImage(
                        modifier = Modifier
                            .padding(16.dp)
                            .align(Alignment.CenterHorizontally)
                            .fillMaxWidth(),
                        model = R.drawable.permission_hint,
                        contentScale = ContentScale.Inside,
                        loading = placeholder(R.drawable.image),
                        failure = placeholder(R.drawable.error),
                        contentDescription = "permission hint"
                    )
                }
            }
        }
    }
}
