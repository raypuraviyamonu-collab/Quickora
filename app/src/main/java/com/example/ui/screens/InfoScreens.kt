package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.catalog.ToolCatalog
import com.example.domain.model.AppLanguage
import com.example.ui.components.QuickoraLogoMark
import com.example.ui.components.QuickoraTopBar
import com.example.ui.components.StatusPill

@Composable
fun LanguageSelectionScreen(
    selectedLanguage: AppLanguage,
    onSelectLanguage: (AppLanguage) -> Unit,
    onBack: () -> Unit,
) {
    Scaffold(
        topBar = {
            QuickoraTopBar(
                title = stringResource(R.string.language_title),
                onBack = onBack,
            )
        },
        containerColor = MaterialTheme.colorScheme.background,
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("language_screen"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary.copy(alpha = 0.25f)),
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Info,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(20.dp),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = stringResource(R.string.language_note),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                    }
                }
            }

            items(AppLanguage.entries, key = { it.code }) { language ->
                val isSelected = language == selectedLanguage
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("language_option_${language.code}")
                        .clickable { onSelectLanguage(language) },
                    shape = RoundedCornerShape(16.dp),
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                    } else {
                        MaterialTheme.colorScheme.surface
                    },
                    border = BorderStroke(
                        width = if (isSelected) 1.5.dp else 1.dp,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.outlineVariant
                        },
                    ),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = language.displayName,
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                text = language.nativeName,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (language == AppLanguage.ENGLISH) {
                            StatusPill(
                                text = "Default",
                                containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                        }
                        Icon(
                            imageVector = if (isSelected) {
                                Icons.Rounded.CheckCircle
                            } else {
                                Icons.Rounded.RadioButtonUnchecked
                            },
                            contentDescription = null,
                            tint = if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun HelpFeedbackScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val faqs = listOf(
        "Why do some tools show Phase 2–6 badges?" to
            "Phase 1 completes the Quickora foundation: branding, navigation, full catalog, search, favorites, history, themes, and settings. Working tool engines ship incrementally starting in Phase 2.",
        "Do I need an account to use Quickora?" to
            "No. Core calculators and offline utilities are designed to work in Guest Mode with zero forced sign-in.",
        "Are my files uploaded anywhere?" to
            "No files are uploaded in Phase 1. Local tools stay on device, and any future cloud AI feature will require your explicit tap and consent.",
        "Why can't Quickora clean other apps' caches?" to
            "Android restricts ordinary apps from accessing other apps' private caches. Quickora only clears its own cache or files inside folders you explicitly authorize.",
    )

    Scaffold(
        topBar = { QuickoraTopBar(title = "Help & Feedback", onBack = onBack) },
        containerColor = MaterialTheme.colorScheme.background,
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("help_screen"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(faqs) { (question, answer) ->
                TextSectionCard(title = question, body = answer)
            }
            item {
                Button(
                    onClick = {
                        val intent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, "Quickora Feedback (v1.0.0 Phase 1)")
                            putExtra(Intent.EXTRA_TEXT, "Feedback for Quickora:\n\n")
                        }
                        context.startActivity(Intent.createChooser(intent, "Send feedback via"))
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("send_feedback_button"),
                    shape = RoundedCornerShape(16.dp),
                ) {
                    Icon(Icons.Rounded.Email, contentDescription = null, modifier = Modifier.size(20.dp))
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Share Feedback")
                }
            }
        }
    }
}

@Composable
fun PrivacyPolicyScreen(onBack: () -> Unit) {
    Scaffold(
        topBar = { QuickoraTopBar(title = "Privacy Policy", onBack = onBack) },
        containerColor = MaterialTheme.colorScheme.background,
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("privacy_screen"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                TextSectionCard(
                    title = "1. Privacy-First Design",
                    body = "Quickora stores your theme, language, favorites, and recent tool titles locally on your device using Android DataStore. Quickora does not store sensitive document contents, passwords, or private files in history logs.",
                )
            }
            item {
                TextSectionCard(
                    title = "2. Local Processing & Permissions",
                    body = "Phase 1 requests no runtime permissions. In upcoming phases, file and media tools will rely on Android's Photo Picker and Storage Access Framework so you grant access only to items you explicitly select.",
                )
            }
            item {
                TextSectionCard(
                    title = "3. Optional Cloud & AI Disclosures",
                    body = "Future Firebase account sync (Phase 7) and Firebase AI Logic features (Phase 6) will only activate on explicit user action, with Firebase App Check protection and clear disclosure before sending any text or file.",
                )
            }
            item {
                TextSectionCard(
                    title = "4. Advertising & Subscriptions",
                    body = "Future AdMob placements and Quickora Pro subscriptions (Phase 8) will comply with Google Play Data Safety, user consent, and privacy regulations.",
                )
            }
        }
    }
}

