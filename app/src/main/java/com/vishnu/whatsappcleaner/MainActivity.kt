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

package com.vishnu.whatsappcleaner

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Build.VERSION_CODES
import android.os.Bundle
import android.os.Environment
import android.provider.DocumentsContract
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.Modifier
import androidx.core.net.toUri
import androidx.lifecycle.ViewModelProvider
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.vishnu.whatsappcleaner.data.FileRepository
import com.vishnu.whatsappcleaner.data.Storage
import com.vishnu.whatsappcleaner.data.StoreData
import com.vishnu.whatsappcleaner.ui.AboutScreen
import com.vishnu.whatsappcleaner.ui.DetailsScreen
import com.vishnu.whatsappcleaner.ui.HomeScreen
import com.vishnu.whatsappcleaner.ui.PermissionScreen
import com.vishnu.whatsappcleaner.ui.theme.WhatsAppCleanerTheme
import kotlinx.coroutines.runBlocking
import java.io.File

class MainActivity : ComponentActivity() {

    private lateinit var viewModel: MainViewModel

    override fun onCreate(savedInstanceState: Bundle?) {
        window.setBackgroundDrawableResource(android.R.color.transparent)
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // locates the WhatsApp folder the app should clean. picking a directory grants nothing by
        // itself — storage access still comes from the
        // permission flows below, so a canceled or failed pick simply leaves the folder unset.
        val chooseDirectoryLauncher =
            registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
                val treeUri = result.data?.data
                if (result.resultCode == RESULT_OK && treeUri != null) {
                    when {
                        // Only the external-storage provider hands out path-based document ids,
                        // so a tree from any other provider (e.g. a file manager's) can't be
                        // resolved to a File for the direct-File-API repository.
                        treeUri.authority != Constants.EXTERNAL_STORAGE_AUTHORITY -> Toast.makeText(
                            this@MainActivity,
                            "Please select the WhatsApp directory from your device storage...",
                            Toast.LENGTH_SHORT
                        ).show()

                        else -> {
                            val path = treeUriToPath(treeUri)
                            if (path != null && File(path, "Media").isDirectory) {
                                viewModel.saveHomePath(path) { restartActivity() }
                            } else {
                                Toast.makeText(
                                    this@MainActivity,
                                    "Wrong directory selected, please select the WhatsApp directory...",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        }
                    }
                }
            }

        // API >= 30: All Files Access is granted from a system Settings screen.
        val manageStorageLauncher =
            registerForActivityResult(ActivityResultContracts.StartActivityForResult()) {
                if (Storage.isReady(this)) {
                    restartActivity()
                } else {
                    Toast.makeText(
                        this,
                        "Please grant All Files Access to continue...",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }

        // API <= 29: the direct File API needs read (listing) and write (deletion) storage access.
        val storagePermissionLauncher =
            registerForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { results ->
                if (results.values.all { it }) {
                    restartActivity()
                } else {
                    Toast.makeText(this, "Please grant storage access...", Toast.LENGTH_SHORT)
                        .show()
                }
            }

        // Picks the onboarding flow for the storage mode (see Storage.mode()).
        val requestAccess = {
            when (Storage.mode()) {
                Storage.Mode.FILE_MANAGE -> requestAllFilesAccess(manageStorageLauncher)
                Storage.Mode.FILE_LEGACY ->
                    storagePermissionLauncher.launch(
                        arrayOf(
                            android.Manifest.permission.READ_EXTERNAL_STORAGE,
                            android.Manifest.permission.WRITE_EXTERNAL_STORAGE
                        )
                    )
            }
        }

        // The picked WhatsApp directory is mandatory: it gates the start destination and every
        // disk walk, so it must be known before the first frame. DataStore is async-only but the
        // prefs file is tiny, so one blocking read at startup is fine (runBlocking exists for
        // exactly this).
        FileRepository.homePath = runBlocking {
            StoreData(applicationContext).get(Constants.WHATSAPP_HOME_PATH)
        }

        viewModel = ViewModelProvider(
            this,
            MainViewModelFactory(application)
        ).get(MainViewModel::class.java)

        setContent {
            WhatsAppCleanerTheme {
                val startDestination =
                    if (Storage.isReady(this) && FileRepository.homePath != null)
                        Constants.SCREEN_HOME
                    else
                        Constants.SCREEN_PERMISSION

                val navController = rememberNavController()

                NavHost(
                    modifier = Modifier.background(MaterialTheme.colorScheme.background),
                    navController = navController,
                    startDestination = startDestination
                ) {
                    composable(
                        route = Constants.SCREEN_PERMISSION,
                        enterTransition = {
                            slideIntoContainer(
                                AnimatedContentTransitionScope.SlideDirection.Right,
                                animationSpec = tween(durationMillis = 700)
                            ) + fadeIn(animationSpec = tween(durationMillis = 700))
                        },
                        exitTransition = {
                            slideOutOfContainer(
                                AnimatedContentTransitionScope.SlideDirection.Left,
                                animationSpec = tween(durationMillis = 700)
                            ) + fadeOut(animationSpec = tween(durationMillis = 700))
                        },
                        popEnterTransition = {
                            slideIntoContainer(
                                AnimatedContentTransitionScope.SlideDirection.Left,
                                animationSpec = tween(durationMillis = 700)
                            ) + fadeIn(animationSpec = tween(durationMillis = 700))
                        },
                        popExitTransition = {
                            slideOutOfContainer(
                                AnimatedContentTransitionScope.SlideDirection.Right,
                                animationSpec = tween(durationMillis = 700)
                            ) + fadeOut(animationSpec = tween(durationMillis = 700))
                        }
                    ) {
                        PermissionScreen(
                            isAccessGranted = Storage.isReady(this@MainActivity),
                            homePath = FileRepository.homePath,
                            requestAccess = requestAccess,
                            chooseDirectory = { launchDirectoryChooser(chooseDirectoryLauncher) },
                        )
                    }

                    composable(
                        route = Constants.SCREEN_HOME,
                        enterTransition = {
                            slideIntoContainer(
                                AnimatedContentTransitionScope.SlideDirection.Left,
                                animationSpec = tween(durationMillis = 700)
                            ) + fadeIn(animationSpec = tween(durationMillis = 700))
                        },
                        exitTransition = {
                            slideOutOfContainer(
                                AnimatedContentTransitionScope.SlideDirection.Left,
                                animationSpec = tween(durationMillis = 700)
                            ) + fadeOut(animationSpec = tween(durationMillis = 700))
                        },
                        popEnterTransition = {
                            slideIntoContainer(
                                AnimatedContentTransitionScope.SlideDirection.Right,
                                animationSpec = tween(durationMillis = 700)
                            ) + fadeIn(animationSpec = tween(durationMillis = 700))
                        },
                        popExitTransition = {
                            slideOutOfContainer(
                                AnimatedContentTransitionScope.SlideDirection.Right,
                                animationSpec = tween(durationMillis = 700)
                            ) + fadeOut(animationSpec = tween(durationMillis = 700))
                        }
                    ) {
                        HomeScreen(
                            navController = navController,
                            viewModel = viewModel,
                            chooseDirectory = { launchDirectoryChooser(chooseDirectoryLauncher) },
                        )
                    }

                    composable(
                        route = Constants.SCREEN_DETAILS,
                        enterTransition = {
                            slideIntoContainer(
                                AnimatedContentTransitionScope.SlideDirection.Left,
                                animationSpec = tween(durationMillis = 700)
                            ) + fadeIn(animationSpec = tween(durationMillis = 700))
                        },
                        exitTransition = {
                            slideOutOfContainer(
                                AnimatedContentTransitionScope.SlideDirection.Left,
                                animationSpec = tween(durationMillis = 700)
                            ) + fadeOut(animationSpec = tween(durationMillis = 700))
                        },
                        popEnterTransition = {
                            slideIntoContainer(
                                AnimatedContentTransitionScope.SlideDirection.Right,
                                animationSpec = tween(durationMillis = 700)
                            ) + fadeIn(animationSpec = tween(durationMillis = 700))
                        },
                        popExitTransition = {
                            slideOutOfContainer(
                                AnimatedContentTransitionScope.SlideDirection.Right,
                                animationSpec = tween(durationMillis = 700)
                            ) + fadeOut(animationSpec = tween(durationMillis = 700))
                        }
                    ) {
                        DetailsScreen(navController, viewModel)
                    }

                    composable(
                        route = Constants.SCREEN_ABOUT,
                        enterTransition = {
                            slideIntoContainer(
                                AnimatedContentTransitionScope.SlideDirection.Left,
                                animationSpec = tween(durationMillis = 700)
                            ) + fadeIn(animationSpec = tween(durationMillis = 700))
                        },
                        exitTransition = {
                            slideOutOfContainer(
                                AnimatedContentTransitionScope.SlideDirection.Left,
                                animationSpec = tween(durationMillis = 700)
                            ) + fadeOut(animationSpec = tween(durationMillis = 700))
                        },
                        popEnterTransition = {
                            slideIntoContainer(
                                AnimatedContentTransitionScope.SlideDirection.Right,
                                animationSpec = tween(durationMillis = 700)
                            ) + fadeIn(animationSpec = tween(durationMillis = 700))
                        },
                        popExitTransition = {
                            slideOutOfContainer(
                                AnimatedContentTransitionScope.SlideDirection.Right,
                                animationSpec = tween(durationMillis = 700)
                            ) + fadeOut(animationSpec = tween(durationMillis = 700))
                        }
                    ) {
                        AboutScreen(navController)
                    }
                }
            }
        }
    }

    /**
     * Decodes the picked tree Uri into the absolute path it denotes, mirroring how the
     * external-storage documents provider itself reconstructs raw paths (see its source,
     * ExternalStorageProvider.java in AOSP frameworks/base): its class doc states
     * "Documents ID format: {@code root:path/to/file}"; its isRestrictedPath() maps the
     * "primary" root (DocumentsContract.EXTERNAL_STORAGE_PRIMARY_EMULATED_ROOT_ID, i.e. the
     * primary shared storage whose user-visible root [Environment.getExternalStorageDirectory]
     * returns) to "/storage/emulated/<user-id>", and any other root id — a volume's fsUuid,
     * per its updateVolumes() — to "/storage/<volume-uuid>".
     *
     * That format is an implementation detail kept since the Lollipop era, not an SDK
     * contract — hence the File-API re-validation in the picker result handler above: if it
     * ever changes, picks fail loudly with "wrong directory" rather than silently persisting
     * a bogus folder.
     */
    private fun treeUriToPath(treeUri: Uri): String? {
        val docId = DocumentsContract.getTreeDocumentId(treeUri)
        val separator = docId.indexOf(':')
        if (separator <= 0) return null

        val volumeId = docId.substring(0, separator)
        val relativePath = docId.substring(separator + 1)

        val volumeRoot = if (volumeId == "primary")
            Environment.getExternalStorageDirectory().absolutePath
        else
            "/storage/$volumeId"

        return File(volumeRoot, relativePath).absolutePath
    }

    /** System directory-picker intent, pre-pointed at the scoped WhatsApp directory. */
    private fun chooseDirectoryIntent(): Intent = Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).apply {
        addFlags(
            Intent.FLAG_GRANT_READ_URI_PERMISSION or
                Intent.FLAG_GRANT_WRITE_URI_PERMISSION or
                Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION
        )
        if (Build.VERSION.SDK_INT >= VERSION_CODES.O)
            putExtra(
                DocumentsContract.EXTRA_INITIAL_URI,
                DocumentsContract.buildDocumentUri(
                    Constants.EXTERNAL_STORAGE_AUTHORITY,
                    "primary:Android/media/com.whatsapp/WhatsApp"
                )
            )
    }

    /**
     * Launches the system directory chooser. A ROM without a DocumentsUI has no handler for the
     * intent, and launch() would throw an otherwise-fatal ActivityNotFoundException — there is
     * no fallback screen, so it degrades to a toast (see [requestAllFilesAccess] for the same
     * defense on the permission flow).
     */
    private fun launchDirectoryChooser(
        launcher: androidx.activity.result.ActivityResultLauncher<Intent>
    ) {
        try {
            launcher.launch(chooseDirectoryIntent())
        } catch (e: Exception) {
            Toast.makeText(
                this,
                "Couldn't open the directory chooser...",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    /**
     * Opens the All Files Access settings screen for this app, falling back to the global list if
     * the per-app screen is unavailable on the device.
     */
    private fun requestAllFilesAccess(
        launcher: androidx.activity.result.ActivityResultLauncher<Intent>
    ) {
        try {
            launcher.launch(
                Intent(
                    Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION,
                    "package:$packageName".toUri()
                )
            )
        } catch (e: Exception) {
            launcher.launch(Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION))
        }
    }

    private fun restartActivity() {
        // terrible hack!
        val intent = intent
        finish()
        startActivity(intent)
    }
}
