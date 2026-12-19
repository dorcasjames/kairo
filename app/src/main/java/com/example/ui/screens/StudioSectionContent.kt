package com.example.ui.screens

import android.annotation.SuppressLint
import android.content.Intent
import android.graphics.Bitmap
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Brush
import androidx.compose.material.icons.filled.Code
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.Web
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.ai.DesignAspectOption
import com.example.ai.DesignCategoryOption

enum class StudioMode(val label: String) {
    GRAPHICS("Graphic Design"),
    WEBSITE("Website Builder")
}

private val WEBSITE_THEMES = listOf(
    "Obsidian Dark Luxury",
    "Clean Minimalist Studio",
    "Warm Editorial Brand",
    "Vibrant Tech SaaS"
)

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun StudioSectionContent(
    initialPrompt: String,
    initialMode: StudioMode,
    generatedBitmap: Bitmap?,
    graphicLoading: Boolean,
    graphicError: String?,
    savedDesignMessage: String?,
    generatedWebsiteHtml: String?,
    websiteLoading: Boolean,
    websiteError: String?,
    onGenerateGraphic: (String, DesignCategoryOption, DesignAspectOption) -> Unit,
    onSaveGraphicToGallery: (Bitmap) -> Unit,
    onGenerateWebsite: (String, String) -> Unit,
    onVoiceCaptureStudio: (StudioMode) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var studioMode by rememberSaveable { mutableStateOf(initialMode) }
    var graphicPrompt by rememberSaveable(initialPrompt) { mutableStateOf(initialPrompt) }
    var selectedCategory by remember { mutableStateOf(DesignCategoryOption.LOGO) }
    var selectedAspect by remember { mutableStateOf(DesignAspectOption.SQUARE) }

    var websitePrompt by rememberSaveable(initialPrompt) { mutableStateOf(initialPrompt) }
    var selectedTheme by rememberSaveable { mutableStateOf(WEBSITE_THEMES.first()) }
    var showRawHtmlCode by rememberSaveable { mutableStateOf(false) }

    val exportHtmlLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/html")
    ) { uri ->
        val html = generatedWebsiteHtml ?: return@rememberLauncherForActivityResult
        if (uri != null) {
            runCatching {
                context.contentResolver.openOutputStream(uri)?.use { out ->
                    out.write(html.toByteArray(Charsets.UTF_8))
                }
            }
        }
    }

    LazyColumn(
        contentPadding = PaddingValues(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = modifier.fillMaxSize()
    ) {
        item {
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Verified,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                    Text(
                        text = stringResource(R.string.studio_no_watermark_badge),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onTertiaryContainer
                    )
                }
            }
        }

        item {
            SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                StudioMode.entries.forEachIndexed { idx, mode ->
                    SegmentedButton(
                        selected = studioMode == mode,
                        onClick = { studioMode = mode },
                        shape = SegmentedButtonDefaults.itemShape(idx, StudioMode.entries.size),
                        modifier = Modifier.testTag("studio_mode_${mode.name.lowercase()}")
                    ) {
                        Text(mode.label)
                    }
                }
            }
        }

        if (studioMode == StudioMode.GRAPHICS) {
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = graphicPrompt,
                        onValueChange = { graphicPrompt = it },
                        label = { Text("Describe graphic, logo, flyer, or banner") },
                        minLines = 2,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("studio_graphic_input")
                    )
                    IconButton(
                        onClick = { onVoiceCaptureStudio(StudioMode.GRAPHICS) },
                        modifier = Modifier.testTag("studio_graphic_voice_button")
                    ) {
                        Icon(Icons.Default.Mic, contentDescription = "Speak graphic design prompt")
                    }
                }
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(DesignCategoryOption.entries) { cat ->
                        FilterChip(
                            selected = selectedCategory == cat,
                            onClick = { selectedCategory = cat },
                            label = { Text(cat.label) }
                        )
                    }
                }
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(DesignAspectOption.entries) { ratio ->
                        FilterChip(
                            selected = selectedAspect == ratio,
                            onClick = { selectedAspect = ratio },
                            label = { Text(ratio.label) }
                        )
                    }
                }
            }

            item {
                Button(
                    onClick = {
                        if (graphicPrompt.isNotBlank()) {
                            onGenerateGraphic(graphicPrompt, selectedCategory, selectedAspect)
                        }
                    },
                    enabled = !graphicLoading && graphicPrompt.isNotBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("studio_generate_graphic_button")
                ) {
                    Icon(Icons.Default.Brush, contentDescription = null)
                    Spacer(Modifier.size(8.dp))
                    Text(if (graphicLoading) "Designing Without Watermark (30–60s)…" else "Create Watermark-Free Graphic")
                }
            }

            if (graphicLoading) {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(24.dp))
                            Text(
                                text = "Synthesizing high-resolution graphic asset with zero watermarks…",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            }

            graphicError?.let { err ->
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                        Text(
                            text = err,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            }

            savedDesignMessage?.let { msg ->
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)) {
                        Text(
                            text = msg,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            }

            generatedBitmap?.let { bmp ->
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Image(
                                bitmap = bmp.asImageBitmap(),
                                contentDescription = "Watermark-free generated graphic design",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(300.dp)
                                    .clip(RoundedCornerShape(14.dp))
                            )
                            Button(
                                onClick = { onSaveGraphicToGallery(bmp) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .testTag("studio_save_png_button")
                            ) {
                                Icon(Icons.Default.Download, contentDescription = null)
                                Spacer(Modifier.size(8.dp))
                                Text("Save Clean PNG (No Watermark)")
                            }
                        }
                    }
                }
            }
        } else {
            // Website Builder Mode
            item {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    OutlinedTextField(
                        value = websitePrompt,
                        onValueChange = { websitePrompt = it },
                        label = { Text("Describe website (e.g., Afro-fusion restaurant with menu & booking)") },
                        minLines = 2,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("studio_website_input")
                    )
                    IconButton(
                        onClick = { onVoiceCaptureStudio(StudioMode.WEBSITE) },
                        modifier = Modifier.testTag("studio_website_voice_button")
                    ) {
                        Icon(Icons.Default.Mic, contentDescription = "Speak website idea")
                    }
                }
            }

            item {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(WEBSITE_THEMES) { theme ->
                        FilterChip(
                            selected = selectedTheme == theme,
                            onClick = { selectedTheme = theme },
                            label = { Text(theme) }
                        )
                    }
                }
            }

            item {
                Button(
                    onClick = {
                        if (websitePrompt.isNotBlank()) {
                            onGenerateWebsite(websitePrompt, selectedTheme)
                        }
                    },
                    enabled = !websiteLoading && websitePrompt.isNotBlank(),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("studio_build_website_button")
                ) {
                    Icon(Icons.Default.Web, contentDescription = null)
                    Spacer(Modifier.size(8.dp))
                    Text(if (websiteLoading) "Building Clean Responsive Website…" else "Build Watermark-Free Website")
                }
            }

            if (websiteLoading) {
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            CircularProgressIndicator(modifier = Modifier.size(24.dp))
                            Text(
                                text = "Generating responsive HTML5/CSS/JS with zero watermark badges…",
                                style = MaterialTheme.typography.bodyMedium
                            )
                        }
                    }
                }
            }

            websiteError?.let { err ->
                item {
                    Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                        Text(
                            text = err,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
            }

            generatedWebsiteHtml?.takeIf { it.isNotBlank() }?.let { html ->
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Live Website Preview", style = MaterialTheme.typography.titleMedium)
                                FilledTonalButton(
                                    onClick = { showRawHtmlCode = !showRawHtmlCode },
                                    modifier = Modifier.height(48.dp)
                                ) {
                                    Icon(
                                        imageVector = if (showRawHtmlCode) Icons.Default.Web else Icons.Default.Code,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.size(6.dp))
                                    Text(if (showRawHtmlCode) "Preview" else "HTML")
                                }
                            }

                            if (showRawHtmlCode) {
                                Text(
                                    text = html.take(4500),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                AndroidView(
                                    factory = { ctx ->
                                        WebView(ctx).apply {
                                            webViewClient = WebViewClient()
                                            settings.javaScriptEnabled = true
                                            settings.domStorageEnabled = true
                                            settings.loadWithOverviewMode = true
                                            settings.useWideViewPort = true
                                        }
                                    },
                                    update = { webView ->
                                        webView.loadDataWithBaseURL(
                                            "https://localhost/",
                                            html,
                                            "text/html",
                                            "UTF-8",
                                            null
                                        )
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(360.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                )
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                Button(
                                    onClick = { exportHtmlLauncher.launch("index.html") },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                        .testTag("studio_export_html_button")
                                ) {
                                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.size(6.dp))
                                    Text("Export index.html")
                                }
                                OutlinedButton(
                                    onClick = {
                                        val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_SUBJECT, "Kairo Generated Website HTML")
                                            putExtra(Intent.EXTRA_TEXT, html)
                                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                        }
                                        context.startActivity(Intent.createChooser(shareIntent, "Share Website HTML"))
                                    },
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(48.dp)
                                ) {
                                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.size(6.dp))
                                    Text("Share HTML")
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
