package com.example.ui

import android.app.Application
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.AnnotatedString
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
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import android.widget.Toast
import kotlinx.coroutines.delay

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
    val selectedPlanForPayment by viewModel.selectedPlanForPayment.collectAsState()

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

                // Subscription Payment Gateway Fullscreen Slider
                selectedPlanForPayment?.let { planCode ->
                    PaymentGatewayScreen(
                        planCode = planCode,
                        viewModel = viewModel,
                        onDismiss = { viewModel.selectPlanForPayment(null) }
                    )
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
    
    // Formatting simulator states
    var isBold by remember { mutableStateOf(false) }
    var isItalic by remember { mutableStateOf(false) }
    var isUnderline by remember { mutableStateOf(false) }
    var textAlignment by remember { mutableStateOf(TextAlign.Right) }
    var fontSizeVal by remember { mutableFloatStateOf(14f) }
    var stylePreset by remember { mutableStateOf("عادی (Normal)") }

    val wordCount = textContent.split(Regex("\\s+")).filter { it.isNotEmpty() }.size
    val charCount = textContent.length

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFFF3F4F6), RoundedCornerShape(12.dp))
            .border(1.dp, Color.LightGray, RoundedCornerShape(12.dp))
            .padding(8.dp),
        horizontalAlignment = Alignment.End
    ) {
        // --- WORD RIBBON BAR ---
        Card(
            colors = CardDefaults.cardColors(containerColor = Color.White),
            shape = RoundedCornerShape(8.dp),
            border = BorderStroke(1.dp, Color.LightGray),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp)
        ) {
            Column(modifier = Modifier.padding(6.dp)) {
                // Top controls line
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Save status
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .background(Color(0xFF4CAF50), CircleShape)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("ذخیره همزمان در ابری فراهوش", fontSize = 10.sp, color = Color.Gray)
                    }

                    // Office Word Logo badge
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("ویرایشگر Word فراهوش", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = Color(0xFF1565C0))
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.Rounded.Description,
                            contentDescription = "Word Logo",
                            tint = Color(0xFF1565C0),
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = Color.LightGray.copy(alpha = 0.5f))

                // Bottom Ribbon Buttons Line
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.Start),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Quick presets dropdown simulation
                    AssistChip(
                        onClick = {
                            stylePreset = when (stylePreset) {
                                "عادی (Normal)" -> {
                                    fontSizeVal = 20f
                                    isBold = true
                                    "عنوان اصلی (Heading 1)"
                                }
                                "عنوان اصلی (Heading 1)" -> {
                                    fontSizeVal = 16f
                                    isBold = true
                                    "زیرعنوان (Heading 2)"
                                }
                                else -> {
                                    fontSizeVal = 14f
                                    isBold = false
                                    "عادی (Normal)"
                                }
                            }
                        },
                        label = { Text(stylePreset, fontSize = 10.sp) },
                        leadingIcon = { Icon(Icons.Rounded.Style, contentDescription = null, modifier = Modifier.size(12.dp)) }
                    )

                    VerticalDivider(modifier = Modifier.height(20.dp).padding(horizontal = 4.dp))

                    // Bold Toggle
                    IconToggleButton(
                        checked = isBold,
                        onCheckedChange = { isBold = it },
                        modifier = Modifier
                            .size(32.dp)
                            .background(if (isBold) Color(0xFFBBDEFB) else Color.Transparent, RoundedCornerShape(4.dp))
                    ) {
                        Text("B", fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, color = if (isBold) Color(0xFF0D47A1) else Color.Black)
                    }

                    // Italic Toggle
                    IconToggleButton(
                        checked = isItalic,
                        onCheckedChange = { isItalic = it },
                        modifier = Modifier
                            .size(32.dp)
                            .background(if (isItalic) Color(0xFFBBDEFB) else Color.Transparent, RoundedCornerShape(4.dp))
                    ) {
                        Text("I", fontStyle = FontStyle.Italic, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = if (isItalic) Color(0xFF0D47A1) else Color.Black)
                    }

                    // Underline Toggle
                    IconToggleButton(
                        checked = isUnderline,
                        onCheckedChange = { isUnderline = it },
                        modifier = Modifier
                            .size(32.dp)
                            .background(if (isUnderline) Color(0xFFBBDEFB) else Color.Transparent, RoundedCornerShape(4.dp))
                    ) {
                        Text("U", style = LocalTextStyle.current.copy(textDecoration = TextDecoration.Underline), fontWeight = FontWeight.Bold, fontSize = 14.sp, color = if (isUnderline) Color(0xFF0D47A1) else Color.Black)
                    }

                    VerticalDivider(modifier = Modifier.height(20.dp).padding(horizontal = 4.dp))

                    // Text Alignment buttons
                    IconButton(
                        onClick = { textAlignment = TextAlign.Right },
                        modifier = Modifier
                            .size(32.dp)
                            .background(if (textAlignment == TextAlign.Right) Color(0xFFBBDEFB) else Color.Transparent, RoundedCornerShape(4.dp))
                    ) {
                        Icon(Icons.Rounded.FormatAlignRight, contentDescription = "RTL", modifier = Modifier.size(14.dp))
                    }

                    IconButton(
                        onClick = { textAlignment = TextAlign.Center },
                        modifier = Modifier
                            .size(32.dp)
                            .background(if (textAlignment == TextAlign.Center) Color(0xFFBBDEFB) else Color.Transparent, RoundedCornerShape(4.dp))
                    ) {
                        Icon(Icons.Rounded.FormatAlignCenter, contentDescription = "Center", modifier = Modifier.size(14.dp))
                    }

                    IconButton(
                        onClick = { textAlignment = TextAlign.Left },
                        modifier = Modifier
                            .size(32.dp)
                            .background(if (textAlignment == TextAlign.Left) Color(0xFFBBDEFB) else Color.Transparent, RoundedCornerShape(4.dp))
                    ) {
                        Icon(Icons.Rounded.FormatAlignLeft, contentDescription = "LTR", modifier = Modifier.size(14.dp))
                    }

                    VerticalDivider(modifier = Modifier.height(20.dp).padding(horizontal = 4.dp))

                    // Font Size up/down
                    IconButton(onClick = { if (fontSizeVal > 8) fontSizeVal -= 1 }) {
                        Icon(Icons.Rounded.Remove, contentDescription = "کوچک‌تر", modifier = Modifier.size(14.dp))
                    }
                    Text("${fontSizeVal.toInt()}pt", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    IconButton(onClick = { if (fontSizeVal < 36) fontSizeVal += 1 }) {
                        Icon(Icons.Rounded.Add, contentDescription = "بزرگ‌تر", modifier = Modifier.size(14.dp))
                    }
                }
            }
        }

        // --- A4 PAPER SIMULATOR GRID WORKSPACE ---
        Card(
            colors = CardDefaults.cardColors(containerColor = Color.White),
            shape = RoundedCornerShape(4.dp),
            elevation = CardDefaults.cardElevation(defaultElevation = 3.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp) // Paper margin padding simulation
            ) {
                // Header page simulation line
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("سازمان اداری فراهوش (سند رسمی)", fontSize = 8.sp, color = Color.LightGray)
                    Text("پاییز ۱۴۰۵", fontSize = 8.sp, color = Color.LightGray)
                }

                HorizontalDivider(modifier = Modifier.padding(bottom = 16.dp), color = Color.LightGray.copy(alpha = 0.3f))

                // Editable simulated text container
                BasicTextField(
                    value = textContent,
                    onValueChange = {
                        textContent = it
                        viewModel.updateCurrentDocumentContent(it)
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(320.dp),
                    textStyle = TextStyle(
                        color = Color.Black,
                        fontSize = fontSizeVal.sp,
                        fontWeight = if (isBold) FontWeight.Bold else FontWeight.Normal,
                        fontStyle = if (isItalic) FontStyle.Italic else FontStyle.Normal,
                        textDecoration = if (isUnderline) TextDecoration.Underline else TextDecoration.None,
                        textAlign = textAlignment,
                        lineHeight = (fontSizeVal * 1.5).sp
                    )
                )

                Spacer(modifier = Modifier.height(16.dp))
                HorizontalDivider(color = Color.LightGray.copy(alpha = 0.3f))

                // Footer page simulation line
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("صفحه ۱ از ۱", fontSize = 8.sp, color = Color.LightGray)
                    Text("ویرایش شده توسط کاربر فراهوش VIP", fontSize = 8.sp, color = Color.LightGray)
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Document statistics status bar
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row {
                Text("کلمات: $wordCount", fontSize = 10.sp, color = Color.Gray)
                Spacer(modifier = Modifier.width(8.dp))
                Text("کاراکترها: $charCount", fontSize = 10.sp, color = Color.Gray)
            }
            Text("قالب: استاندارد اداری A4", fontSize = 10.sp, color = Color.Gray)
        }

        Spacer(modifier = Modifier.height(8.dp))
        
        Button(
            onClick = { viewModel.applyAiToDocument("لطفا کل متن بالا را بازنویسی حرفه‌ای کرده و خلاصه کاربردی در انتهای آن درج کن.") },
            modifier = Modifier.fillMaxWidth(),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1565C0))
        ) {
            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(modifier = Modifier.width(6.dp))
            Text("بهینه‌سازی کلی متن با دستیار هوشمند فراهوش ✨", fontSize = 11.sp, fontWeight = FontWeight.Bold)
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

    // --- CONFIG DESERIALIZATION ---
    val configParts = doc.content.split("---POWERPOINTCONFIG---")
    val slidesRaw = configParts.firstOrNull() ?: doc.content
    val configStr = configParts.getOrNull(1) ?: "theme=COSMIC"
    
    // Parse configs
    val configsMap = remember(configStr) {
        configStr.split(";").associate {
            val pair = it.split("=")
            (pair.getOrNull(0) ?: "") to (pair.getOrNull(1) ?: "")
        }.toMutableMap()
    }
    
    val activeThemeId = configsMap["theme"] ?: "COSMIC"
    val slidesList = slidesRaw.split("---SLIDE---").toMutableList()
    var currentSlideIndex by remember { mutableIntStateOf(0) }
    
    if (currentSlideIndex >= slidesList.size) {
        currentSlideIndex = 0
    }
    
    val slideData = slidesList.getOrNull(currentSlideIndex) ?: "اسلاید اول\nمتن اسلاید"
    val parts = slideData.split("\n", limit = 2)
    var slideTitle by remember(doc.id, currentSlideIndex) { mutableStateOf(parts.getOrNull(0) ?: "") }
    var slideBody by remember(doc.id, currentSlideIndex) { mutableStateOf(parts.getOrNull(1) ?: "") }
    
    val activeImageId = configsMap["image_$currentSlideIndex"] ?: "NONE"
    
    var showPresentationMode by remember { mutableStateOf(false) }

    // Helper to save PPT configurations
    fun savePPT(updatedSlides: List<String>, themeId: String, currentImageId: String) {
        configsMap["theme"] = themeId
        configsMap["image_$currentSlideIndex"] = currentImageId
        val slidesJoined = updatedSlides.joinToString("---SLIDE---")
        val configJoined = configsMap.map { "${it.key}=${it.value}" }.joinToString(";")
        viewModel.updateCurrentDocumentContent("$slidesJoined---POWERPOINTCONFIG---$configJoined")
    }

    // Themes definition
    val themes = listOf(
        Triple("COSMIC", "تکنولوژی تاریک 🌌", Brush.linearGradient(listOf(Color(0xFF311B92), Color(0xFF006064)))),
        Triple("NAVY", "رسمی سرمه‌ای 💼", Brush.linearGradient(listOf(Color(0xFF0D47A1), Color(0xFF1B5E20)))),
        Triple("SUNSET", "غروب خلاق 🌅", Brush.linearGradient(listOf(Color(0xFFB71C1C), Color(0xFF4A148C)))),
        Triple("EDITORIAL", "مینیمال کاغذی 📄", Brush.linearGradient(listOf(Color(0xFFF5F5DC), Color(0xFFE0D0C0))))
    )

    val activeTheme = themes.find { it.first == activeThemeId } ?: themes[0]
    val themeBgBrush = activeTheme.third
    val themeTitleColor = if (activeThemeId == "EDITORIAL") Color(0xFF33691E) else Color(0xFF00E5FF)
    val themeTextColor = if (activeThemeId == "EDITORIAL") Color(0xFF212121) else Color.White
    val themeSlideCardBg = if (activeThemeId == "EDITORIAL") Color(0xFFFAFAFA) else Color.Black.copy(alpha = 0.2f)

    // Illustrations definition
    val illustrations = listOf(
        Triple("NONE", "بدون تصویر ❌", Icons.Rounded.Close),
        Triple("ROCKET", "پرتاب استارتاپ 🚀", Icons.Rounded.RocketLaunch),
        Triple("CHART", "نمودار رشد 📊", Icons.Rounded.TrendingUp),
        Triple("DESIGN", "طراحی محصول 💻", Icons.Rounded.LaptopMac),
        Triple("TEAM", "همکاری تیمی 👥", Icons.Rounded.Handshake)
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFFECEFF1), RoundedCornerShape(12.dp))
            .border(1.dp, Color.LightGray, RoundedCornerShape(12.dp))
            .padding(10.dp),
        horizontalAlignment = Alignment.End
    ) {
        // --- PPT SIMULATOR RIBBON TOOLBAR ---
        Card(
            colors = CardDefaults.cardColors(containerColor = Color.White),
            border = BorderStroke(1.dp, Color.LightGray),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
        ) {
            Column(modifier = Modifier.padding(8.dp)) {
                // Top header controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = { showPresentationMode = true },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD84315)),
                        modifier = Modifier.height(32.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp)
                    ) {
                        Icon(Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("نمایش اسلایدشو زنده 📺", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("شبیه‌ساز PowerPoint فراهوش VIP", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = Color(0xFFD84315))
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(Icons.Rounded.Slideshow, contentDescription = null, tint = Color(0xFFD84315), modifier = Modifier.size(16.dp))
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp), color = Color.LightGray.copy(alpha = 0.5f))

                // Theme selection title
                Text("۱. تم سفارشی اسلایدها را انتخاب کنید:", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.Gray, modifier = Modifier.padding(bottom = 4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    themes.forEach { theme ->
                        val isSelected = theme.first == activeThemeId
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                savePPT(slidesList, theme.first, activeImageId)
                            },
                            label = { Text(theme.second, fontSize = 9.sp) }
                        )
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 6.dp), color = Color.LightGray.copy(alpha = 0.5f))

                // Image/Illustration selection title
                Text("۲. تصویر گرافیکی اسلاید را انتخاب کنید:", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.Gray, modifier = Modifier.padding(bottom = 4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    illustrations.forEach { ill ->
                        val isSelected = ill.first == activeImageId
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                savePPT(slidesList, activeThemeId, ill.first)
                            },
                            label = { Text(ill.second, fontSize = 9.sp) },
                            leadingIcon = { Icon(imageVector = ill.third, contentDescription = null, modifier = Modifier.size(11.dp)) }
                        )
                    }
                }
            }
        }

        // --- VISUAL SLIDE EDITOR SCREEN WORKSPACE (16:9 Widescreen aspect ratio mockup) ---
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .height(200.dp)
                .clip(RoundedCornerShape(8.dp)),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(themeBgBrush)
                    .padding(16.dp)
            ) {
                // Background watermarks for professional look
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(4.dp))
                )

                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Left Text Column (uses 60% weight if image is present)
                    Column(
                        modifier = Modifier
                            .weight(if (activeImageId != "NONE") 0.62f else 1.0f)
                            .padding(end = 8.dp),
                        horizontalAlignment = Alignment.End
                    ) {
                        Text(
                            text = if (slideTitle.isEmpty()) "اسلاید بدون عنوان" else slideTitle,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = themeTitleColor,
                            textAlign = TextAlign.Right,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = slideBody,
                            fontSize = 11.sp,
                            color = themeTextColor,
                            textAlign = TextAlign.Right,
                            modifier = Modifier.fillMaxWidth(),
                            maxLines = 6
                        )
                    }

                    // Right Graphic/Image column (rendered if image is selected)
                    if (activeImageId != "NONE") {
                        val illItem = illustrations.find { it.first == activeImageId } ?: illustrations[1]
                        Card(
                            colors = CardDefaults.cardColors(containerColor = themeSlideCardBg),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                            modifier = Modifier
                                .weight(0.38f)
                                .fillMaxHeight()
                                .padding(start = 8.dp)
                        ) {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(
                                        imageVector = illItem.third,
                                        contentDescription = "Slide Image Graphic",
                                        tint = themeTitleColor,
                                        modifier = Modifier.size(48.dp)
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = illItem.second.dropLast(2),
                                        color = themeTextColor.copy(alpha = 0.8f),
                                        fontSize = 9.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }

                // Overlay slide index indicator
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .background(Color.Black.copy(alpha = 0.4f), RoundedCornerShape(4.dp))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text("اسلاید ${currentSlideIndex + 1} از ${slidesList.size}", color = Color.White, fontSize = 8.sp)
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // --- CONTROL SPLIT LAYOUT: FORM EDIT & SLIDE THUMBNAIL LIST ---
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            // Main Slide Form Inputs (70% width)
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
                            slidesList[currentSlideIndex] = "$slideTitle\n$slideBody"
                            savePPT(slidesList, activeThemeId, activeImageId)
                        },
                        modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                        singleLine = true
                    )

                    Text("محتوای متنی اسلاید (پشتیبانی از بالت):", fontSize = 11.sp, color = Color.Gray)
                    OutlinedTextField(
                        value = slideBody,
                        onValueChange = {
                            slideBody = it
                            slidesList[currentSlideIndex] = "$slideTitle\n$slideBody"
                            savePPT(slidesList, activeThemeId, activeImageId)
                        },
                        modifier = Modifier.fillMaxWidth().height(110.dp),
                        maxLines = 5
                    )
                }
            }

            // Thumbnail vertical list (30% width)
            Column(
                modifier = Modifier
                    .weight(0.3f)
                    .height(210.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                slidesList.forEachIndexed { idx, slide ->
                    val isSelected = idx == currentSlideIndex
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .clickable { currentSlideIndex = idx },
                        colors = CardDefaults.cardColors(
                            containerColor = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                        ),
                        border = if (isSelected) BorderStroke(2.dp, MaterialTheme.colorScheme.primary) else null
                    ) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text("اسلاید ${idx + 1}", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // Add slide button
                IconButton(
                    onClick = {
                        if (user?.plan == "FREE" && slidesList.size >= 1) {
                            Toast.makeText(context, "🔒 محدودیت طرح رایگان: برای ایجاد ارائه‌های چند اسلایدی لطفا اشتراک بخرید.", Toast.LENGTH_LONG).show()
                            viewModel.navigateTo(AppScreen.SUBSCRIPTION)
                        } else {
                            slidesList.add("عنوان اسلاید جدید\nمحتوای اسلاید جدید")
                            savePPT(slidesList, activeThemeId, activeImageId)
                            currentSlideIndex = slidesList.size - 1
                        }
                    },
                    modifier = Modifier
                        .background(MaterialTheme.colorScheme.primary, CircleShape)
                        .size(32.dp)
                ) {
                    Icon(imageVector = Icons.Rounded.Add, contentDescription = "افزودن اسلاید", tint = Color.White, modifier = Modifier.size(16.dp))
                }
            }
        }

        // --- FULLSCREEN PRESENTATION SLIDE-SHOW DIALOG ---
        if (showPresentationMode) {
            Dialog(onDismissRequest = { showPresentationMode = false }) {
                var slideshowIndex by remember { mutableIntStateOf(currentSlideIndex) }
                val currentShowSlide = slidesList.getOrNull(slideshowIndex) ?: "پایان اسلایدها"
                val showParts = currentShowSlide.split("\n", limit = 2)
                val showTitle = showParts.getOrNull(0) ?: "بدون عنوان"
                val showBody = showParts.getOrNull(1) ?: ""
                
                val showSlideImageId = configsMap["image_$slideshowIndex"] ?: "NONE"

                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(340.dp)
                        .padding(8.dp),
                    shape = RoundedCornerShape(16.dp),
                    elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(themeBgBrush)
                            .padding(20.dp)
                    ) {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.SpaceBetween
                        ) {
                            // Slideshow Index Badge Header
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Box(
                                    modifier = Modifier
                                        .background(Color.Black.copy(alpha = 0.3f), RoundedCornerShape(4.dp))
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text("پخش زنده اسلاید ${slideshowIndex + 1} از ${slidesList.size}", color = Color.White, fontSize = 9.sp)
                                }
                                Text("نمایش ارائه فراهوش", color = Color.White.copy(alpha = 0.6f), fontSize = 10.sp)
                            }

                            // Slide Split Presentation Workspace
                            Row(
                                modifier = Modifier.weight(1f).padding(vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier
                                        .weight(if (showSlideImageId != "NONE") 0.65f else 1.0f)
                                        .padding(end = 8.dp),
                                    horizontalAlignment = Alignment.End
                                ) {
                                    Text(
                                        text = showTitle,
                                        fontSize = 22.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = themeTitleColor,
                                        textAlign = TextAlign.Right,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    Spacer(modifier = Modifier.height(10.dp))
                                    Text(
                                        text = showBody,
                                        fontSize = 13.sp,
                                        color = themeTextColor,
                                        textAlign = TextAlign.Right,
                                        modifier = Modifier.fillMaxWidth(),
                                        maxLines = 6
                                    )
                                }

                                if (showSlideImageId != "NONE") {
                                    val illItem = illustrations.find { it.first == showSlideImageId } ?: illustrations[1]
                                    Card(
                                        colors = CardDefaults.cardColors(containerColor = themeSlideCardBg),
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f)),
                                        modifier = Modifier
                                            .weight(0.35f)
                                            .fillMaxHeight()
                                    ) {
                                        Box(
                                            modifier = Modifier.fillMaxSize(),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = illItem.third,
                                                contentDescription = "Slideshow Graphic",
                                                tint = themeTitleColor,
                                                modifier = Modifier.size(54.dp)
                                            )
                                        }
                                    }
                                }
                            }

                            // Navigation arrows and close button RTL
                            Row(
                                horizontalArrangement = Arrangement.SpaceBetween,
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TextButton(
                                    onClick = { if (slideshowIndex > 0) slideshowIndex-- },
                                    enabled = slideshowIndex > 0,
                                    colors = ButtonDefaults.textButtonColors(contentColor = Color.White)
                                ) {
                                    Text("◀ قبلی", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                }

                                Button(
                                    onClick = { showPresentationMode = false },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color.Red),
                                    modifier = Modifier.height(32.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp)
                                ) {
                                    Text("خروج ❌", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                }

                                TextButton(
                                    onClick = { if (slideshowIndex < slidesList.size - 1) slideshowIndex++ },
                                    enabled = slideshowIndex < slidesList.size - 1,
                                    colors = ButtonDefaults.textButtonColors(contentColor = Color.White)
                                ) {
                                    Text("بعدی ▶", fontWeight = FontWeight.Bold, fontSize = 11.sp)
                                }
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
    val context = LocalContext.current
    var annotationText by remember { mutableStateOf("") }
    var savedAnnotations by remember(doc.id) {
        mutableStateOf(
            if (doc.content.contains("|")) doc.content.split("|").toMutableList() else mutableListOf(doc.content)
        )
    }

    // Acrobat simulator state
    var zoomPercent by remember { mutableIntStateOf(100) }
    var activeTool by remember { mutableStateOf("SELECT") } // SELECT, HIGHLIGHT, NOTE, SIGN
    var activePage by remember { mutableIntStateOf(1) } // Page 1 or 2
    
    // Signature path
    val path = remember { Path() }
    var isSignatureDrawn by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(Color(0xFFEFEFEF), RoundedCornerShape(12.dp))
            .border(1.dp, Color.LightGray, RoundedCornerShape(12.dp))
            .padding(10.dp),
        horizontalAlignment = Alignment.End
    ) {
        // --- ADOBE PDF SIMULATOR RIBBON ---
        Card(
            colors = CardDefaults.cardColors(containerColor = Color.White),
            border = BorderStroke(1.dp, Color.LightGray),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 8.dp)
        ) {
            Column(modifier = Modifier.padding(6.dp)) {
                // Top control status bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Zoom controller
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = { if (zoomPercent > 50) zoomPercent -= 10 },
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(Icons.Rounded.Remove, contentDescription = "Zoom Out", modifier = Modifier.size(14.dp))
                        }
                        Text("$zoomPercent%", fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 4.dp))
                        IconButton(
                            onClick = { if (zoomPercent < 200) zoomPercent += 10 },
                            modifier = Modifier.size(24.dp)
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Zoom In", modifier = Modifier.size(14.dp))
                        }
                    }

                    // Logo and mode
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("شبیه‌ساز Adobe PDF Reader", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = Color(0xFFC62828))
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(Icons.Rounded.PictureAsPdf, contentDescription = "Acrobat", tint = Color(0xFFC62828), modifier = Modifier.size(16.dp))
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = Color.LightGray.copy(alpha = 0.5f))

                // Toolbar Actions Line
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.Start),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Page toggle
                    AssistChip(
                        onClick = { activePage = if (activePage == 1) 2 else 1 },
                        label = { Text("صفحه $activePage از ۲", fontSize = 10.sp) },
                        leadingIcon = { Icon(Icons.Rounded.Layers, contentDescription = null, modifier = Modifier.size(12.dp)) }
                    )

                    VerticalDivider(modifier = Modifier.height(20.dp).padding(horizontal = 4.dp))

                    // Selection Tool
                    IconButton(
                        onClick = { activeTool = "SELECT" },
                        modifier = Modifier
                            .size(32.dp)
                            .background(if (activeTool == "SELECT") Color(0xFFFFCDD2) else Color.Transparent, RoundedCornerShape(4.dp))
                    ) {
                        Icon(Icons.Rounded.PanTool, contentDescription = "Select tool", tint = if (activeTool == "SELECT") Color(0xFFC62828) else Color.DarkGray, modifier = Modifier.size(14.dp))
                    }

                    // Highlight Tool
                    IconButton(
                        onClick = { activeTool = "HIGHLIGHT" },
                        modifier = Modifier
                            .size(32.dp)
                            .background(if (activeTool == "HIGHLIGHT") Color(0xFFFFCDD2) else Color.Transparent, RoundedCornerShape(4.dp))
                    ) {
                        Icon(Icons.Rounded.BorderColor, contentDescription = "Highlight tool", tint = if (activeTool == "HIGHLIGHT") Color(0xFFC62828) else Color.DarkGray, modifier = Modifier.size(14.dp))
                    }

                    // Sign tool badge
                    IconButton(
                        onClick = {
                            activeTool = "SIGN"
                            activePage = 2 // Sign always resides on page 2!
                        },
                        modifier = Modifier
                            .size(32.dp)
                            .background(if (activeTool == "SIGN") Color(0xFFFFCDD2) else Color.Transparent, RoundedCornerShape(4.dp))
                    ) {
                        Icon(Icons.Rounded.Draw, contentDescription = "Digital Sign tool", tint = if (activeTool == "SIGN") Color(0xFFC62828) else Color.DarkGray, modifier = Modifier.size(14.dp))
                    }
                }
            }
        }

        // --- TWO-PAGE MULTIPAGE WHITE CANVAS VIEW ---
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp)
                .shadow(elevation = 2.dp),
            shape = RoundedCornerShape(4.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(20.dp), // Margins
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                if (activePage == 1) {
                    // --- PAGE 1: PRIMARY DOCUMENT CONTENTS ---
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("سند رسمی فراهوش PDF", fontSize = 8.sp, color = Color.Gray)
                        Text("شماره سند: FR-7049", fontSize = 8.sp, color = Color.Gray)
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = Color.LightGray.copy(alpha = 0.3f))

                    Text(
                        text = savedAnnotations.firstOrNull() ?: "متن گزارش پی دی اف خام یافت نشد.",
                        fontSize = (13 * (zoomPercent / 100f)).sp,
                        textAlign = TextAlign.Right,
                        fontWeight = FontWeight.Bold,
                        color = if (activeTool == "HIGHLIGHT") Color(0xFF00C853) else Color.Black,
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(if (activeTool == "HIGHLIGHT") Color(0xFFFFF9C4) else Color.Transparent)
                            .padding(8.dp)
                    )

                    Spacer(modifier = Modifier.height(30.dp))

                    Text(
                        text = "برای دسترسی به محل امضای فیزیکی و تایید نهایی سند، به صفحه ۲ مراجعه کنید.",
                        fontSize = 10.sp,
                        color = Color.Gray,
                        textAlign = TextAlign.Center
                    )

                    Spacer(modifier = Modifier.height(50.dp))
                    HorizontalDivider(color = Color.LightGray.copy(alpha = 0.3f))
                    Text("صفحه ۱ از ۲", fontSize = 8.sp, color = Color.LightGray)

                } else {
                    // --- PAGE 2: CERTIFICATION & SIGNATURE BOX ---
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("بخش ضمائم و تاییدیه رسمی", fontSize = 8.sp, color = Color.Gray)
                        Text("پایان سند", fontSize = 8.sp, color = Color.Gray)
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp), color = Color.LightGray.copy(alpha = 0.3f))

                    Text(
                        text = "بیانیه پذیرش تعهدات و تایید هوشمند:\n" +
                               "این سند تحت نظارت سیستم امن و رمزنگاری شده فراهوش صادر شده و هرگونه امضا به صورت الکترونیکی در سرورهای ابری فراهوش ثبت و دارای اعتبار قانونی دائم می‌باشد.",
                        fontSize = 11.sp,
                        textAlign = TextAlign.Right,
                        color = Color.DarkGray,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    // Simulated Signature Box on the document!
                    Box(
                        modifier = Modifier
                            .size(width = 240.dp, height = 110.dp)
                            .border(BorderStroke(1.dp, Color.LightGray), RoundedCornerShape(8.dp))
                            .background(Color(0xFFFAFAFA))
                            .padding(8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isSignatureDrawn) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Rounded.VerifiedUser, contentDescription = "Certified", tint = Color(0xFF4CAF50), modifier = Modifier.size(32.dp))
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("امضای دیجیتال کاربر ثبت شد ✅", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFF4CAF50))
                                Text("کد تایید امنیتی: FH-${UUID.randomUUID().toString().take(6).uppercase()}", fontSize = 8.sp, color = Color.Gray)
                            }
                        } else {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Rounded.Draw, contentDescription = null, tint = Color.LightGray, modifier = Modifier.size(24.dp))
                                Spacer(modifier = Modifier.height(4.dp))
                                Text("محل امضا و اثر انگشت دیجیتال", fontSize = 9.sp, color = Color.LightGray)
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(32.dp))
                    HorizontalDivider(color = Color.LightGray.copy(alpha = 0.3f))
                    Text("صفحه ۲ از ۲", fontSize = 8.sp, color = Color.LightGray)
                }
            }
        }

        // --- INTERACTIVE STICKY COMMENTS DISPLAY ---
        if (savedAnnotations.size > 1) {
            Spacer(modifier = Modifier.height(8.dp))
            Text("یادداشت‌های الصاق شده روی فایل PDF:", fontSize = 11.sp, color = Color.Gray, fontWeight = FontWeight.Bold)
            savedAnnotations.drop(1).forEach { note ->
                if (note.trim().isNotEmpty()) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = Color(0xFFFFF59D)),
                        shape = RoundedCornerShape(6.dp),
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
                                modifier = Modifier.size(18.dp)
                            ) {
                                Icon(imageVector = Icons.Rounded.Close, contentDescription = "حذف یادداشت", tint = Color.Red, modifier = Modifier.size(12.dp))
                            }
                            Text(text = "📌 $note", fontSize = 11.sp, color = Color.Black, textAlign = TextAlign.Right, modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }

        // --- INTERACTIVE DIGITAL SIGN DRAWING CANVAS PAD (Shown only when in SIGN tool) ---
        if (activeTool == "SIGN") {
            Spacer(modifier = Modifier.height(10.dp))
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, Color(0xFFC62828)),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(8.dp), horizontalAlignment = Alignment.End) {
                    Text("روی کادر زیر با انگشت امضا بکشید:", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFFC62828))
                    
                    Spacer(modifier = Modifier.height(6.dp))
                    
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(90.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .background(Color(0xFFFAFAFA))
                            .border(1.dp, Color.LightGray)
                            .pointerInput(Unit) {
                                detectDragGestures(
                                    onDragStart = { offset ->
                                        path.moveTo(offset.x, offset.y)
                                        isSignatureDrawn = true
                                    },
                                    onDrag = { change, _ ->
                                        val current = change.position
                                        path.lineTo(current.x, current.y)
                                    }
                                )
                            }
                    ) {
                        drawPath(
                            path = path,
                            color = Color(0xFF1565C0),
                            style = Stroke(width = 4f, cap = StrokeCap.Round)
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TextButton(onClick = {
                            path.reset()
                            isSignatureDrawn = false
                        }) {
                            Text("پاک کردن تخته 🧹", fontSize = 10.sp, color = Color.Red)
                        }

                        Text("آماده اعمال بر روی کادر امضای صفحه ۲", fontSize = 9.sp, color = Color.Gray)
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
                        Toast.makeText(context, "📌 یادداشت زرد با موفقیت به فایل PDF الصاق شد.", Toast.LENGTH_SHORT).show()
                    }
                },
                modifier = Modifier.height(48.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFC62828))
            ) {
                Text("الصاق کامنت")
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
    val chatSessions by viewModel.chatSessions.collectAsState()
    val currentChatId by viewModel.currentChatId.collectAsState()
    val attachedFile by viewModel.attachedFile.collectAsState()
    
    var inputMessage by remember { mutableStateOf("") }
    val lazyListState = rememberScrollState()
    
    var showNewSessionDialog by remember { mutableStateOf(false) }
    var newSessionTitle by remember { mutableStateOf("") }
    var showAttachmentDialog by remember { mutableStateOf(false) }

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

        Spacer(modifier = Modifier.height(6.dp))

        // --- CHAT SESSION LIST ROW ---
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.End
        ) {
            IconButton(
                onClick = { showNewSessionDialog = true },
                modifier = Modifier
                    .background(MaterialTheme.colorScheme.primaryContainer, CircleShape)
                    .size(32.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "افزودن گفتگو جدید",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
            }

            Spacer(modifier = Modifier.width(8.dp))

            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.End),
                verticalAlignment = Alignment.CenterVertically
            ) {
                chatSessions.forEach { session ->
                    val isActive = session.id == currentChatId
                    val containerColor = if (isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
                    val contentColor = if (isActive) Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                    
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .background(containerColor)
                            .clickable { viewModel.selectChatId(session.id) }
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (session.id != 0) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "حذف گفتگو",
                                tint = contentColor.copy(alpha = 0.7f),
                                modifier = Modifier
                                    .size(12.dp)
                                    .clickable { viewModel.deleteChatSession(session.id) }
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                        }
                        Text(
                            text = session.title,
                            color = contentColor,
                            fontSize = 11.sp,
                            fontWeight = if (isActive) FontWeight.Bold else FontWeight.Normal
                        )
                    }
                }
            }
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
                itemsIndexed(chatMessages) { index, msg ->
                    val isLatestModelMessage = index == chatMessages.lastIndex && msg.role == "MODEL"
                    ChatBubbleItem(
                        msg = msg,
                        isLatestModelMessage = isLatestModelMessage,
                        onCreateDoc = { type, title, content ->
                            viewModel.createNewDocument(title, type)
                            viewModel.updateCurrentDocumentContent(content)
                        }
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        // --- ATTACHED FILE PREVIEW CHIP ---
        attachedFile?.let { file ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp)
                    .background(
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(12.dp)
                    )
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.3f),
                        shape = RoundedCornerShape(12.dp)
                    )
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { viewModel.clearAttachedFile() },
                    modifier = Modifier.size(20.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "پاک کردن ضمیمه",
                        tint = Color.Red,
                        modifier = Modifier.size(14.dp)
                    )
                }
                
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = file.name,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Icon(
                        imageVector = when (file.type) {
                            "EXCEL" -> Icons.Rounded.GridOn
                            "PPTX" -> Icons.Rounded.Slideshow
                            "PDF" -> Icons.Rounded.PictureAsPdf
                            else -> Icons.Rounded.Description
                        },
                        contentDescription = "نوع فایل ضمیمه",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }
        }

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

            Spacer(modifier = Modifier.width(6.dp))

            OutlinedTextField(
                value = inputMessage,
                onValueChange = { inputMessage = it },
                placeholder = { Text("سوال بپرسید یا درخواست ایجاد سند دهید...") },
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(24.dp)
            )

            Spacer(modifier = Modifier.width(6.dp))

            // --- ATTACH FILE BUTTON ---
            IconButton(
                onClick = { showAttachmentDialog = true },
                modifier = Modifier
                    .background(MaterialTheme.colorScheme.secondaryContainer, CircleShape)
                    .size(44.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.AttachFile,
                    contentDescription = "ضمیمه کردن فایل جدید",
                    tint = MaterialTheme.colorScheme.secondary
                )
            }
        }
    }

    // --- DIALOG: CREATE NEW CHAT SESSION ---
    if (showNewSessionDialog) {
        Dialog(onDismissRequest = { showNewSessionDialog = false }) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp).fillMaxWidth(),
                    horizontalAlignment = Alignment.End
                ) {
                    Text("ایجاد گفتگوی جدید", fontWeight = FontWeight.Bold, fontSize = 16.sp)
                    Spacer(modifier = Modifier.height(12.dp))
                    OutlinedTextField(
                        value = newSessionTitle,
                        onValueChange = { newSessionTitle = it },
                        label = { Text("موضوع گفتگو (مثال: حسابداری)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        TextButton(onClick = {
                            showNewSessionDialog = false
                            newSessionTitle = ""
                        }) { Text("انصراف") }
                        Button(onClick = {
                            viewModel.createNewChatSession(newSessionTitle)
                            showNewSessionDialog = false
                            newSessionTitle = ""
                        }) { Text("ایجاد") }
                    }
                }
            }
        }
    }

    // --- DIALOG: CHOOSE FILE TO ATTACH ---
    if (showAttachmentDialog) {
        Dialog(onDismissRequest = { showAttachmentDialog = false }) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp).fillMaxWidth(),
                    horizontalAlignment = Alignment.End
                ) {
                    Text("انتخاب فایل برای بارگذاری به چت", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    Text("یک سند را برای آنالیز هوشمند فراهوش پیوست کنید:", fontSize = 11.sp, color = Color.Gray)
                    
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    val mockFiles = listOf(
                        Quadruple("گزارش_فروش_تابستانه.xlsx", "EXCEL", "0,0:ماه|0,1:فروش (میلیون)|1,0:تیر|1,1:۱۵۰|2,0:مرداد|2,1:۱۸۰", Icons.Rounded.GridOn, Color(0xFF2E7D32)),
                        Quadruple("پروپوزال_طرح_تجاری.docx", "DOCX", "طرح تجاری توسعه سامانه هوشمند فراهوش در سال ۱۴۰۵ با هدف پوشش ۱۰۰ هزار کاربر فعال و ارائه خدمات مدیریت فایل بر پایه هوش مصنوعی مولد.", Icons.Rounded.Description, Color(0xFF1565C0)),
                        Quadruple("معرفی_محصول_سازمانی.pptx", "PPTX", "اسلاید ۱: معرفی فراهوش\nسامانه جامع ابری ویرایشگر اسناد\n---SLIDE---اسلاید ۲: مزیت‌های رقابتی\nپشتیبانی آفلاین و آنلاین با هوش مصنوعی فارسی", Icons.Rounded.Slideshow, Color(0xFFD84315)),
                        Quadruple("راهنمای_مشتریان_جدید.pdf", "PDF", "سند رسمی آموزش ثبت نام و پرداخت درون برنامه ای فراهوش|یادداشت: برای فعالسازی حتما باید فیلدهای جیمیل پر باشند.", Icons.Rounded.PictureAsPdf, Color(0xFFC62828))
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        mockFiles.forEach { file ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
                                    .clickable {
                                        viewModel.attachFile(file.first, file.second, file.third)
                                        showAttachmentDialog = false
                                    }
                                    .padding(8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(imageVector = file.fourth, contentDescription = file.second, tint = file.fifth, modifier = Modifier.size(20.dp))
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(text = file.first, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    Text(text = "فرمت: ${file.second}", fontSize = 10.sp, color = Color.Gray)
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))
                    TextButton(onClick = { showAttachmentDialog = false }) {
                        Text("بستن")
                    }
                }
            }
        }
    }
}

