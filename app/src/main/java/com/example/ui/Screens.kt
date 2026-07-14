package com.example.ui

import android.app.Application
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import android.widget.Toast

import com.example.data.ChatMessageEntity
import com.example.data.DocumentEntity
import com.example.data.TranscriptionEntity
import com.example.data.UserEntity
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainAppScreen(viewModel: FarahooshViewModel) {
    val context = LocalContext.current
    val currentScreen by viewModel.currentScreen.collectAsState()
    val user by viewModel.userState.collectAsState()
    val eventMessage by viewModel.eventMessage.collectAsState()
    val isProgressing by viewModel.transcriptionProgress.collectAsState()

    // Handle incoming notification/toast messages
    LaunchedEffect(eventMessage) {
        eventMessage?.let {
            Toast.makeText(context, it, Toast.LENGTH_LONG).show()
            viewModel.clearEventMessage()
        }
    }

    // Set layout direction to RTL for Persian app
    CompositionLocalProvider(
        LocalTextStyle provides MaterialTheme.typography.bodyLarge.copy(
            textDirection = TextDirection.Rtl
        )
    ) {
        Scaffold(
            topBar = {
                TopAppBar(
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.End,
                            modifier = Modifier.fillMaxWidth().padding(end = 8.dp)
                        ) {
                            Text(
                                text = "فـراهـوش",
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                                textAlign = TextAlign.Right
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = "لوگو فراهوش",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    },
                    navigationIcon = {
                        // User Profile summary button on Left
                        user?.let { u ->
                            Row(
                                modifier = Modifier
                                    .padding(start = 12.dp)
                                    .clip(RoundedCornerShape(20.dp))
                                    .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f))
                                    .clickable { viewModel.navigateTo(AppScreen.PROFILE) }
                                    .padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(24.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = u.name.firstOrNull()?.toString() ?: "U",
                                        color = Color.White,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(
                                    text = viewModel.getPlanNameFarsi(u.plan),
                                    fontSize = 11.sp,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(3.dp)
                    ),
                    modifier = Modifier.shadow(4.dp)
                )
            },
            bottomBar = {
                NavigationBar(
                    containerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(3.dp),
                    modifier = Modifier.testTag("app_navigation_bar")
                ) {
                    val tabs = listOf(
                        Triple(AppScreen.HOME, Icons.Rounded.Home, "خانه"),
                        Triple(AppScreen.TRANSCRIPTION, Icons.Rounded.Mic, "تبدیل صوت"),
                        Triple(AppScreen.DOC_EDITOR, Icons.Rounded.Description, "اسناد"),
                        Triple(AppScreen.CHAT, Icons.Rounded.Chat, "مینی چت AI"),
                        Triple(AppScreen.SUBSCRIPTION, Icons.Rounded.Star, "خرید اشتراک")
                    )

                    // Display Persian bottom navigation (RTL layout)
                    tabs.reversed().forEach { (screen, icon, title) ->
                        NavigationBarItem(
                            selected = currentScreen == screen,
                            onClick = {
                                if (screen == AppScreen.DOC_EDITOR && viewModel.currentDocument.value == null) {
                                    Toast.makeText(context, "لطفا ابتدا یک سند از منوی خانه باز کنید یا ایجاد کنید.", Toast.LENGTH_LONG).show()
                                } else {
                                    viewModel.navigateTo(screen)
                                }
                            },
                            icon = { Icon(imageVector = icon, contentDescription = title) },
                            label = { Text(text = title, fontSize = 11.sp, fontWeight = FontWeight.SemiBold) },
                            colors = NavigationBarItemDefaults.colors(
                                selectedIconColor = MaterialTheme.colorScheme.primary,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        )
                    }
                }
            }
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.background,
                                MaterialTheme.colorScheme.surfaceColorAtElevation(1.dp)
                            )
                        )
                    )
            ) {
                // Main Switchboard
                when (currentScreen) {
                    AppScreen.HOME -> HomeScreen(viewModel)
                    AppScreen.TRANSCRIPTION -> TranscriptionScreen(viewModel)
                    AppScreen.DOC_EDITOR -> DocumentEditorScreen(viewModel)
                    AppScreen.CHAT -> MiniChatScreen(viewModel)
                    AppScreen.SUBSCRIPTION -> SubscriptionScreen(viewModel)
                    AppScreen.PROFILE -> ProfileScreen(viewModel)
                }

                // Loading overlay for AI background tasks
                if (isProgressing) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.6f))
                            .clickable(enabled = false) {},
                        contentAlignment = Alignment.Center
                    ) {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.padding(24.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.height(16.dp))
                                Text(
                                    text = "فراهوش در حال پردازش اطلاعات با هوش مصنوعی...",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(4.dp))
                                Text(
                                    text = "این فرآیند ممکن است چند لحظه زمان ببرد.",
                                    fontSize = 12.sp,
                                    color = Color.Gray,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// --- HOME SCREEN ---
@Composable
fun HomeScreen(viewModel: FarahooshViewModel) {
    val documents by viewModel.documents.collectAsState()
    val transcriptions by viewModel.transcriptions.collectAsState()
    val user by viewModel.userState.collectAsState()
    var showCreateDialog by remember { mutableStateOf(false) }
    var newDocTitle by remember { mutableStateOf("") }
    var newDocType by remember { mutableStateOf("DOCX") } // DOCX, EXCEL, PPTX, PDF

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        horizontalAlignment = Alignment.End
    ) {
        // Welcome and Plan Status card
        item {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer
                ),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.End
                ) {
                    Text(
                        text = "خوش آمدید، ${user?.name ?: "کاربر گرامی"}",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = "طرح فعلی شما: ${viewModel.getPlanNameFarsi(user?.plan ?: "FREE")}",
                        fontSize = 13.sp,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                    )
                    
                    // Daily Counter progress
                    user?.let { u ->
                        val maxLimit = when (u.plan) {
                            "FREE" -> 3
                            "BRONZE" -> 25
                            "SILVER" -> 60
                            "GOLD" -> 150
                            "DIAMOND" -> 9999
                            else -> 3
                        }
                        
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = if (maxLimit > 1000) "نامحدود" else "$maxLimit / ${u.dailyAiCount}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = "اعتبار هوش مصنوعی روزانه:",
                                fontSize = 12.sp,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                            )
                        }
                        
                        val progress = if (maxLimit > 1000) 0f else (u.dailyAiCount.toFloat() / maxLimit).coerceIn(0f, 1f)
                        Spacer(modifier = Modifier.height(4.dp))
                        LinearProgressIndicator(
                            progress = { progress },
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.2f),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(CircleShape)
                        )

                        if (u.plan == "FREE" && u.dailyAiCount >= 3) {
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "⚠️ اعتبار رایگان شما تمام شده است. لطفا اشتراک بخرید.",
                                color = Color.Red,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // Quick Tools Buttons
        item {
            Text(
                text = "ابزارهای سریع فراهوش",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 12.dp, top = 8.dp)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                // Tool 1: AI Chat Button
                Card(
                    modifier = Modifier
                        .weight(1f)
                        .height(90.dp)
                        .clickable { viewModel.navigateTo(AppScreen.CHAT) },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(imageVector = Icons.Rounded.Chat, contentDescription = "چت هوشمند", tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("مینی چت AI", fontSize = 12.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                    }
                }
                
                // Tool 2: Transcription Button
                Card(
                    modifier = Modifier
                        .weight(1f)
                        .height(90.dp)
                        .clickable { viewModel.navigateTo(AppScreen.TRANSCRIPTION) },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(imageVector = Icons.Rounded.Mic, contentDescription = "تبدیل صوت و ویدئو", tint = MaterialTheme.colorScheme.primary)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("تبدیل صوت و ویدیو", fontSize = 11.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                    }
                }

                // Tool 3: New Document Button
                Card(
                    modifier = Modifier
                        .weight(1f)
                        .height(90.dp)
                        .clickable { showCreateDialog = true },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Icon(imageVector = Icons.Rounded.Add, contentDescription = "ایجاد سند جدید", tint = MaterialTheme.colorScheme.onSecondaryContainer)
                        Spacer(modifier = Modifier.height(4.dp))
                        Text("سند آفیس جدید", fontSize = 11.sp, fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                    }
                }
            }
        }

        // Saved Documents List Section
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = { showCreateDialog = true }) {
                    Text("+ سند جدید", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
                Text(
                    text = "اسناد آفیس و یادداشت‌ها (${documents.size})",
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        if (documents.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Icon(
                            imageVector = Icons.Rounded.FolderOpen,
                            contentDescription = "بدون سند",
                            modifier = Modifier.size(48.dp),
                            tint = Color.Gray
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("تاکنون هیچ سند یا فایلی ثبت نشده است.", fontSize = 12.sp, color = Color.Gray)
                        TextButton(onClick = { showCreateDialog = true }) {
                            Text("ایجاد اولین سند آفیس", fontSize = 12.sp)
                        }
                    }
                }
            }
        } else {
            items(documents) { doc ->
                DocumentRowItem(doc, onClick = { viewModel.selectDocument(doc) }, onDelete = { viewModel.deleteDocument(doc.id) })
            }
        }

        // AI Transcription History
        item {
            Text(
                text = "تاریخچه پیاده‌سازی‌های صوتی و ویدئویی",
                fontSize = 16.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 24.dp, bottom = 12.dp)
            )
        }

        if (transcriptions.isEmpty()) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 16.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("هیچ صوت یا ویدیویی هنوز تبدیل به متن نشده است.", fontSize = 11.sp, color = Color.Gray)
                }
            }
        } else {
            items(transcriptions) { t ->
                TranscriptionHistoryRowItem(t, onDelete = { viewModel.deleteTranscription(t.id) }, onOpenAsDoc = {
                    viewModel.createNewDocument(t.title, "DOCX")
                    viewModel.updateCurrentDocumentContent(t.text)
                })
            }
        }
    }

    // New Document Dialog
    if (showCreateDialog) {
        Dialog(onDismissRequest = { showCreateDialog = false }) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.padding(16.dp)
            ) {
                Column(
                    modifier = Modifier
                        .padding(16.dp)
                        .fillMaxWidth(),
                    horizontalAlignment = Alignment.End
                ) {
                    Text(
                        text = "ایجاد سند آفیس جدید",
                        fontWeight = FontWeight.Bold,
                        fontSize = 18.sp,
                        modifier = Modifier.padding(bottom = 12.dp)
                    )
                    
                    OutlinedTextField(
                        value = newDocTitle,
                        onValueChange = { newDocTitle = it },
                        label = { Text("نام یا عنوان سند") },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 16.dp),
                        singleLine = true
                    )

                    Text("قالب و پسوند فایل:", fontWeight = FontWeight.Bold, fontSize = 13.sp, modifier = Modifier.padding(bottom = 8.dp))
                    
                    // Formats selection
                    val formats = listOf(
                        "DOCX" to "سند متنی Word (.docx)",
                        "EXCEL" to "جدول اطلاعاتی Excel (.xlsx)",
                        "PPTX" to "ارائه چندرسانه‌ای Slide (.pptx)",
                        "PDF" to "فایل کتاب‌خوانی PDF (.pdf)"
                    )
                    
                    formats.forEach { (type, label) ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { newDocType = type }
                                .padding(vertical = 8.dp),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(label, fontSize = 13.sp, modifier = Modifier.padding(end = 12.dp))
                            RadioButton(selected = newDocType == type, onClick = { newDocType = type })
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        TextButton(onClick = { showCreateDialog = false }, modifier = Modifier.weight(1f)) {
                            Text("انصراف")
                        }
                        Button(
                            onClick = {
                                if (newDocTitle.trim().isEmpty()) {
                                    newDocTitle = "سند جدید فراهوش"
                                }
                                viewModel.createNewDocument(newDocTitle, newDocType)
                                showCreateDialog = false
                                newDocTitle = ""
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("ایجاد فایل")
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun DocumentRowItem(doc: DocumentEntity, onClick: () -> Unit, onDelete: () -> Unit) {
    val dateStr = SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.getDefault()).format(Date(doc.lastModified))
    
    val (icon, tint, typeLabel) = when (doc.type) {
        "EXCEL" -> Triple(Icons.Rounded.TableChart, Color(0xFF2E7D32), "اکسل")
        "PPTX" -> Triple(Icons.Rounded.Slideshow, Color(0xFFD84315), "پاورپوینت")
        "PDF" -> Triple(Icons.Rounded.PictureAsPdf, Color(0xFFC62828), "پی‌دی‌اف")
        else -> Triple(Icons.Rounded.Description, Color(0xFF1565C0), "ورد")
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceColorAtElevation(1.dp)),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(onClick = onDelete) {
                Icon(imageVector = Icons.Rounded.Delete, contentDescription = "حذف فایل", tint = Color.Gray)
            }
            
            Column(
                horizontalAlignment = Alignment.End,
                modifier = Modifier.weight(1f).padding(end = 12.dp)
            ) {
                Text(
                    text = doc.title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.sp,
                    maxLines = 1,
                    textAlign = TextAlign.Right
                )
                Spacer(modifier = Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = dateStr,
                        fontSize = 11.sp,
                        color = Color.Gray
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = typeLabel,
                        fontSize = 11.sp,
                        color = tint,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(tint.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(imageVector = icon, contentDescription = doc.type, tint = tint)
            }
        }
    }
}

@Composable
fun TranscriptionHistoryRowItem(t: TranscriptionEntity, onDelete: () -> Unit, onOpenAsDoc: () -> Unit) {
    val dateStr = SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.getDefault()).format(Date(t.timestamp))
    var expanded by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row {
                    IconButton(onClick = onDelete) {
                        Icon(imageVector = Icons.Rounded.Delete, contentDescription = "حذف", tint = Color.Gray, modifier = Modifier.size(20.dp))
                    }
                    IconButton(onClick = onOpenAsDoc) {
                        Icon(imageVector = Icons.Rounded.Edit, contentDescription = "ویرایش به صورت سند", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                    }
                }
                
                Column(horizontalAlignment = Alignment.End) {
                    Text(text = t.title, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Text(text = "$dateStr - ${if (t.type == "AUDIO") "فایل صوتی" else "فایل ویدئویی"}", fontSize = 10.sp, color = Color.Gray)
                }
            }
            
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = t.text,
                fontSize = 12.sp,
                maxLines = if (expanded) 20 else 2,
                color = Color.DarkGray,
                textAlign = TextAlign.Right,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded }
            )
            
            if (t.text.length > 100) {
                Text(
                    text = if (expanded) "بستن متن" else "نمایش متن کامل...",
                    fontSize = 11.sp,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .clickable { expanded = !expanded }
                        .padding(top = 4.dp)
                )
            }
        }
    }
}

