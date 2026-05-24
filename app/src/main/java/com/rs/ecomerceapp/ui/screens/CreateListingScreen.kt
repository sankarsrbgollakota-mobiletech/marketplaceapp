package com.rs.ecomerceapp.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.dimensionResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.KeyboardType
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.rs.ecomerceapp.R
import com.rs.ecomerceapp.domain.model.Category
import com.rs.ecomerceapp.ui.viewmodels.CreateListingViewModel
import com.rs.ecomerceapp.util.ImageManager
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CreateListingScreen(
    onBack: () -> Unit,
    viewModel: CreateListingViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    var showCategoryDropdown by remember { mutableStateOf(false) }
    var showImageSourceDialog by remember { mutableStateOf(false) }

    // Camera temp URI (FileProvider)
    var cameraTempUri by remember { mutableStateOf<Uri?>(null) }

    // Navigate back on success
    LaunchedEffect(uiState.isSuccess) {
        if (uiState.isSuccess) onBack()
    }

    // ── Activity result launchers ─────────────────────────────────────────

    // Camera: TakePicture writes to the temp URI we supply
    val cameraLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.TakePicture()
    ) { success ->
        if (success) viewModel.onImageSelected(cameraTempUri)
    }

    // Photo picker (Android 13+ system picker, no permission needed)
    val photoPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickVisualMedia()
    ) { uri -> uri?.let { viewModel.onImageSelected(it) } }

    // Fallback: GET_CONTENT for older Android
    val legacyPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri -> uri?.let { viewModel.onImageSelected(it) } }

    // Camera permission
    val cameraPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            // Access ImageManager via Hilt EntryPoint to create temp URI
            val imageManager = EntryPointAccessors.fromApplication(
                context.applicationContext,
                ImageManagerEntryPoint::class.java
            ).imageManager()
            cameraTempUri = imageManager.createCameraTempUri()
            cameraLauncher.launch(cameraTempUri!!)
        }
    }

    // ── UI ────────────────────────────────────────────────────────────────

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.screen_create_title)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, stringResource(R.string.cd_back))
                    }
                }
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = dimensionResource(R.dimen.spacing_l), vertical = dimensionResource(R.dimen.spacing_s)),
            verticalArrangement = Arrangement.spacedBy(dimensionResource(R.dimen.spacing_m))
        ) {

            // ── Photo picker ──────────────────────────────────────────────
            ImagePickerSection(
                thumbnailPath = uiState.thumbnailPath,
                isProcessing = uiState.isProcessingImage,
                onPickImage = { showImageSourceDialog = true },
                onClearImage = viewModel::clearImage
            )

            OutlinedTextField(
                value = uiState.title, onValueChange = viewModel::onTitleChange,
                label = { Text(stringResource(R.string.label_title)) }, singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = uiState.description, onValueChange = viewModel::onDescriptionChange,
                label = { Text(stringResource(R.string.label_description)) }, minLines = 3, maxLines = 5,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = uiState.priceText, onValueChange = viewModel::onPriceChange,
                label = { Text(stringResource(R.string.label_price)) }, singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                isError = uiState.priceText.isNotBlank() && uiState.priceText.toDoubleOrNull() == null,
                supportingText = {
                    if (uiState.priceText.isNotBlank() && uiState.priceText.toDoubleOrNull() == null)
                        Text(stringResource(R.string.msg_invalid_number))
                },
                modifier = Modifier.fillMaxWidth()
            )

            // Category dropdown
            ExposedDropdownMenuBox(
                expanded = showCategoryDropdown,
                onExpandedChange = { showCategoryDropdown = it },
                modifier = Modifier.fillMaxWidth()
            ) {
                OutlinedTextField(
                    value = uiState.category.displayName, onValueChange = {},
                    readOnly = true, label = { Text(stringResource(R.string.label_category)) },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(showCategoryDropdown) },
                    modifier = Modifier.menuAnchor(MenuAnchorType.PrimaryNotEditable).fillMaxWidth()
                )
                ExposedDropdownMenu(
                    expanded = showCategoryDropdown,
                    onDismissRequest = { showCategoryDropdown = false }
                ) {
                    Category.entries.forEach { cat ->
                        DropdownMenuItem(
                            text = { Text(cat.displayName) },
                            onClick = { viewModel.onCategoryChange(cat); showCategoryDropdown = false }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = uiState.sellerName, onValueChange = viewModel::onSellerNameChange,
                label = { Text(stringResource(R.string.label_your_name)) }, singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            OutlinedTextField(
                value = uiState.location, onValueChange = viewModel::onLocationChange,
                label = { Text(stringResource(R.string.label_location)) }, singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            uiState.errorMessage?.let {
                Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
            }

            Spacer(Modifier.height(dimensionResource(R.dimen.spacing_s)))

            Button(
                onClick = viewModel::submit,
                enabled = uiState.isValid && !uiState.isSubmitting && !uiState.isProcessingImage,
                modifier = Modifier.fillMaxWidth()
            ) {
                if (uiState.isSubmitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(dimensionResource(R.dimen.progress_size_small)),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = dimensionResource(R.dimen.stroke_width)
                    )
                } else {
                    Text(stringResource(R.string.btn_post_listing))
                }
            }
        }
    }

    // ── Image source chooser dialog ───────────────────────────────────────
    if (showImageSourceDialog) {
        AlertDialog(
            onDismissRequest = { showImageSourceDialog = false },
            title = { Text(stringResource(R.string.title_add_photo)) },
            text = {
                Column {
                    ListItem(
                        headlineContent = { Text(stringResource(R.string.action_take_photo)) },
                        leadingContent = { Icon(Icons.Default.CameraAlt, null) },
                        modifier = Modifier.clickable {
                            showImageSourceDialog = false
                            val hasPerm = ContextCompat.checkSelfPermission(
                                context, Manifest.permission.CAMERA
                            ) == PackageManager.PERMISSION_GRANTED

                            if (hasPerm) {
                                val imageManager = EntryPointAccessors.fromApplication(
                                    context.applicationContext,
                                    ImageManagerEntryPoint::class.java
                                ).imageManager()
                                cameraTempUri = imageManager.createCameraTempUri()
                                cameraLauncher.launch(cameraTempUri!!)
                            } else {
                                cameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                            }
                        }
                    )
                    ListItem(
                        headlineContent = { Text(stringResource(R.string.action_choose_gallery)) },
                        leadingContent = { Icon(Icons.Default.PhotoLibrary, null) },
                        modifier = Modifier.clickable {
                            showImageSourceDialog = false
                            photoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        }
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showImageSourceDialog = false }) { Text(stringResource(R.string.btn_cancel)) }
            }
        )
    }
}

@Composable
private fun ImagePickerSection(
    thumbnailPath: String?,
    isProcessing: Boolean,
    onPickImage: () -> Unit,
    onClearImage: () -> Unit
) {
    val shape = RoundedCornerShape(dimensionResource(R.dimen.corner_radius_m))

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(dimensionResource(R.dimen.image_picker_height))
            .clip(shape)
            .border(
                width = dimensionResource(R.dimen.border_width),
                color = MaterialTheme.colorScheme.outlineVariant,
                shape = shape
            )
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable(enabled = !isProcessing && thumbnailPath == null, onClick = onPickImage),
        contentAlignment = Alignment.Center
    ) {
        when {
            isProcessing -> {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CircularProgressIndicator(modifier = Modifier.size(dimensionResource(R.dimen.icon_xl)))
                    Spacer(Modifier.height(dimensionResource(R.dimen.spacing_s)))
                    Text(stringResource(R.string.msg_processing_image), style = MaterialTheme.typography.labelSmall)
                }
            }
            thumbnailPath != null -> {
                AsyncImage(
                    model = File(thumbnailPath),
                    contentDescription = stringResource(R.string.cd_selected_image),
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
                IconButton(
                    onClick = onClearImage,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(dimensionResource(R.dimen.spacing_xs))
                        .background(
                            MaterialTheme.colorScheme.surface.copy(alpha = 0.8f),
                            shape = RoundedCornerShape(50)
                        )
                ) {
                    Icon(Icons.Default.Close, stringResource(R.string.cd_remove_image), modifier = Modifier.size(dimensionResource(R.dimen.icon_m)))
                }
            }
            else -> {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        Icons.Default.AddAPhoto,
                        contentDescription = null,
                        modifier = Modifier.size(dimensionResource(R.dimen.icon_xxl)),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(dimensionResource(R.dimen.spacing_s)))
                    Text(
                        stringResource(R.string.msg_tap_add_photo),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

/** Hilt EntryPoint to get ImageManager in a non-injected context (Compose lambda). */
@EntryPoint
@InstallIn(SingletonComponent::class)
interface ImageManagerEntryPoint {
    fun imageManager(): ImageManager
}