data class Quadruple<A, B, C, D, E>(val first: A, val second: B, val third: C, val fourth: D, val fifth: E)

fun parseMarkdownToAnnotatedString(text: String, isUser: Boolean, baseColor: Color): AnnotatedString {
    return buildAnnotatedString {
        val parts = text.split("**")
        parts.forEachIndexed { index, part ->
            if (index % 2 == 1) {
                withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = baseColor)) {
                    append(part)
                }
            } else {
                withStyle(SpanStyle(color = baseColor)) {
                    append(part)
                }
            }
        }
    }
}

fun getEmbedFileType(message: String): String? {
    return when {
        message.contains("---EXCEL---") -> "EXCEL"
        message.contains("---PPTX---") -> "PPTX"
        message.contains("---DOCX---") -> "DOCX"
        else -> null
    }
}

fun extractEmbedFileContent(message: String, type: String): String {
    val delimiter = "---$type---"
    val startIndex = message.indexOf(delimiter)
    if (startIndex == -1) return ""
    var raw = message.substring(startIndex + delimiter.length)
    
    val footerIndex = raw.indexOf("----------")
    if (footerIndex != -1) {
        raw = raw.substring(0, footerIndex)
    } else {
        val shorterFooterIndex = raw.indexOf("------")
        if (shorterFooterIndex != -1) {
            raw = raw.substring(0, shorterFooterIndex)
        }
    }
    return raw.trim()
}