// --- TRANSCRIPTION SCREEN ---
@Composable
fun TranscriptionScreen(viewModel: FarahooshViewModel) {
    val context = LocalContext.current
    val isRecording by viewModel.isRecording.collectAsState()
    val recordingDuration by viewModel.recordingDuration.collectAsState()
    val resultText by viewModel.transcriptionResult.collectAsState()
    
    var currentTab by remember { mutableStateOf("AUDIO") } // AUDIO, VIDEO
    
    // Video upload simulated inputs
    var simulatedVideoName by remember { mutableStateOf("lecture_math.mp4") }
    var simulatedVideoScript by remember { mutableStateOf("سلام به کلاس هندسه تحلیلی خوش آمدید. امروز قصد داریم قضیه فیثاغورس را با استفاده از هوش مصنوعی فراهوش مدل‌سازی کنیم و با فرمول‌های اکسل یکپارچه‌سازی کنیم.") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.End
    ) {
        Text(
            text = "تبدیل هوشمند صدا و ویدیو به متن",
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        // Select type tab
        TabRow(
            selectedTabIndex = if (currentTab == "AUDIO") 1 else 0,
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp)
                .clip(RoundedCornerShape(8.dp))
        ) {
            Tab(
                selected = currentTab == "VIDEO",
                onClick = { currentTab = "VIDEO" },
                text = { Text("تبدیل ویدیو", fontWeight = FontWeight.Bold) }
            )
            Tab(
                selected = currentTab == "AUDIO",
                onClick = { currentTab = "AUDIO" },
                text = { Text("ضبط و تبدیل صوت", fontWeight = FontWeight.Bold) }
            )
        }

        if (currentTab == "AUDIO") {
            // Audio recording and upload UI
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = if (isRecording) "درحال ضبط صدا از میکروفون..." else "برای ضبط صدا دکمه زیر را لمس کنید",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (isRecording) Color.Red else MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // Pulse record button
                    val infiniteTransition = rememberInfiniteTransition()
                    val buttonScale by infiniteTransition.animateFloat(
                        initialValue = 1f,
                        targetValue = if (isRecording) 1.15f else 1f,
                        animationSpec = infiniteRepeatable(
                            animation = tween(800, easing = LinearEasing),
                            repeatMode = RepeatMode.Reverse
                        )
                    )

                    Box(
                        modifier = Modifier
                            .scale(buttonScale)
                            .size(72.dp)
                            .clip(CircleShape)
                            .background(if (isRecording) Color.Red else MaterialTheme.colorScheme.primary)
                            .clickable {
                                if (isRecording) {
                                    viewModel.stopRecordingAndTranscribe()
                                } else {
                                    viewModel.startRecording()
                                }
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = if (isRecording) Icons.Rounded.Stop else Icons.Rounded.Mic,
                            contentDescription = "دکمه ضبط",
                            tint = Color.White,
                            modifier = Modifier.size(32.dp)
                        )
                    }

                    if (isRecording) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Text(
                            text = String.format("%02d:%02d ثانیه", recordingDuration / 60, recordingDuration % 60),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    // Simulated micro-scripts to test audio transcription immediately
                    Spacer(modifier = Modifier.height(16.dp))
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "یا از فایل‌های صوتی آماده زیر استفاده کنید:",
                        fontSize = 11.sp,
                        color = Color.Gray,
                        modifier = Modifier.align(Alignment.End)
                    )
                    
                    val samples = listOf(
                        "جلسه هفتگی توسعه محصول" to "در این جلسه در رابطه با رابط کاربری فراهوش صحبت شد. قرار است رنگ‌های سازمانی بنفش تیره و طلایی در طرح‌های VIP اعمال شود تا تفاوت بصری ایجاد گردد.",
                        "مصاحبه استخدامی برنامه نویس" to "من حدود ۵ سال تجربه کار در محیط اندروید و کاتلین را دارم و پروژه‌های متعددی را با دیتابیس‌های محلی نظیر Room و کیت‌های هوش مصنوعی بالا آورده‌ام."
                    )
                    
                    samples.forEach { (title, script) ->
                        OutlinedButton(
                            onClick = {
                                viewModel.stopRecordingAndTranscribe(script)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text("📁 $title", fontSize = 11.sp)
                        }
                    }
                }
            }
        } else {
            // Video File Transcription UI
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.End
                ) {
                    Text("نام فایل ویدیویی:", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    OutlinedTextField(
                        value = simulatedVideoName,
                        onValueChange = { simulatedVideoName = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        singleLine = true
                    )
                    
                    Spacer(modifier = Modifier.height(8.dp))
                    Text("متن شبیه‌سازی شده صوت ویدیو:", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    OutlinedTextField(
                        value = simulatedVideoScript,
                        onValueChange = { simulatedVideoScript = it },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(100.dp)
                            .padding(vertical = 4.dp),
                        maxLines = 4
                    )
                    
                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = {
                            viewModel.transcribeVideoFile(simulatedVideoName, simulatedVideoScript)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("پردازش و تبدیل ویدیو به متن با AI 🪄")
                    }
                }
            }
        }

        // Output Result Section
        if (resultText.isNotEmpty()) {
            Text(
                text = "متن پیاده‌سازی شده نهایی:",
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            
            OutlinedCard(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White)
            ) {
                Column(modifier = Modifier.padding(16.dp)) {
                    Text(
                        text = resultText,
                        fontSize = 13.sp,
                        textAlign = TextAlign.Right,
                        modifier = Modifier.fillMaxWidth()
                    )
                    
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        // Export PDF
                        Button(
                            onClick = {
                                val doc = DocumentEntity(title = "خروجی صوت فراهوش", type = "DOCX", content = resultText)
                                viewModel.exportDocumentToPdf(context, doc)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC62828)),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(imageVector = Icons.Rounded.PictureAsPdf, contentDescription = "PDF")
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("استخراج PDF", fontSize = 12.sp)
                        }

                        // Save as Word Doc
                        Button(
                            onClick = {
                                viewModel.createNewDocument("گزارش صوتی فراهوش", "DOCX")
                                viewModel.updateCurrentDocumentContent(resultText)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(imageVector = Icons.Rounded.Description, contentDescription = "Word")
                            Spacer(modifier = Modifier.width(4.dp))
                            Text("تبدیل به سند Word", fontSize = 11.sp)
                        }
                    }
                }
            }
        }
    }
}

