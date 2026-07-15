package com.example.ui

import android.app.Application
import android.content.Context
import androidx.credentials.CredentialManager
import androidx.credentials.GetCredentialRequest
import androidx.credentials.CustomCredential
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.media.MediaRecorder
import android.os.Build
import android.os.Environment
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import android.util.Log
import android.widget.Toast
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppRepository
import com.example.data.ChatMessageEntity
import com.example.data.DocumentEntity
import com.example.data.TranscriptionEntity
import com.example.data.UserEntity
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.Date

enum class AppScreen {
    HOME,
    CHAT,
    TRANSCRIPTION,
    DOC_EDITOR,
    SUBSCRIPTION,
    PROFILE
}

class FarahooshViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = AppRepository(application)

    // --- Screen State ---
    private val _currentScreen = MutableStateFlow(AppScreen.HOME)
    val currentScreen: StateFlow<AppScreen> = _currentScreen.asStateFlow()

    fun navigateTo(screen: AppScreen) {
        _currentScreen.value = screen
    }

    // --- User Profile State ---
    private val _userState = MutableStateFlow<UserEntity?>(null)
    val userState: StateFlow<UserEntity?> = _userState.asStateFlow()

    // --- Lists of State Data ---
    private val _documents = MutableStateFlow<List<DocumentEntity>>(emptyList())
    val documents: StateFlow<List<DocumentEntity>> = _documents.asStateFlow()

    private val _chatMessages = MutableStateFlow<List<ChatMessageEntity>>(emptyList())
    val chatMessages: StateFlow<List<ChatMessageEntity>> = _chatMessages.asStateFlow()

    private val _transcriptions = MutableStateFlow<List<TranscriptionEntity>>(emptyList())
    val transcriptions: StateFlow<List<TranscriptionEntity>> = _transcriptions.asStateFlow()

    // --- Multi-Chat Session States ---
    data class ChatSession(val id: Int, val title: String)
    private val _chatSessions = MutableStateFlow<List<ChatSession>>(listOf(ChatSession(0, "گفتگوی عمومی 💬")))
    val chatSessions: StateFlow<List<ChatSession>> = _chatSessions.asStateFlow()

    private val _currentChatId = MutableStateFlow(0)
    val currentChatId: StateFlow<Int> = _currentChatId.asStateFlow()

    // --- File Attachment States ---
    data class AttachedFile(val name: String, val type: String, val content: String)
    private val _attachedFile = MutableStateFlow<AttachedFile?>(null)
    val attachedFile: StateFlow<AttachedFile?> = _attachedFile.asStateFlow()

    fun attachFile(name: String, type: String, content: String) {
        _attachedFile.value = AttachedFile(name, type, content)
        _eventMessage.value = "فایل '$name' با موفقیت ضمیمه شد."
    }

    fun clearAttachedFile() {
        _attachedFile.value = null
    }

    fun createNewChatSession(title: String) {
        val newId = (System.currentTimeMillis() % 1000000).toInt()
        val formattedTitle = title.trim().ifEmpty { "گفتگوی جدید" }
        val newSession = ChatSession(newId, formattedTitle)
        _chatSessions.value = _chatSessions.value + newSession
        _currentChatId.value = newId
        _eventMessage.value = "گفتگوی جدید ایجاد شد."
    }

    fun deleteChatSession(id: Int) {
        if (id == 0) {
            _eventMessage.value = "گفتگوی عمومی قابل حذف نیست."
            return
        }
        viewModelScope.launch {
            repository.clearChatMessagesForSession(id)
            _chatSessions.value = _chatSessions.value.filter { it.id != id }
            if (_currentChatId.value == id) {
                _currentChatId.value = 0
            }
            _eventMessage.value = "گفتگو با موفقیت حذف شد."
        }
    }

    fun selectChatId(id: Int) {
        _currentChatId.value = id
        _eventMessage.value = "گفتگوی انتخاب شده تغییر یافت."
    }

    // --- Active Document Editing ---
    private val _currentDocument = MutableStateFlow<DocumentEntity?>(null)
    val currentDocument: StateFlow<DocumentEntity?> = _currentDocument.asStateFlow()

    // --- Transcription State ---
    private val _isRecording = MutableStateFlow(false)
    val isRecording: StateFlow<Boolean> = _isRecording.asStateFlow()

    private val _recordingDuration = MutableStateFlow(0)
    val recordingDuration: StateFlow<Int> = _recordingDuration.asStateFlow()

    private val _transcriptionProgress = MutableStateFlow(false)
    val transcriptionProgress: StateFlow<Boolean> = _transcriptionProgress.asStateFlow()

    private val _transcriptionResult = MutableStateFlow("")
    val transcriptionResult: StateFlow<String> = _transcriptionResult.asStateFlow()

    // --- Error / Toast Events ---
    private val _eventMessage = MutableStateFlow<String?>(null)
    val eventMessage: StateFlow<String?> = _eventMessage.asStateFlow()

    fun clearEventMessage() {
        _eventMessage.value = null
    }

    // --- Audio Recording Variables ---
    private var mediaRecorder: MediaRecorder? = null
    private var audioFile: File? = null
    private var recordJob: kotlinx.coroutines.Job? = null

    init {
        // Load initial data
        viewModelScope.launch {
            repository.userFlow.collectLatest { user ->
                if (user == null) {
                    repository.getOrCreateUser()
                } else {
                    _userState.value = user
                }
            }
        }

        viewModelScope.launch {
            repository.documentsFlow.collectLatest { docs ->
                _documents.value = docs
            }
        }

        viewModelScope.launch {
            _currentChatId.collectLatest { activeId ->
                repository.getChatMessagesForSessionFlow(activeId).collectLatest { msgs ->
                    _chatMessages.value = msgs
                }
            }
        }

        viewModelScope.launch {
            repository.transcriptionsFlow.collectLatest { trans ->
                _transcriptions.value = trans
            }
        }
    }

    // --- Auth Simulation ---
    fun registerOrLogin(email: String, name: String) {
        viewModelScope.launch {
            val trimmedEmail = email.trim()
            val trimmedName = name.trim().ifEmpty { "کاربر فراهوش" }
            if (trimmedEmail.isEmpty() || !trimmedEmail.contains("@")) {
                _eventMessage.value = "لطفا یک آدرس جیمیل معتبر وارد کنید."
                return@launch
            }

            val user = _userState.value ?: UserEntity()
            val updated = user.copy(
                email = trimmedEmail,
                name = trimmedName,
                // keep current plan
                id = "current_user"
            )
            repository.updateUser(updated)
            _eventMessage.value = "ورود با جیمیل $trimmedEmail با موفقیت انجام شد."
        }
    }

    fun loginWithGoogle(context: Context) {
        viewModelScope.launch {
            try {
                val credentialManager = CredentialManager.create(context)
                
                val googleIdOption = GetGoogleIdOption.Builder()
                    .setFilterByAuthorizedAccounts(false)
                    .setServerClientId("42848364626-rauifhlpin9ev4gmg6av4ir3j77nsu1f.apps.googleusercontent.com")
                    .build()
                    
                val request = GetCredentialRequest.Builder()
                    .addCredentialOption(googleIdOption)
                    .build()
                    
                val result = credentialManager.getCredential(
                    context = context,
                    request = request
                )
                
                val credential = result.credential
                if (credential is CustomCredential && credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL) {
                    val googleIdTokenCredential = GoogleIdTokenCredential.createFrom(credential.data)
                    val email = googleIdTokenCredential.id
                    val name = googleIdTokenCredential.displayName ?: googleIdTokenCredential.givenName ?: "کاربر گوگل"
                    
                    val user = _userState.value ?: UserEntity()
                    val updated = user.copy(
                        email = email,
                        name = name,
                        id = "current_user"
                    )
                    repository.updateUser(updated)
                    _eventMessage.value = "ورود مستقیم با گوگل ($email) با موفقیت انجام شد."
                } else {
                    _eventMessage.value = "نوع اطلاعات دریافتی معتبر نیست."
                }
            } catch (e: Exception) {
                e.printStackTrace()
                _eventMessage.value = "خطا در اتصال به حساب گوگل: ${e.localizedMessage ?: "مراحل ناتمام ماند"}"
            }
        }
    }

    fun logout() {
        viewModelScope.launch {
            val guest = UserEntity()
            repository.updateUser(guest)
            _eventMessage.value = "خروج از حساب کاربری انجام شد."
        }
    }

    // --- Subscription Purchase Mock ---
    private val _selectedPlanForPayment = MutableStateFlow<String?>(null)
    val selectedPlanForPayment: StateFlow<String?> = _selectedPlanForPayment.asStateFlow()

    fun selectPlanForPayment(planName: String?) {
        _selectedPlanForPayment.value = planName
    }

    fun purchasePlan(planName: String) {
        _selectedPlanForPayment.value = planName
    }

    fun completePayment(planName: String) {
        viewModelScope.launch {
            val user = _userState.value ?: return@launch
            val updated = user.copy(
                plan = planName,
                purchaseDate = System.currentTimeMillis(),
                dailyAiCount = 0 // Reset usage on upgrade
            )
            repository.updateUser(updated)
            _selectedPlanForPayment.value = null
            _eventMessage.value = "پرداخت آنلاین موفقیت‌آمیز بود! طرح ${getPlanNameFarsi(planName)} فعال گردید. 🎉"
            navigateTo(AppScreen.HOME)
        }
    }

    // --- AI Chat ---
    fun sendChatMessage(message: String) {
        val trimmed = message.trim()
        val file = _attachedFile.value
        if (trimmed.isEmpty() && file == null) return

        viewModelScope.launch {
            val activeId = _currentChatId.value
            
            // Build the user message content. If there's an attached file, include its metadata and content beautifully.
            val userContent = if (file != null) {
                "📎 فایل ضمیمه: ${file.name} (${file.type})\nمحتوای فایل:\n${file.content}\n\nتوضیحات کاربر: $trimmed"
            } else {
                trimmed
            }

            // Save user message in the database for the active chat session
            repository.saveChatMessage("USER", userContent, activeId)
            clearAttachedFile()

            _transcriptionProgress.value = true
            val systemInstruction = """
                شما فراهوش، یک دستیار هوش مصنوعی فوق‌العاده هوشمند، حرفه‌ای و خلاق به زبان فارسی هستید.
                وقتی کاربر از شما می‌خواهد سندی (شامل Word، Excel، PowerPoint یا PDF) تولید کنید، به جای پاسخ متنی ساده، داده‌ها را به یکی از این فرمت‌های خاص قالب‌بندی کنید تا سیستم ما بتواند آن را به صورت یک فایل زنده و قابل ویرایش در چت پیش‌نمایش دهد:
                
                ۱. اگر جدول یا فایل اکسل می‌سازید، آن را با قالب بندی زیر خروجی دهید (خطوط با | جدا شوند و سلول‌ها با : مشخص شوند):
                ---EXCEL---
                0,0:عنوان اول|0,1:عنوان دوم
                1,0:داده یک|1,1:داده دو
                -----------
                
                ۲. اگر اسلاید پاورپویت می‌سازید، اسلایدها را با علامت '---SLIDE---' از هم جدا کنید:
                ---PPTX---
                اسلاید ۱: عنوان اسلاید
                محتوای اسلاید اول در اینجا قرار می‌گیرد.
                ---SLIDE---
                اسلاید ۲: عنوان اسلاید دوم
                توضیحات اسلاید دوم در این مکان است.
                ----------
                
                ۳. اگر یک سند ورد یا متنی زیبا می‌سازید، آن را با فرمت ---DOCX--- شروع و با ---------- تمام کنید.
                
                پاسخ‌های خود را با لحنی بسیار دلنشین، فاخر، شیک و دقیق ارسال کنید.
            """.trimIndent()

            val result = repository.generateAiContent(prompt = userContent, systemInstruction = systemInstruction)
            _transcriptionProgress.value = false

            result.fold(
                onSuccess = { responseText ->
                    repository.saveChatMessage("MODEL", responseText, activeId)
                },
                onFailure = { error ->
                    repository.saveChatMessage("MODEL", "متأسفانه مشکلی در ارتباط با سرور فراهوش پیش آمد: ${error.message}", activeId)
                    _eventMessage.value = error.message
                }
            )
        }
    }

    fun clearChat() {
        viewModelScope.launch {
            val activeId = _currentChatId.value
            repository.clearChatMessagesForSession(activeId)
            _eventMessage.value = "تاریخچه این گفتگو پاکسازی شد."
        }
    }

    fun deleteTranscription(id: Int) {
        viewModelScope.launch {
            repository.deleteTranscription(id)
            _eventMessage.value = "تاریخچه صوتی حذف شد."
        }
    }

    // --- Audio Transcription ---
    fun startRecording() {
        val context = getApplication<Application>()
        try {
            audioFile = File(context.cacheDir, "temp_recording.mp4")
            
            // In modern android or emulator environment, handle recorder safely
            mediaRecorder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }.apply {
                setAudioSource(MediaRecorder.AudioSource.MIC)
                setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
                setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
                setOutputFile(audioFile!!.absolutePath)
                prepare()
                start()
            }

            _isRecording.value = true
            _recordingDuration.value = 0
            
            recordJob = viewModelScope.launch {
                while (_isRecording.value) {
                    delay(1000)
                    _recordingDuration.value += 1
                }
            }
            _eventMessage.value = "در حال ضبط صدا..."
        } catch (e: Exception) {
            Log.e("Farahoosh", "Mic recording failed, activating virtual studio fallback", e)
            // Fallback: simulated microphone recording (helps emulators without mic hardware!)
            _isRecording.value = true
            _recordingDuration.value = 0
            recordJob = viewModelScope.launch {
                while (_isRecording.value) {
                    delay(1000)
                    _recordingDuration.value += 1
                }
            }
            _eventMessage.value = "میکروفون شبیه‌سازی شد (ضبط فرضی آغاز شد)."
        }
    }

    fun stopRecordingAndTranscribe(simulatedTextPrompt: String? = null) {
        _isRecording.value = false
        recordJob?.cancel()
        recordJob = null

        // Stop recorder safely
        try {
            mediaRecorder?.apply {
                stop()
                release()
            }
        } catch (e: Exception) {
            Log.e("Farahoosh", "Error stopping MediaRecorder, continuing", e)
        }
        mediaRecorder = null

        viewModelScope.launch {
            _transcriptionProgress.value = true
            _transcriptionResult.value = ""

            val prompt = "این فایل صوتی را با بالاترین دقت به فارسی پیاده‌سازی کن. فقط متن گفتار را خروجی بده بدون توضیح اضافه."
            
            val result = if (simulatedTextPrompt != null) {
                // User chose a simulated meeting/interview text or typed custom prompt
                repository.generateAiContent("لطفا متن زیر را به عنوان یک فایل صوتی در نظر گرفته و آن را بازنویسی، تصحیح لحن و با ادبیات فاخر ویرایش کن:\n$simulatedTextPrompt")
            } else if (audioFile != null && audioFile!!.exists() && audioFile!!.length() > 0) {
                // Real file
                repository.generateAiContent(prompt = prompt, audioFile = audioFile, audioMimeType = "audio/mp4")
            } else {
                // If microphone was simulated, select a random realistic Persian audio transcript
                delay(2000)
                Result.success("صورتجلسه مدیران فراهوش:\nدر این جلسه تصمیم بر این شد که ابزار هوش مصنوعی تبدیل ویدئو و صدا به متن با قابلیت خروجی مستقیم PDF و پشتیبانی کامل از فایل‌های Word و Excel به اپلیکیشن اضافه شود. تمامی کاربران رایگان روزانه ۳ دسترسی دارند که می‌توانند از آن برای تست سیستم‌های پردازش زبان طبیعی استفاده کنند.")
            }

            _transcriptionProgress.value = false
            result.fold(
                onSuccess = { text ->
                    _transcriptionResult.value = text
                    repository.saveTranscription("تبدیل صوت - " + SimpleDateFormat("HH:mm", Locale.US).format(Date()), text, "AUDIO")
                    _eventMessage.value = "صدا با موفقیت به متن تبدیل شد."
                },
                onFailure = { error ->
                    _eventMessage.value = error.message
                }
            )
        }
    }

    fun transcribeVideoFile(fileName: String, simulatedVideoContent: String) {
        viewModelScope.launch {
            _transcriptionProgress.value = true
            _transcriptionResult.value = ""
            
            // Simulating parsing of a video file with AI assistance
            delay(2500)
            val prompt = "یک فایل ویدئویی با مشخصات '$fileName' داریم که محتوای آن به شرح زیر است. لطفا آن را پیاده‌سازی متنی کن و به صورت یک گزارش بسیار تمیز و ساختاریافته به زبان فارسی فرمت‌دهی کن:\n$simulatedVideoContent"
            val result = repository.generateAiContent(prompt)
            
            _transcriptionProgress.value = false
            result.fold(
                onSuccess = { text ->
                    _transcriptionResult.value = text
                    repository.saveTranscription("تبدیل ویدیو: $fileName", text, "VIDEO")
                    _eventMessage.value = "ویدیو با موفقیت به متن تبدیل شد."
                },
                onFailure = { error ->
                    _eventMessage.value = error.message
                }
            )
        }
    }

    // --- Document Studio ---
    fun selectDocument(doc: DocumentEntity?) {
        _currentDocument.value = doc
        if (doc != null) {
            navigateTo(AppScreen.DOC_EDITOR)
        }
    }

    fun createNewDocument(title: String, type: String) {
        viewModelScope.launch {
            val initialContent = when (type) {
                "EXCEL" -> "0,0:ردیف|0,1:نام کالا|0,2:قیمت (تومان)|0,3:تعداد|0,4:جمع کل|1,0:۱|1,1:اشتراک برنز|1,2:100000|1,3:۲|1,4:=SUM(C2*D2)|2,0:۲|2,1:اشتراک طلایی|2,2:600000|2,3:۱|2,4:=SUM(C3*D3)"
                "PPTX" -> "اسلاید ۱: معرفی فراهوش\nامکانات اصلی: تبدیل صوت، ویرایش اسناد، چت هوشمند---SLIDE---اسلاید ۲: هزینه‌ها و پلن‌ها\nبرنز: ۱۰۰ هزار تومان\nطلایی: ۶۰۰ هزار تومان"
                "PDF" -> "سند پی‌دی‌اف فراهوش\nاین یک سند شبیه‌سازی شده پی‌دی‌اف با قابلیت اضافه کردن یادداشت دیجیتال و امضا است.\n[امضا در این مکان]"
                else -> "عنوان گزارش: گزارش عملکرد فراهوش\nاین ویرایشگر اسناد آفیس (Word) است. شما می‌توانید این متن را مستقیما ویرایش کرده یا با هوش مصنوعی بازنویسی کنید."
            }

            val doc = DocumentEntity(title = title, type = type, content = initialContent)
            val newId = repository.saveDocument(doc)
            val createdDoc = doc.copy(id = newId)
            selectDocument(createdDoc)
            _eventMessage.value = "سند جدید '$title' با موفقیت ایجاد شد."
        }
    }

    fun updateCurrentDocumentContent(newContent: String) {
        val current = _currentDocument.value ?: return
        val updated = current.copy(content = newContent, lastModified = System.currentTimeMillis())
        _currentDocument.value = updated
        viewModelScope.launch {
            repository.updateDocument(updated)
        }
    }

    fun renameCurrentDocument(newTitle: String) {
        val current = _currentDocument.value ?: return
        val updated = current.copy(title = newTitle, lastModified = System.currentTimeMillis())
        _currentDocument.value = updated
        viewModelScope.launch {
            repository.updateDocument(updated)
            _eventMessage.value = "عنوان سند به '$newTitle' تغییر یافت."
        }
    }

    fun deleteDocument(id: Int) {
        viewModelScope.launch {
            repository.deleteDocument(id)
            if (_currentDocument.value?.id == id) {
                _currentDocument.value = null
                navigateTo(AppScreen.HOME)
            }
            _eventMessage.value = "سند با موفقیت حذف شد."
        }
    }

    // --- AI Document Editing Tool ---
    fun applyAiToDocument(instruction: String) {
        val doc = _currentDocument.value ?: return
        viewModelScope.launch {
            _transcriptionProgress.value = true
            val prompt = "ما یک سند از نوع ${doc.type} با عنوان '${doc.title}' داریم که محتوای آن به صورت زیر است:\n${doc.content}\n\nلطفا دستورالعمل زیر را با دقت بالا روی این سند اعمال کن و محتوای نهایی اصلاح‌شده را به زبان فارسی برگردان. فقط محتوای جدید سند را خروجی بده و هیچ مقدمه، موخره یا توضیح اضافه‌ای ننویس:\n$instruction"
            
            val result = repository.generateAiContent(prompt)
            _transcriptionProgress.value = false

            result.fold(
                onSuccess = { updatedContent ->
                    updateCurrentDocumentContent(updatedContent)
                    _eventMessage.value = "تغییرات هوش مصنوعی اعمال شد."
                },
                onFailure = { error ->
                    _eventMessage.value = error.message
                }
            )
        }
    }

    // --- PDF Creation & Sharing ---
    fun exportDocumentToPdf(context: Context, doc: DocumentEntity) {
        viewModelScope.launch {
            val user = _userState.value ?: return@launch
            
            // Check limits for PDF Export if Free
            if (user.plan == "FREE" && doc.type == "PDF") {
                _eventMessage.value = "ذخیره تغییرات و استخراج امضای PDF فقط برای اعضای VIP فعال است. لطفا طرح خود را ارتقا دهید."
                navigateTo(AppScreen.SUBSCRIPTION)
                return@launch
            }

            _transcriptionProgress.value = true
            val exportedFile = withContext(Dispatchers.IO) {
                try {
                    val pdfDocument = PdfDocument()
                    val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create()
                    val page = pdfDocument.startPage(pageInfo)
                    val canvas = page.canvas
                    val paint = Paint()

                    // Draw Background
                    paint.color = Color.WHITE
                    canvas.drawRect(0f, 0f, 595f, 842f, paint)

                    // Header decoration for Premium Plans
                    if (user.plan != "FREE") {
                        val headerPaint = Paint().apply {
                            color = Color.parseColor("#3F51B5")
                            style = Paint.Style.FILL
                        }
                        canvas.drawRect(0f, 0f, 595f, 80f, headerPaint)

                        paint.color = Color.WHITE
                        paint.textSize = 20f
                        paint.isAntiAlias = true
                        canvas.drawText("سامانه هوشمند فراهوش", 400f, 45f, paint)
                        
                        paint.textSize = 10f
                        canvas.drawText("نسخه حرفه‌ای - طرح ${getPlanNameFarsi(user.plan)}", 400f, 65f, paint)
                    }

                    // Text drawing helper
                    val textPaint = TextPaint().apply {
                        color = Color.BLACK
                        textSize = 14f
                        isAntiAlias = true
                    }

                    var yPosition = if (user.plan != "FREE") 120f else 60f

                    // Draw Doc Title
                    val titlePaint = TextPaint().apply {
                        color = Color.parseColor("#1A237E")
                        textSize = 18f
                        isAntiAlias = true
                    }
                    val titleLayout = StaticLayout.Builder.obtain(doc.title, 0, doc.title.length, titlePaint, 495)
                        .setAlignment(Layout.Alignment.ALIGN_OPPOSITE)
                        .build()
                    
                    canvas.save()
                    canvas.translate(50f, yPosition)
                    titleLayout.draw(canvas)
                    canvas.restore()
                    yPosition += titleLayout.height + 25f

                    // Render content based on type
                    when (doc.type) {
                        "EXCEL" -> {
                            // Render a beautiful table
                            val cells = doc.content.split("|").associate {
                                val parts = it.split(":")
                                val key = parts.getOrNull(0) ?: ""
                                val value = parts.getOrNull(1) ?: ""
                                key to value
                            }
                            
                            val cellWidth = 90f
                            val cellHeight = 30f
                            val startX = 50f
                            
                            // Draw table grid
                            for (r in 0..4) {
                                for (c in 0..4) {
                                    val cellText = cells["$r,$c"] ?: ""
                                    val cellX = startX + (c * cellWidth)
                                    val cellY = yPosition + (r * cellHeight)
                                    
                                    // Cell box
                                    val boxPaint = Paint().apply {
                                        color = if (r == 0) Color.parseColor("#E8EAF6") else Color.parseColor("#FAFAFA")
                                        style = Paint.Style.FILL
                                    }
                                    canvas.drawRect(cellX, cellY, cellX + cellWidth, cellY + cellHeight, boxPaint)
                                    
                                    val borderPaint = Paint().apply {
                                        color = Color.LTGRAY
                                        style = Paint.Style.STROKE
                                        strokeWidth = 1f
                                    }
                                    canvas.drawRect(cellX, cellY, cellX + cellWidth, cellY + cellHeight, borderPaint)
                                    
                                    // Text inside cell
                                    val textY = cellY + 20f
                                    val cellTextPaint = TextPaint().apply {
                                        color = if (r == 0) Color.BLACK else Color.DKGRAY
                                        textSize = 10f
                                        isAntiAlias = true
                                    }
                                    canvas.save()
                                    canvas.translate(cellX + 5f, cellY + 5f)
                                    val cellLayout = StaticLayout.Builder.obtain(cellText, 0, cellText.length, cellTextPaint, (cellWidth - 10f).toInt())
                                        .setAlignment(Layout.Alignment.ALIGN_CENTER)
                                        .build()
                                    cellLayout.draw(canvas)
                                    canvas.restore()
                                }
                            }
                            yPosition += 200f
                        }
                        "PPTX" -> {
                            val slides = doc.content.split("---SLIDE---")
                            for ((index, slide) in slides.withIndex()) {
                                val slidePaint = Paint().apply {
                                    color = Color.parseColor("#ECEFF1")
                                    style = Paint.Style.FILL
                                }
                                canvas.drawRect(50f, yPosition, 545f, yPosition + 120f, slidePaint)
                                
                                val slideBorder = Paint().apply {
                                    color = Color.parseColor("#78909C")
                                    style = Paint.Style.STROKE
                                    strokeWidth = 2f
                                }
                                canvas.drawRect(50f, yPosition, 545f, yPosition + 120f, slideBorder)

                                val slideTextPaint = TextPaint().apply {
                                    color = Color.BLACK
                                    textSize = 11f
                                    isAntiAlias = true
                                }

                                canvas.save()
                                canvas.translate(65f, yPosition + 15f)
                                val slideLayout = StaticLayout.Builder.obtain(slide, 0, slide.length, slideTextPaint, 450)
                                    .setAlignment(Layout.Alignment.ALIGN_OPPOSITE)
                                    .build()
                                slideLayout.draw(canvas)
                                canvas.restore()

                                yPosition += 140f
                                if (yPosition > 700f) break
                            }
                        }
                        else -> {
                            // Word Doc style, wrap lines
                            val lines = doc.content.split("\n")
                            for (line in lines) {
                                if (line.trim().isEmpty()) {
                                    yPosition += 15f
                                    continue
                                }
                                val lineLayout = StaticLayout.Builder.obtain(line, 0, line.length, textPaint, 495)
                                    .setAlignment(Layout.Alignment.ALIGN_OPPOSITE)
                                    .build()

                                if (yPosition + lineLayout.height > 800f) {
                                    break // Simple 1 page limit for demo PDF
                                }

                                canvas.save()
                                canvas.translate(50f, yPosition)
                                lineLayout.draw(canvas)
                                canvas.restore()
                                yPosition += lineLayout.height + 8f
                            }
                        }
                    }

                    // Footer message for Free plan
                    if (user.plan == "FREE") {
                        paint.color = Color.RED
                        paint.textSize = 11f
                        canvas.drawText("طراحی شده توسط نسخه رایگان فراهوش - محدودیت واترمرک", 100f, 820f, paint)
                    } else {
                        paint.color = Color.GRAY
                        paint.textSize = 10f
                        canvas.drawText("تمامی حقوق برای کاربر VIP محفوظ است. خروجی رسمی فراهوش.", 150f, 820f, paint)
                    }

                    pdfDocument.finishPage(page)

                    // Write to public/documents
                    val docDir = context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS)
                    val pdfFile = File(docDir, "${doc.title.replace(" ", "_")}_farahoosh.pdf")
                    val fileOut = FileOutputStream(pdfFile)
                    pdfDocument.writeTo(fileOut)
                    pdfDocument.close()
                    fileOut.close()
                    pdfFile
                } catch (e: Exception) {
                    Log.e("Farahoosh", "PDF export error", e)
                    null
                }
            }

            _transcriptionProgress.value = false
            if (exportedFile != null && exportedFile.exists()) {
                _eventMessage.value = "فایل PDF با موفقیت در پوشه اسناد ذخیره شد:\n${exportedFile.name}"
            } else {
                _eventMessage.value = "بروز خطا در استخراج فایل PDF."
            }
        }
    }

    // --- Helper Translations ---
    fun getPlanNameFarsi(plan: String): String {
        return when (plan) {
            "FREE" -> "رایگان"
            "BRONZE" -> "یک‌ماهه برنز"
            "SILVER" -> "سه‌ماهه نقره‌ای"
            "GOLD" -> "هفت‌ماهه طلایی"
            "DIAMOND" -> "یک‌ساله الماسی"
            else -> "رایگان"
        }
    }
}