@Composable
fun ExcelPreviewWidget(content: String, onImport: () -> Unit) {
    val cells = remember(content) {
        content.split("|").associate {
            val parts = it.split(":")
            val key = parts.getOrNull(0) ?: ""
            val value = parts.getOrNull(1) ?: ""
            key to value
        }
    }
    
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFFE8F5E9)),
        border = BorderStroke(1.dp, Color(0xFF81C784)),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(0xFF2E7D32))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text("اکسل زنده 📊", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                }
                Text("پیش‌نمایش جدول فراهوش", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1B5E20))
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White, RoundedCornerShape(6.dp))
                    .border(1.dp, Color(0xFFC8E6C9), RoundedCornerShape(6.dp))
                    .padding(4.dp)
            ) {
                for (r in 0..2) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        for (c in 0..2) {
                            val valStr = cells["$r,$c"] ?: ""
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .border(0.5.dp, Color(0xFFE0E0E0))
                                    .padding(4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = valStr.take(12),
                                    fontSize = 9.sp,
                                    maxLines = 1,
                                    color = if (r == 0) Color.Black else Color.DarkGray,
                                    fontWeight = if (r == 0) FontWeight.Bold else FontWeight.Normal
                                )
                            }
                        }
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(10.dp))
            
            Button(
                onClick = onImport,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF2E7D32)),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth().height(36.dp)
            ) {
                Icon(imageVector = Icons.Rounded.Launch, contentDescription = "Import", tint = Color.White, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("وارد کردن و ویرایش کامل جدول", fontSize = 10.sp, color = Color.White, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun PptxPreviewWidget(content: String, onImport: () -> Unit) {
    val slides = remember(content) { content.split("---SLIDE---").map { it.trim() } }
    var slideIdx by remember { mutableIntStateOf(0) }
    val currentSlide = slides.getOrNull(slideIdx) ?: "اسلاید اول\nداده خالی"
    val parts = currentSlide.split("\n", limit = 2)
    val title = parts.getOrNull(0) ?: "بدون عنوان"
    val body = parts.getOrNull(1) ?: ""
    
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFFFBE9E7)),
        border = BorderStroke(1.dp, Color(0xFFFFAB91)),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(0xFFD84315))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text("اسلاید زنده 📺", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                }
                Text("پیش‌نمایش اسلایدهای هوشمند", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFFC73C13))
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(110.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Brush.horizontalGradient(listOf(Color(0xFF4A148C), Color(0xFF880E4F))))
                    .padding(8.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = title,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    Text(
                        text = body.take(80) + if (body.length > 80) "..." else "",
                        fontSize = 9.sp,
                        color = Color.White.copy(alpha = 0.8f),
                        textAlign = TextAlign.Center,
                        maxLines = 3
                    )
                }
                
                Box(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .background(Color.Black.copy(alpha = 0.4f), RoundedCornerShape(4.dp))
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                ) {
                    Text("${slideIdx + 1}/${slides.size}", color = Color.White, fontSize = 8.sp)
                }
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { if (slideIdx > 0) slideIdx-- },
                    enabled = slideIdx > 0,
                    modifier = Modifier.size(24.dp)
                ) {
                    Icon(imageVector = Icons.Rounded.ArrowBack, contentDescription = "قبلی", modifier = Modifier.size(16.dp))
                }
                
                Text("تغییر اسلاید برای پیش‌نمایش", fontSize = 9.sp, color = Color.Gray)
                
                IconButton(
                    onClick = { if (slideIdx < slides.size - 1) slideIdx++ },
                    enabled = slideIdx < slides.size - 1,
                    modifier = Modifier.size(24.dp)
                ) {
                    Icon(imageVector = Icons.Rounded.ArrowForward, contentDescription = "بعدی", modifier = Modifier.size(16.dp))
                }
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            
            Button(
                onClick = onImport,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFD84315)),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth().height(36.dp)
            ) {
                Icon(imageVector = Icons.Rounded.Launch, contentDescription = "Import", tint = Color.White, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("وارد کردن و ویرایش کامل اسلایدها", fontSize = 10.sp, color = Color.White, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun DocxPreviewWidget(content: String, onImport: () -> Unit) {
    Card(
        colors = CardDefaults.cardColors(containerColor = Color(0xFFE3F2FD)),
        border = BorderStroke(1.dp, Color(0xFF90CAF9)),
        shape = RoundedCornerShape(12.dp),
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(0xFF1565C0))
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text("سند متنی زنده 📝", color = Color.White, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                }
                Text("پیش‌نمایش سند Word فراهوش", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0D47A1))
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                shape = RoundedCornerShape(4.dp),
                border = BorderStroke(0.5.dp, Color.LightGray),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(10.dp)) {
                    Text(
                        text = content.take(150) + if (content.length > 150) "..." else "",
                        fontSize = 10.sp,
                        color = Color.DarkGray,
                        textAlign = TextAlign.Right,
                        modifier = Modifier.fillMaxWidth(),
                        maxLines = 4
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(10.dp))
            
            Button(
                onClick = onImport,
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1565C0)),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier.fillMaxWidth().height(36.dp)
            ) {
                Icon(imageVector = Icons.Rounded.Launch, contentDescription = "Import", tint = Color.White, modifier = Modifier.size(14.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text("وارد کردن و ویرایش کامل سند متنی", fontSize = 10.sp, color = Color.White, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
fun ChatBubbleItem(
    msg: ChatMessageEntity, 
    isLatestModelMessage: Boolean,
    onCreateDoc: (String, String, String) -> Unit
) {
    val isUser = msg.role == "USER"
    val alignment = if (isUser) Alignment.End else Alignment.Start
    val containerColor = if (isUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
    val textColor = if (isUser) Color.White else MaterialTheme.colorScheme.onSurfaceVariant

    var displayedText by remember { mutableStateOf("") }

    LaunchedEffect(msg.message, isLatestModelMessage) {
        if (isLatestModelMessage && msg.role == "MODEL") {
            val fullText = msg.message
            for (i in 1..fullText.length) {
                displayedText = fullText.take(i)
                delay(12)
            }
        } else {
            displayedText = msg.message
        }
    }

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
                val parsedText = remember(displayedText, isUser, textColor) {
                    parseMarkdownToAnnotatedString(displayedText, isUser, textColor)
                }

                Text(
                    text = parsedText,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Right,
                    modifier = Modifier.fillMaxWidth()
                )

                // If assistant responds with document-like generation, offer instant convert
                if (!isUser) {
                    val embedType = getEmbedFileType(msg.message)
                    if (embedType != null) {
                        val fileContent = extractEmbedFileContent(msg.message, embedType)
                        Spacer(modifier = Modifier.height(8.dp))
                        HorizontalDivider(color = textColor.copy(alpha = 0.2f))
                        when (embedType) {
                            "EXCEL" -> {
                                ExcelPreviewWidget(content = fileContent, onImport = {
                                    onCreateDoc("EXCEL", "جدول هوشمند فراهوش", fileContent)
                                })
                            }
                            "PPTX" -> {
                                PptxPreviewWidget(content = fileContent, onImport = {
                                    onCreateDoc("PPTX", "ارائه هوشمند فراهوش", fileContent)
                                })
                            }
                            "DOCX" -> {
                                DocxPreviewWidget(content = fileContent, onImport = {
                                    onCreateDoc("DOCX", "سند هوشمند فراهوش", fileContent)
                                })
                            }
                        }
                    } else {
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
    val context = LocalContext.current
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
        var authTab by remember { mutableStateOf("GOOGLE") } // GOOGLE or STANDARD
        var passwordInput by remember { mutableStateOf("") }

        Spacer(modifier = Modifier.height(16.dp))

        // Tab Selector
        Card(
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(bottom = 16.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(4.dp),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                Button(
                    onClick = { authTab = "STANDARD" },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (authTab == "STANDARD") MaterialTheme.colorScheme.primary else Color.Transparent,
                        contentColor = if (authTab == "STANDARD") Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("ثبت‌نام هوشمند 📝", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
                
                Button(
                    onClick = { authTab = "GOOGLE" },
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (authTab == "GOOGLE") MaterialTheme.colorScheme.primary else Color.Transparent,
                        contentColor = if (authTab == "GOOGLE") Color.White else MaterialTheme.colorScheme.onSurfaceVariant
                    ),
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Text("ورود مستقیم با گوگل 🌐", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }

        if (authTab == "GOOGLE") {
            // --- GOOGLE SIGN IN METHOD ---
            Card(
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, Color.LightGray.copy(alpha = 0.8f)),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VpnKey,
                        contentDescription = "Google Secure",
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(40.dp)
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        "ورود فوری و مستقیم با حساب گوگل",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = Color.Black
                    )
                    Text(
                        "امن‌ترین و سریع‌ترین راه دسترسی به دستیار فراهوش بدون نیاز به تایید ایمیل",
                        fontSize = 11.sp,
                        color = Color.Gray,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                    )

                    Spacer(modifier = Modifier.height(16.dp))

                    // GOOGLE BRANDED BUTTON
                    Button(
                        onClick = { viewModel.loginWithGoogle(context) },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF2F2F2)),
                        border = BorderStroke(1.dp, Color.LightGray),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = "ورود مستقیم با Google Account",
                                color = Color.DarkGray,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            // Google Color dots
                            Row {
                                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(Color(0xFFEA4335)))
                                Spacer(modifier = Modifier.width(2.dp))
                                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(Color(0xFF4285F4)))
                                Spacer(modifier = Modifier.width(2.dp))
                                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(Color(0xFFFBBC05)))
                                Spacer(modifier = Modifier.width(2.dp))
                                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(Color(0xFF34A853)))
                            }
                        }
                    }
                }
            }
        } else {
            // --- STANDARD REGISTER METHOD ---
            Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.End) {
                OutlinedTextField(
                    value = nameInput,
                    onValueChange = { nameInput = it },
                    label = { Text("نام و نام خانوادگی", fontSize = 12.sp) },
                    placeholder = { Text("مثلا: علی محمدی", fontSize = 11.sp) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null) }
                )

                OutlinedTextField(
                    value = emailInput,
                    onValueChange = { emailInput = it },
                    label = { Text("آدرس جیمیل (Gmail)", fontSize = 12.sp) },
                    placeholder = { Text("example@gmail.com", fontSize = 11.sp) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Rounded.Email, contentDescription = null) }
                )

                OutlinedTextField(
                    value = passwordInput,
                    onValueChange = { passwordInput = it },
                    label = { Text("رمز عبور هوشمند دلبخواه", fontSize = 12.sp) },
                    placeholder = { Text("حداقل ۶ کاراکتر یا عدد", fontSize = 11.sp) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    singleLine = true,
                    leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) }
                )

                // Password strength meter
                val strengthText: String
                val strengthColor: Color
                if (passwordInput.isEmpty()) {
                    strengthText = "کادر رمز عبور خالی است"
                    strengthColor = Color.Gray
                } else if (passwordInput.length < 5) {
                    strengthText = "بسیار ضعیف 🛑 (طول کم)"
                    strengthColor = Color(0xFFD32F2F)
                } else if (passwordInput.all { it.isLetterOrDigit() }) {
                    strengthText = "خوب و مورد تایید ⚠️ (با افزودن نشانه قوی‌تر می‌شود)"
                    strengthColor = Color(0xFFFBC02D)
                } else {
                    strengthText = "فوق‌العاده عالی و امن ✅ (دارای نماد خاص)"
                    strengthColor = Color(0xFF388E3C)
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 16.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(strengthText, color = strengthColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                    Text("قدرت رمز عبور:", fontSize = 10.sp, color = Color.Gray)
                }

                Button(
                    onClick = {
                        if (nameInput.trim().length < 3) {
                            Toast.makeText(context, "نام کاربری باید حداقل ۳ کاراکتر باشد.", Toast.LENGTH_SHORT).show()
                        } else if (!emailInput.trim().contains("@gmail.com")) {
                            Toast.makeText(context, "جهت ثبت‌نام حتما جیمیل معتبر @gmail.com وارد کنید.", Toast.LENGTH_SHORT).show()
                        } else {
                            viewModel.registerOrLogin(emailInput, nameInput)
                            emailInput = ""
                            nameInput = ""
                            passwordInput = ""
                            Toast.makeText(context, "🎉 ثبت‌نام با موفقیت کامل شد و هدیه خوش‌آمدگویی فعال شد!", Toast.LENGTH_LONG).show()
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("تایید و عضویت در باشگاه فراهوش 🚀")
                }
            }
        }
    }
}