// --- DOCUMENT EDITOR SCREEN ---
@Composable
fun DocumentEditorScreen(viewModel: FarahooshViewModel) {
    val context = LocalContext.current
    val user by viewModel.userState.collectAsState()
    val doc by viewModel.currentDocument.collectAsState()
    
    var showRenameDialog by remember { mutableStateOf(false) }
    var renameTitle by remember { mutableStateOf("") }
    
    var aiInstructionPrompt by remember { mutableStateOf("") }

    if (doc == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("هیچ سندی برای ویرایش انتخاب نشده است.", color = Color.Gray)
        }
        return
    }

    val currentDoc = doc!!

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.End
    ) {
        // Document Meta header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row {
                IconButton(onClick = {
                    renameTitle = currentDoc.title
                    showRenameDialog = true
                }) {
                    Icon(imageVector = Icons.Rounded.Edit, contentDescription = "تغییر نام فایل", tint = MaterialTheme.colorScheme.primary)
                }
                
                // PDF Export
                IconButton(onClick = {
                    viewModel.exportDocumentToPdf(context, currentDoc)
                }) {
                    Icon(imageVector = Icons.Rounded.PictureAsPdf, contentDescription = "خروجی پی‌دی‌اف", tint = Color(0xFFC62828))
                }
            }
            
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = currentDoc.title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    textAlign = TextAlign.Right
                )
                Text(
                    text = "نوع فایل: ${viewModel.getPlanNameFarsi(currentDoc.type)}",
                    fontSize = 11.sp,
                    color = Color.Gray
                )
            }
        }

        HorizontalDivider(modifier = Modifier.padding(bottom = 16.dp))

        // AI Editing Panel at the top
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp)
        ) {
            Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.End) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("ویرایش جادویی سند با هوش مصنوعی فراهوش", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(imageVector = Icons.Rounded.AutoAwesome, contentDescription = "AI", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                }
                
                Spacer(modifier = Modifier.height(8.dp))
                
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            if (aiInstructionPrompt.trim().isNotEmpty()) {
                                viewModel.applyAiToDocument(aiInstructionPrompt)
                                aiInstructionPrompt = ""
                            }
                        },
                        modifier = Modifier
                            .background(MaterialTheme.colorScheme.primary, CircleShape)
                            .size(36.dp)
                    ) {
                        Icon(imageVector = Icons.Rounded.Send, contentDescription = "ارسال به هوش مصنوعی", tint = Color.White, modifier = Modifier.size(18.dp))
                    }
                    
                    Spacer(modifier = Modifier.width(8.dp))
                    
                    OutlinedTextField(
                        value = aiInstructionPrompt,
                        onValueChange = { aiInstructionPrompt = it },
                        placeholder = { Text("مثلا: متن را خلاصه کن، جدول را مرتب کن، به زبان انگلیسی برگردان...", fontSize = 11.sp) },
                        modifier = Modifier.weight(1f),
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text)
                    )
                }
                
                // Quick preset templates
                Spacer(modifier = Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    val presets = when (currentDoc.type) {
                        "EXCEL" -> listOf("محاسبه جمع ستون سوم", "مرتب‌سازی الفبایی کالاها", "ایجاد ردیف جدید سود دهی")
                        "PPTX" -> listOf("اضافه کردن اسلاید چشم‌انداز", "خلاصه‌سازی تمام اسلایدها", "اصلاح لحن رسمی اسلاید")
                        else -> listOf("خلاصه‌سازی متن", "اصلاح غلط‌های املایی و نگارشی", "لحن متن را بسیار محترمانه کن")
                    }
                    
                    presets.forEach { preset ->
                        AssistChip(
                            onClick = { aiInstructionPrompt = preset },
                            label = { Text(preset, fontSize = 10.sp) }
                        )
                    }
                }
            }
        }

        // Dynamic Editor view depending on Type
        when (currentDoc.type) {
            "EXCEL" -> ExcelGridEditor(currentDoc, viewModel, user)
            "PPTX" -> PowerPointSlidesEditor(currentDoc, viewModel, user)
            "PDF" -> PdfViewerAnnotator(currentDoc, viewModel, user)
            else -> WordTextEditor(currentDoc, viewModel, user)
        }
    }

    // Rename Dialog
    if (showRenameDialog) {
        Dialog(onDismissRequest = { showRenameDialog = false }) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                modifier = Modifier.padding(16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp).fillMaxWidth(),
                    horizontalAlignment = Alignment.End
                ) {
                    Text("تغییر عنوان سند", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = renameTitle,
                        onValueChange = { renameTitle = it },
                        label = { Text("نام جدید فایل") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = { showRenameDialog = false }) { Text("انصراف") }
                        Button(onClick = {
                            if (renameTitle.trim().isNotEmpty()) {
                                viewModel.renameCurrentDocument(renameTitle)
                                showRenameDialog = false
                            }
                        }) { Text("تغییر نام") }
                    }
                }
            }
        }
    }
}