@Composable
fun TermsScreen(onBack: () -> Unit) {
    Scaffold(
        topBar = { QuickoraTopBar(title = "Terms & Conditions", onBack = onBack) },
        containerColor = MaterialTheme.colorScheme.background,
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("terms_screen"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                TextSectionCard(
                    title = "Use of Quickora Utilities",
                    body = "Quickora is provided as a productivity and utility suite. Financial calculators (including GST, EMI, loan, and salary tools) provide estimates for convenience only; verify official figures with a qualified professional when required.",
                )
            }
            item {
                TextSectionCard(
                    title = "Authorized Document Access",
                    body = "Document unlocking, extraction, OCR, and conversion tools may only be used with files you own or are legally authorized to access.",
                )
            }
            item {
                TextSectionCard(
                    title = "Planned Features & Pricing",
                    body = "Features tagged with future phases (Phases 2–8) are part of the development roadmap. Proposed subscription prices shown in Quickora Pro are informational only until Google Play Billing is configured and verified.",
                )
            }
        }
    }
}

@Composable
fun PermissionsInfoScreen(onBack: () -> Unit) {
    Scaffold(
        topBar = { QuickoraTopBar(title = "App Permissions", onBack = onBack) },
        containerColor = MaterialTheme.colorScheme.background,
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("permissions_screen"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(28.dp),
                        )
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Least-Privilege Model",
                                style = MaterialTheme.typography.titleMedium,
                            )
                            Text(
                                text = "Phase 1 requests zero sensitive runtime permissions.",
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }
                }
            }
            item {
                TextSectionCard(
                    title = "Photos & Documents (No broad storage permission)",
                    body = "Future PDF, image, and file tools will use the zero-permission Android Photo Picker and Storage Access Framework (SAF).",
                )
            }
            item {
                TextSectionCard(
                    title = "Camera (Planned for Phase 3 & 5)",
                    body = "Requested only when you open Document Scanner, QR Code Scanner, or Barcode Scanner.",
                )
            }
            item {
                TextSectionCard(
                    title = "Internet (Planned for Phase 5–8)",
                    body = "Needed only for live currency rates, speed tests, optional AI tools, Firebase sync, and billing/ads.",
                )
            }
        }
    }
}

@Composable
fun AboutQuickoraScreen(onBack: () -> Unit) {
    val roadmap = listOf(
        "Phase 1" to "Foundation, Branding, Dashboard, Search, Favorites, History, Settings" to true,
        "Phase 2" to "Core Offline Calculators, Converters, Timers, Text Tools, Password Gen" to false,
        "Phase 3" to "PDF & Document Suite (Merge, Split, Compress, Scan, OCR)" to false,
        "Phase 4" to "Image & Photo Tools (Compress, Resize, Crop, Convert, Watermark)" to false,
        "Phase 5" to "File, Archive, QR/Barcode & Storage Assistant Utilities" to false,
        "Phase 6" to "AI Productivity & Advanced AI Studio (Firebase AI Logic)" to false,
        "Phase 7" to "Firebase Auth, Firestore Sync, App Check & AI Credits" to false,
        "Phase 8" to "AdMob Test/Live Ads & Quickora Pro Play Billing" to false,
        "Phase 9" to "Final QA, Security Review & Google Play Release Prep" to false,
    )

    Scaffold(
        topBar = { QuickoraTopBar(title = "About Quickora", onBack = onBack) },
        containerColor = MaterialTheme.colorScheme.background,
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .testTag("about_screen"),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        QuickoraLogoMark(size = 76.dp, cornerRadius = 20.dp)
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.headlineLarge,
                        )
                        Text(
                            text = stringResource(R.string.app_tagline),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.primary,
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = "${stringResource(R.string.app_version)} • ${ToolCatalog.allTools.size} planned tools",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Text(
                            text = "Development Roadmap",
                            style = MaterialTheme.typography.titleMedium,
                        )
                        roadmap.forEach { (pair, isDone) ->
                            val (phase, desc) = pair
                            Row(
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(
                                    imageVector = if (isDone) {
                                        Icons.Rounded.CheckCircle
                                    } else {
                                        Icons.Rounded.RadioButtonUnchecked
                                    },
                                    contentDescription = null,
                                    tint = if (isDone) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    modifier = Modifier
                                        .padding(top = 2.dp)
                                        .size(18.dp),
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (isDone) "$phase • Complete" else phase,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = if (isDone) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        },
                                    )
                                    Text(
                                        text = desc,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TextSectionCard(
    title: String,
    body: String,
) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
