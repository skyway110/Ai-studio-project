package com.example.ui.screens

import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.CloudDone
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.data.db.HafezPoetryCorpus
import com.example.data.db.SavedFortuneEntity
import com.example.data.firebase.launchInteractiveGoogleSignIn
import com.example.data.model.IntentionCategory
import com.example.share.FortuneCardGenerator
import com.example.ui.components.OrnamentalCard
import com.example.ui.components.PersianScreenHeader
import com.example.ui.theme.AntiqueGold
import com.example.ui.theme.MidnightNavy
import com.google.firebase.auth.FirebaseUser
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun MyFortunesScreen(
    fortunes: List<SavedFortuneEntity>,
    favoritePoemIds: Set<String>,
    currentUser: FirebaseUser?,
    cloudSyncStatus: String?,
    onOpenFortune: (SavedFortuneEntity) -> Unit,
    onToggleFavoriteFortune: (SavedFortuneEntity) -> Unit,
    onUpdateNote: (SavedFortuneEntity, String) -> Unit,
    onDeleteFortune: (String) -> Unit,
    onOpenPoem: (String) -> Unit,
    onAuthChanged: () -> Unit,
    onShowMessage: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember { CredentialManager.create(context) }

    var selectedTab by remember { mutableIntStateOf(0) }
    var search by remember { mutableStateOf("") }
    var editingFortune by remember { mutableStateOf<SavedFortuneEntity?>(null) }
    var editingNote by remember { mutableStateOf("") }
    var isSigningIn by remember { mutableStateOf(false) }

    val dateFormatter = remember { SimpleDateFormat("yyyy/MM/dd • HH:mm", Locale.getDefault()) }

    val visibleFortunes = remember(fortunes, selectedTab, search) {
        val base = when (selectedTab) {
            1 -> fortunes.filter { it.favorite }
            else -> fortunes
        }
        val q = search.trim()
        if (q.isEmpty()) base
        else base.filter { f ->
            val poem = HafezPoetryCorpus.findById(f.poemId)
            poem?.title?.contains(q, true) == true ||
                f.note.contains(q, true) ||
                f.mainMessage.contains(q, true)
        }
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        PersianScreenHeader(title = "فال‌های من", onBack = onBack)

        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp)
                .padding(horizontal = 16.dp)
        ) {
            // Optional Cloud Sync Card (guests never forced to sign in)
            OrnamentalCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(
                        imageVector = if (currentUser != null) Icons.Filled.CloudDone else Icons.Filled.CloudUpload,
                        contentDescription = null,
                        tint = if (currentUser != null) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.primary
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (currentUser != null) "همگام‌سازی ابری فعال" else "ذخیره‌سازی محلی مهمان (همگام‌سازی اختیاری)",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (currentUser != null) {
                                currentUser.email ?: cloudSyncStatus ?: "متصل به حساب گوگل"
                            } else {
                                "بدون ورود نیز همه فال‌ها ذخیره می‌شوند. برای همگام‌سازی بین دستگاه‌ها می‌توانید با گوگل وارد شوید."
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    if (currentUser == null) {
                        Button(
                            onClick = {
                                isSigningIn = true
                                launchInteractiveGoogleSignIn(
                                    context = context,
                                    credentialManager = credentialManager,
                                    scope = scope,
                                    onAuthSuccess = {
                                        isSigningIn = false
                                        onAuthChanged()
                                        onShowMessage("ورود با گوگل انجام شد؛ همگام‌سازی فعال است.")
                                    },
                                    onAuthError = { msg ->
                                        isSigningIn = false
                                        onShowMessage(msg)
                                    },
                                    onAuthCancelled = { isSigningIn = false }
                                )
                            },
                            enabled = !isSigningIn,
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = AntiqueGold,
                                contentColor = MidnightNavy
                            ),
                            modifier = Modifier.testTag("google_sign_in_button")
                        ) {
                            if (isSigningIn) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    color = MidnightNavy,
                                    strokeWidth = 2.dp
                                )
                            } else {
                                Text("ورود")
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            TabRow(selectedTabIndex = selectedTab) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("تاریخچه") })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("نشان‌شده‌ها") })
                Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("غزل‌های من") })
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (selectedTab != 2) {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text("جستجو در فال‌های ذخیره‌شده...") },
                    leadingIcon = { Icon(Icons.Filled.Search, contentDescription = null) },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("my_fortunes_search")
                )
                Spacer(modifier = Modifier.height(10.dp))

                if (visibleFortunes.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 40.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = if (selectedTab == 1) "هنوز فالی را نشان‌دار نکرده‌اید."
                            else "هنوز فالی در تاریخچه شما ثبت نشده است.",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(visibleFortunes, key = { it.id }) { fortune ->
                            val poem = HafezPoetryCorpus.findById(fortune.poemId)
                            val intention = IntentionCategory.fromId(fortune.intentionCategoryId)
                            OrnamentalCard(
                                modifier = Modifier.clickable { onOpenFortune(fortune) }
                            ) {
                                Column {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "غزل ${poem?.ghazalNumber ?: "?"} • ${intention.labelFa}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(
                                            text = dateFormatter.format(Date(fortune.createdAtMillis)),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = poem?.title ?: fortune.poemId,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = fortune.mainMessage,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (fortune.note.isNotBlank()) {
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = "یادداشت: ${fortune.note}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.secondary,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End
                                    ) {
                                        IconButton(onClick = { onToggleFavoriteFortune(fortune) }) {
                                            Icon(
                                                imageVector = if (fortune.favorite) Icons.Filled.Bookmark else Icons.Filled.BookmarkBorder,
                                                contentDescription = "نشان‌کردن فال",
                                                tint = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                        IconButton(onClick = {
                                            editingFortune = fortune
                                            editingNote = fortune.note
                                        }) {
                                            Icon(
                                                imageVector = Icons.Filled.EditNote,
                                                contentDescription = "ویرایش یادداشت",
                                                tint = MaterialTheme.colorScheme.secondary
                                            )
                                        }
                                        IconButton(onClick = {
                                            val text = "${poem?.title.orEmpty()}\n${poem?.fullPlainText.orEmpty()}\n\nپیام حافظ: ${fortune.mainMessage}"
                                            FortuneCardGenerator.sharePlainText(context, "فال حافظ", text)
                                        }) {
                                            Icon(
                                                imageVector = Icons.Filled.Share,
                                                contentDescription = "اشتراک‌گذاری متن",
                                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        IconButton(onClick = { onDeleteFortune(fortune.id) }) {
                                            Icon(
                                                imageVector = Icons.Filled.Delete,
                                                contentDescription = "حذف فال",
                                                tint = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                val favPoems = HafezPoetryCorpus.poems.filter { it.id in favoritePoemIds }
                if (favPoems.isEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 40.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "هنوز غزلی را به علاقه‌مندی‌ها نیفزوده‌اید.",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(favPoems, key = { it.id }) { poem ->
                            OrnamentalCard(modifier = Modifier.clickable { onOpenPoem(poem.id) }) {
                                Column {
                                    Text(
                                        text = "غزل ${poem.ghazalNumber}",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = poem.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        text = poem.curatedMessage,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    editingFortune?.let { target ->
        AlertDialog(
            onDismissRequest = { editingFortune = null },
            title = { Text("ویرایش یادداشت شخصی") },
            text = {
                OutlinedTextField(
                    value = editingNote,
                    onValueChange = { editingNote = it },
                    label = { Text("یادداشت") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    onUpdateNote(target, editingNote)
                    editingFortune = null
                }) { Text("ذخیره") }
            },
            dismissButton = {
                TextButton(onClick = { editingFortune = null }) { Text("انصراف") }
            }
        )
    }
}