// --- SUB-EDITOR 1: WORD TEXT EDITOR (DOCX) ---
@Composable
fun WordTextEditor(doc: DocumentEntity, viewModel: FarahooshViewModel, user: UserEntity?) {
    var textContent by remember(doc.id) { mutableStateOf(doc.content) }

    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.End) {
        Text("محتوای سند متنی (Word):", fontWeight = FontWeight.Bold, fontSize = 12.sp, modifier = Modifier.padding(bottom = 4.dp))
        
        OutlinedTextField(
            value = textContent,
            onValueChange = {
                textContent = it
                viewModel.updateCurrentDocumentContent(it)
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(300.dp),
            textStyle = MaterialTheme.typography.bodyLarge.copy(textAlign = TextAlign.Right)
        )

        Spacer(modifier = Modifier.height(12.dp))
        
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Button(
                onClick = { viewModel.applyAiToDocument("لطفا کل متن بالا را بازنویسی حرفه‌ای کرده و خلاصه کاربردی در انتهای آن درج کن.") },
                modifier = Modifier.weight(1f)
            ) {
                Text("بهینه‌سازی کلی با AI ✨", fontSize = 11.sp)
            }
        }
    }
}

// --- SUB-EDITOR 2: EXCEL GRID EDITOR (EXCEL) ---
@Composable
fun ExcelGridEditor(doc: DocumentEntity, viewModel: FarahooshViewModel, user: UserEntity?) {
    val context = LocalContext.current
    // Content layout: row,col:value|row,col:value...

    var cellsMap by remember(doc.id) {
        mutableStateOf(
            doc.content.split("|").associate {
                val parts = it.split(":")
                val key = parts.getOrNull(0) ?: ""
                val value = parts.getOrNull(1) ?: ""
                key to value
            }.toMutableMap()
        )
    }

    var selectedCellKey by remember { mutableStateOf<String?>(null) }
    var cellEditValue by remember { mutableStateOf("") }
    var showCellDialog by remember { mutableStateOf(false) }

    val columns = listOf("الف", "ب", "ج", "د", "ه")

    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.End) {
        Text("جدول اطلاعاتی اکسل (۵ در ۵):", fontWeight = FontWeight.Bold, fontSize = 13.sp, modifier = Modifier.padding(bottom = 8.dp))
        
        // Render 5x5 grid
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, Color.Gray, RoundedCornerShape(8.dp))
                .clip(RoundedCornerShape(8.dp))
                .horizontalScroll(rememberScrollState())
        ) {
            // Header Row
            Row(modifier = Modifier.background(MaterialTheme.colorScheme.primaryContainer)) {
                Box(
                    modifier = Modifier
                        .size(width = 40.dp, height = 35.dp)
                        .border(0.5.dp, Color.LightGray),
                    contentAlignment = Alignment.Center
                ) {
                    Text("ردیف", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
                columns.forEach { col ->
                    Box(
                        modifier = Modifier
                            .size(width = 90.dp, height = 35.dp)
                            .border(0.5.dp, Color.LightGray),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(col, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Data Rows
            for (r in 0..4) {
                Row {
                    // Row Number index
                    Box(
                        modifier = Modifier
                            .size(width = 40.dp, height = 35.dp)
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .border(0.5.dp, Color.LightGray),
                        contentAlignment = Alignment.Center
                    ) {
                        Text((r + 1).toString(), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }

                    // Column Cells
                    for (c in 0..4) {
                        val cellKey = "$r,$c"
                        val cellValue = cellsMap[cellKey] ?: ""
                        
                        Box(
                            modifier = Modifier
                                .size(width = 90.dp, height = 35.dp)
                                .background(if (r == 0) MaterialTheme.colorScheme.surfaceColorAtElevation(1.dp) else Color.White)
                                .border(0.5.dp, Color.LightGray)
                                .clickable {
                                    selectedCellKey = cellKey
                                    cellEditValue = cellValue
                                    showCellDialog = true
                                },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = cellValue,
                                fontSize = 11.sp,
                                maxLines = 1,
                                textAlign = TextAlign.Center
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = "💡 بر روی هر خانه کلیک کنید تا مقدار یا فرمول محاسباتی آن را تغییر دهید.",
            fontSize = 11.sp,
            color = Color.Gray,
            textAlign = TextAlign.Right
        )

        // Cell edit dialog
        if (showCellDialog && selectedCellKey != null) {
            Dialog(onDismissRequest = { showCellDialog = false }) {
                Card(
                    shape = RoundedCornerShape(12.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    modifier = Modifier.padding(16.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(16.dp).fillMaxWidth(),
                        horizontalAlignment = Alignment.End
                    ) {
                        Text("ویرایش خانه اکسل", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedTextField(
                            value = cellEditValue,
                            onValueChange = { cellEditValue = it },
                            label = { Text("مقدار یا فرمول (مثلا: =SUM(C2*D2))") },
                            modifier = Modifier.fillMaxWidth()
                        )
                        
                        // Limit warning for Free plan if formulas are added
                        if (user?.plan == "FREE" && cellEditValue.startsWith("=")) {
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "🔒 قفل ابزار: فرمول‌های محاسباتی پیشرفته فقط در اشتراک برنز به بالا فعال است.",
                                color = Color.Red,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Spacer(modifier = Modifier.height(16.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            TextButton(onClick = { showCellDialog = false }) { Text("انصراف") }
                            Button(onClick = {
                                if (user?.plan == "FREE" && cellEditValue.startsWith("=")) {
                                    // Prevent advance formula
                                    viewModel.purchasePlan("FREE") // Keep free but notify
                                    Toast.makeText(context, "این قابلیت در طرح رایگان قفل است. لطفا طرح اشتراکی بخرید.", Toast.LENGTH_LONG).show()
                                } else {
                                    val key = selectedCellKey!!
                                    cellsMap[key] = cellEditValue
                                    
                                    // Re-serialize content to database
                                    val serialized = cellsMap.entries.joinToString("|") { "${it.key}:${it.value}" }
                                    viewModel.updateCurrentDocumentContent(serialized)
                                    showCellDialog = false
                                }
                            }) { Text("ذخیره") }
                        }
                    }
                }
            }
        }
    }
}

// --- SUB-EDITOR 3: POWERPOINT SLIDES EDITOR (PPTX) ---
@Composable
fun PowerPointSlidesEditor(doc: DocumentEntity, viewModel: FarahooshViewModel, user: UserEntity?) {
    val context = LocalContext.current
    // Content structure: Title1\nContent1---SLIDE---Title2\nContent2

    val slidesList = doc.content.split("---SLIDE---").toMutableList()
    var currentSlideIndex by remember { mutableIntStateOf(0) }
    
    // Safety check on slide boundaries
    if (currentSlideIndex >= slidesList.size) {
        currentSlideIndex = 0
    }
    
    val slideData = slidesList.getOrNull(currentSlideIndex) ?: "اسلاید اول\nمتن پیش فرض"
    val parts = slideData.split("\n", limit = 2)
    var slideTitle by remember(doc.id, currentSlideIndex) { mutableStateOf(parts.getOrNull(0) ?: "") }
    var slideBody by remember(doc.id, currentSlideIndex) { mutableStateOf(parts.getOrNull(1) ?: "") }

    var showPresentationMode by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.End) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = { showPresentationMode = true },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
            ) {
                Icon(imageVector = Icons.Rounded.PlayArrow, contentDescription = "نمایش اسلایدشو")
                Spacer(modifier = Modifier.width(4.dp))
                Text("اسلایدشو", fontSize = 12.sp)
            }
            Text("مدیریت اسلایدهای پاورپوینت:", fontWeight = FontWeight.Bold, fontSize = 13.sp)
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Left slide count / selection layout
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Main selected slide form on Right (70% width)
            Card(
                modifier = Modifier.weight(0.7f),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, Color.LightGray)
            ) {
                Column(modifier = Modifier.padding(12.dp), horizontalAlignment = Alignment.End) {
                    Text("عنوان اسلاید ${currentSlideIndex + 1}:", fontSize = 11.sp, color = Color.Gray)
                    OutlinedTextField(
                        value = slideTitle,
                        onValueChange = {
                            slideTitle = it
                            // Save update
                            slidesList[currentSlideIndex] = "$slideTitle\n$slideBody"
                            viewModel.updateCurrentDocumentContent(slidesList.joinToString("---SLIDE---"))
                        },
                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                        singleLine = true
                    )

                    Text("محتوای متنی اسلاید:", fontSize = 11.sp, color = Color.Gray)
                    OutlinedTextField(
                        value = slideBody,
                        onValueChange = {
                            slideBody = it
                            // Save update
                            slidesList[currentSlideIndex] = "$slideTitle\n$slideBody"
                            viewModel.updateCurrentDocumentContent(slidesList.joinToString("---SLIDE---"))
                        },
                        modifier = Modifier.fillMaxWidth().height(140.dp),
                        maxLines = 6
                    )
                }
            }

            // Slide Thumbnail List on Left (30% width)
            Column(
                modifier = Modifier
                    .weight(0.3f)
                    .height(260.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                slidesList.forEachIndexed { idx, slide ->
                    val isSelected = idx == currentSlideIndex
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(60.dp)
                            .clickable { currentSlideIndex = idx },
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                        ),
                        border = if (isSelected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null
                    ) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("اسلاید ${idx + 1}", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // Add slide button
                IconButton(
                    onClick = {
                        // Limit slide count in free tier to 1 slide
                        if (user?.plan == "FREE" && slidesList.size >= 1) {
                            Toast.makeText(context, "🔒 محدودیت طرح رایگان: برای ایجاد ارائه‌های چند اسلایدی لطفا اشتراک بخرید.", Toast.LENGTH_LONG).show()
                            viewModel.navigateTo(AppScreen.SUBSCRIPTION)
                        } else {
                            slidesList.add("عنوان اسلاید جدید\nمحتوای اسلاید جدید")
                            viewModel.updateCurrentDocumentContent(slidesList.joinToString("---SLIDE---"))
                            currentSlideIndex = slidesList.size - 1
                        }
                    },
                    modifier = Modifier
                        .background(MaterialTheme.colorScheme.primary, CircleShape)
                        .size(36.dp)
                ) {
                    Icon(imageVector = Icons.Rounded.Add, contentDescription = "افزودن اسلاید", tint = Color.White)
                }
            }
        }

        // Fullscreen Slide-Show Dialog
        if (showPresentationMode) {
            Dialog(onDismissRequest = { showPresentationMode = false }) {
                var slideshowIndex by remember { mutableIntStateOf(currentSlideIndex) }
                val currentShowSlide = slidesList.getOrNull(slideshowIndex) ?: "پایان اسلایدها"
                val showParts = currentShowSlide.split("\n", limit = 2)

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(300.dp)
                        .padding(16.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(24.dp),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "اسلاید ${slideshowIndex + 1} از ${slidesList.size}",
                            fontSize = 12.sp,
                            color = Color.White.copy(alpha = 0.7f)
                        )

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = showParts.getOrNull(0) ?: "بدون عنوان",
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = showParts.getOrNull(1) ?: "",
                                fontSize = 14.sp,
                                color = Color.White.copy(alpha = 0.9f),
                                textAlign = TextAlign.Center
                            )
                        }

                        // Navigation arrows RTL
                        Row(
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            TextButton(
                                onClick = {
                                    if (slideshowIndex > 0) slideshowIndex--
                                },
                                enabled = slideshowIndex > 0,
                                colors = ButtonDefaults.textButtonColors(contentColor = Color.White)
                            ) {
                                Text("◀ قبلی")
                            }

                            TextButton(
                                onClick = { showPresentationMode = false },
                                colors = ButtonDefaults.textButtonColors(contentColor = Color.White)
                            ) {
                                Text("خروج", fontWeight = FontWeight.Bold)
                            }

                            TextButton(
                                onClick = {
                                    if (slideshowIndex < slidesList.size - 1) slideshowIndex++
                                },
                                enabled = slideshowIndex < slidesList.size - 1,
                                colors = ButtonDefaults.textButtonColors(contentColor = Color.White)
                            ) {
                                Text("بعدی ▶")
                            }
                        }
                    }
                }
            }
        }
    }
}

// --- SUB-EDITOR 4: PDF READER & SIGNATURE ANNOTATOR (PDF) ---
@Composable
fun PdfViewerAnnotator(doc: DocumentEntity, viewModel: FarahooshViewModel, user: UserEntity?) {
    var annotationText by remember { mutableStateOf("") }
    var savedAnnotations by remember(doc.id) {
        mutableStateOf(
            if (doc.content.contains("|")) doc.content.split("|").toMutableList() else mutableListOf(doc.content)
        )
    }

    // Touch signature state
    val path = remember { Path() }
    var isSignatureDrawn by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.End) {
        Text("نمایشگر و ویرایشگر کتاب PDF:", fontWeight = FontWeight.Bold, fontSize = 13.sp)
        
        Spacer(modifier = Modifier.height(8.dp))

        // PDF Simulated paper canvas
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .border(1.dp, Color.Gray, RoundedCornerShape(8.dp)),
            colors = CardDefaults.cardColors(containerColor = Color(0xFFFAFAFA))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // PDF Content Text representation
                Text(
                    text = savedAnnotations.firstOrNull() ?: "",
                    fontSize = 14.sp,
                    textAlign = TextAlign.Center,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(bottom = 16.dp)
                )

                // Render annotation yellow stickers
                if (savedAnnotations.size > 1) {
                    Text("یادداشت‌های الصاق شده روی فایل PDF:", fontSize = 11.sp, color = Color.Gray, fontWeight = FontWeight.Bold)
                    savedAnnotations.drop(1).forEach { note ->
                        if (note.trim().isNotEmpty()) {
                            Card(
                                colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF59D)),
                                shape = RoundedCornerShape(4.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                border = BorderStroke(1.dp, Color(0xFFFBC02D))
                            ) {
                                Row(
                                    modifier = Modifier.padding(8.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    IconButton(
                                        onClick = {
                                            savedAnnotations.remove(note)
                                            viewModel.updateCurrentDocumentContent(savedAnnotations.joinToString("|"))
                                        },
                                        modifier = Modifier.size(16.dp)
                                    ) {
                                        Icon(imageVector = Icons.Rounded.Close, contentDescription = "حذف یادداشت", tint = Color.Red, modifier = Modifier.size(12.dp))
                                    }
                                    Text(text = "📌 $note", fontSize = 11.sp, color = Color.Black, textAlign = TextAlign.Right, modifier = Modifier.weight(1f))
                                }
                            }
                        }
                    }
                }

                // Digital Sign Draw Area
                Spacer(modifier = Modifier.height(16.dp))
                Text("محل امضای دیجیتال کاربر VIP فراهوش:", fontSize = 11.sp, color = Color.Gray, fontWeight = FontWeight.Bold)
                
                Canvas(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(100.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.White)
                        .border(1.dp, Color.LightGray)
                        .pointerInput(Unit) {
                            detectDragGestures(
                                onDragStart = { offset ->
                                    path.moveTo(offset.x, offset.y)
                                    isSignatureDrawn = true
                                },
                                onDrag = { change, dragAmount ->
                                    val current = change.position
                                    path.lineTo(current.x, current.y)
                                }
                            )
                        }
                ) {
                    drawPath(
                        path = path,
                        color = Color(0xFF1A237E),
                        style = Stroke(width = 4f, cap = StrokeCap.Round)
                    )
                }

                if (isSignatureDrawn) {
                    TextButton(onClick = {
                        path.reset()
                        isSignatureDrawn = false
                    }) {
                        Text("پاک کردن امضا 🧹", fontSize = 11.sp, color = Color.Red)
                    }
                }
            }
        }

        // Add sticky annotation form
        Spacer(modifier = Modifier.height(12.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Button(
                onClick = {
                    if (annotationText.trim().isNotEmpty()) {
                        savedAnnotations.add(annotationText)
                        viewModel.updateCurrentDocumentContent(savedAnnotations.joinToString("|"))
                        annotationText = ""
                    }
                },
                modifier = Modifier.height(48.dp)
            ) {
                Text("الصاق یادداشت")
            }
            Spacer(modifier = Modifier.width(8.dp))
            OutlinedTextField(
                value = annotationText,
                onValueChange = { annotationText = it },
                placeholder = { Text("درج کامنت یا یادداشت جدید روی PDF...", fontSize = 11.sp) },
                modifier = Modifier.weight(1f),
                singleLine = true
            )
        }
    }
}

// --- MINI AI CHAT SCREEN ---
@Composable
fun MiniChatScreen(viewModel: FarahooshViewModel) {
    val chatMessages by viewModel.chatMessages.collectAsState()
    var inputMessage by remember { mutableStateOf("") }
    val lazyListState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // Chat Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = { viewModel.clearChat() }) {
                Text("پاک کردن گفتگو 🧹", color = Color.Red, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
            Text("مینی چت هوش مصنوعی فراهوش", fontWeight = FontWeight.Bold, fontSize = 16.sp)
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Chat logs scroll area
        LazyColumn(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            reverseLayout = false
        ) {
            if (chatMessages.isEmpty()) {
                item {
                    Box(modifier = Modifier.fillParentMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(imageVector = Icons.Rounded.AutoAwesome, contentDescription = "بیکار", modifier = Modifier.size(64.dp), tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
                            Spacer(modifier = Modifier.height(12.dp))
                            Text("من دستیار فراهوش هستم! چطور می‌توانم کمکتان کنم؟", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            Text("قابلیت ایجاد و ویرایش اسناد اکسل و ورد را در چت دارم.", fontSize = 11.sp, color = Color.Gray)
                        }
                    }
                }
            } else {
                items(chatMessages) { msg ->
                    ChatBubbleItem(msg, onCreateDoc = { type, title, content ->
                        viewModel.createNewDocument(title, type)
                        viewModel.updateCurrentDocumentContent(content)
                    })
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Input send block
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = {
                    if (inputMessage.trim().isNotEmpty()) {
                        viewModel.sendChatMessage(inputMessage)
                        inputMessage = ""
                    }
                },
                modifier = Modifier
                    .background(MaterialTheme.colorScheme.primary, CircleShape)
                    .size(44.dp)
            ) {
                Icon(imageVector = Icons.Rounded.Send, contentDescription = "ارسال پیام", tint = Color.White)
            }

            Spacer(modifier = Modifier.width(8.dp))

            OutlinedTextField(
                value = inputMessage,
                onValueChange = { inputMessage = it },
                placeholder = { Text("سوال بپرسید یا درخواست ایجاد جدول/سند دهید...") },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(24.dp)
            )
        }
    }
}

@Composable
fun ChatBubbleItem(msg: ChatMessageEntity, onCreateDoc: (String, String, String) -> Unit) {
    val isUser = msg.role == "USER"
    val alignment = if (isUser) Alignment.End else Alignment.Start
    val containerColor = if (isUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
    val textColor = if (isUser) Color.White else MaterialTheme.colorScheme.onSurfaceVariant

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalAlignment = alignment
    ) {
        Card(
            shape = RoundedCornerShape(
                topStart = 16.dp,
                topEnd = 16.dp,
                bottomStart = if (isUser) 16.dp else 4.dp,
                bottomEnd = if (isUser) 4.dp else 16.dp
            ),
            colors = CardDefaults.cardColors(containerColor = containerColor),
            modifier = Modifier.widthIn(max = 280.dp)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                Text(
                    text = msg.message,
                    color = textColor,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Right,
                    modifier = Modifier.fillMaxWidth()
                )

                // If assistant responds with document-like generation, offer instant convert
                if (!isUser) {
                    val messageLower = msg.message.lowercase()
                    if (messageLower.contains("جدول") || messageLower.contains("تومان") || messageLower.contains("قیمت")) {
                        Spacer(modifier = Modifier.height(8.dp))
                        HorizontalDivider(color = textColor.copy(alpha = 0.2f))
                        TextButton(
                            onClick = {
                                onCreateDoc("EXCEL", "جدول ساخته شده هوشمند", "0,0:نام کالا|0,1:قیمت (تومان)|1,0:کالای فرضی|1,1:۵۰۰۰۰")
                            },
                            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.primary)
                        ) {
                            Text("📊 ایجاد جدول اکسل از این پاسخ", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    } else if (msg.message.length > 200) {
                        Spacer(modifier = Modifier.height(8.dp))
                        HorizontalDivider(color = textColor.copy(alpha = 0.2f))
                        TextButton(
                            onClick = {
                                onCreateDoc("DOCX", "سند ساخته شده هوشمند", msg.message)
                            },
                            colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.primary)
                        ) {
                            Text("📝 تبدیل مستقیم پاسخ به سند Word", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

// --- SUBSCRIPTION PLANS SHOP ---
@Composable
fun SubscriptionScreen(viewModel: FarahooshViewModel) {
    val user by viewModel.userState.collectAsState()

    val plans = listOf(
        Triple("BRONZE", "۱۰۰,۰۰۰ تومان", "طرح ۱ ماهه برنز (دسترسی پایه به ابزارها)"),
        Triple("SILVER", "۳۰۰,۰۰۰ تومان", "طرح ۳ ماهه نقره‌ای (دسترسی متوسط و سریع به اسناد)"),
        Triple("GOLD", "۶۰۰,۰۰۰ تومان", "طرح ۷ ماهه طلایی (دسترسی گسترده به هوش مصنوعی)"),
        Triple("DIAMOND", "۱,۱۰۰,۰۰۰ تومان", "طرح ۱ ساله الماسی (دسترسی نامحدود و بدون قفل)")
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.End
    ) {
        Text(
            text = "فروشگاه اشتراک و طرح‌های فراهوش",
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        Text(
            text = "با ارتقای حساب کاربری، محدودیت روزانه هوش مصنوعی را بردارید و ابزارهای ویرایشگر را فعال کنید.",
            fontSize = 12.sp,
            color = Color.Gray,
            modifier = Modifier.padding(bottom = 16.dp),
            textAlign = TextAlign.Right
        )

        plans.forEach { (planCode, price, desc) ->
            val isCurrent = user?.plan == planCode
            
            val (cardColor, border) = when (planCode) {
                "DIAMOND" -> Pair(MaterialTheme.colorScheme.primaryContainer, BorderStroke(2.dp, Color(0xFF00E676)))
                "GOLD" -> Pair(MaterialTheme.colorScheme.surface, BorderStroke(2.dp, Color(0xFFFFD700)))
                else -> Pair(MaterialTheme.colorScheme.surface, BorderStroke(1.dp, Color.LightGray))
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = cardColor),
                shape = RoundedCornerShape(12.dp),
                border = border,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.End
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = price,
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = viewModel.getPlanNameFarsi(planCode),
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp
                        )
                    }
                    
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = desc,
                        fontSize = 11.sp,
                        color = Color.DarkGray,
                        textAlign = TextAlign.Right
                    )

                    Spacer(modifier = Modifier.height(12.dp))
                    Button(
                        onClick = { viewModel.purchasePlan(planCode) },
                        enabled = !isCurrent,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (planCode == "DIAMOND") Color(0xFF00E676) else MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = if (isCurrent) "طرح فعال شما" else "خرید و فعال‌سازی آنلاین طرح",
                            fontWeight = FontWeight.Bold,
                            color = if (isCurrent) Color.Gray else Color.White
                        )
                    }
                }
            }
        }
    }
}

// --- PROFILE & REGISTRATION SCREEN ---
@Composable
fun ProfileScreen(viewModel: FarahooshViewModel) {
    val user by viewModel.userState.collectAsState()
    var emailInput by remember { mutableStateOf("") }
    var nameInput by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.End
    ) {
        Text(
            text = "پروفایل و مدیریت حساب کاربری",
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(bottom = 16.dp)
        )

        user?.let { u ->
            // Current profile state card
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 24.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), horizontalAlignment = Alignment.End) {
                    Text("نام شما: ${u.name}", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("جیمیل متصل: ${u.email}", fontSize = 12.sp, color = Color.Gray)
                    Spacer(modifier = Modifier.height(4.dp))
                    Text("طرح اشتراکی فعلی: ${viewModel.getPlanNameFarsi(u.plan)}", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = MaterialTheme.colorScheme.primary)
                    
                    if (u.email != "guest@farahoosh.ir") {
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(
                            onClick = { viewModel.logout() },
                            colors = ButtonDefaults.buttonColors(containerColor = Color.Red),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("خروج از حساب کاربری 🚪")
                        }
                    }
                }
            }
        }

        // Login / Register Form
        Text(
            text = "ثبت‌نام و ورود کاربران با جیمیل:",
            fontWeight = FontWeight.Bold,
            fontSize = 14.sp,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        
        OutlinedTextField(
            value = nameInput,
            onValueChange = { nameInput = it },
            label = { Text("نام و نام خانوادگی") },
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 12.dp),
            singleLine = true
        )

        OutlinedTextField(
            value = emailInput,
            onValueChange = { emailInput = it },
            label = { Text("آدرس جیمیل (Gmail)") },
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp),
            singleLine = true
        )

        Button(
            onClick = {
                viewModel.registerOrLogin(emailInput, nameInput)
                emailInput = ""
                nameInput = ""
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text("ثبت و ورود با جیمیل هوشمند 🚀")
        }
    }
}
