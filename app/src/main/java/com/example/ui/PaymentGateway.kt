package com.example.ui

import android.app.Application
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.zIndex
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.UserEntity
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.random.Random

@OptIn(ExperimentalAnimationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun PaymentGatewayScreen(
    planCode: String,
    viewModel: FarahooshViewModel,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    // Plan Details
    val planPrice = when (planCode) {
        "BRONZE" -> "۱۰۰,۰۰۰ تومان"
        "SILVER" -> "۳۰۰,۰۰۰ تومان"
        "GOLD" -> "۶۰۰,۰۰۰ تومان"
        "DIAMOND" -> "۱,۱۰۰,۰۰۰ تومان"
        else -> "۱۰۰,۰۰۰ تومان"
    }
    
    val planTitle = viewModel.getPlanNameFarsi(planCode)

    // Form inputs state
    var cardNumber by remember { mutableStateOf("") }
    var cvv2 by remember { mutableStateOf("") }
    var expMonth by remember { mutableStateOf("") }
    var expYear by remember { mutableStateOf("") }
    var otp by remember { mutableStateOf("") }
    
    // Focused field tracker: 0 = Card, 1 = Expiration, 2 = CVV2, 3 = OTP
    var focusedField by remember { mutableIntStateOf(0) }

    // OTP Dynamic States
    var otpTimer by remember { mutableIntStateOf(120) }
    var isOtpRequested by remember { mutableStateOf(false) }
    var smsCode by remember { mutableStateOf("") }
    var showSmsNotification by remember { mutableStateOf(false) }

    // Payment States: 0 = Inputting, 1 = Processing/Loading, 2 = Success receipt
    var paymentState by remember { mutableIntStateOf(0) }
    
    // Shaking offset on validation failure
    val shakeAnim = remember { Animatable(0f) }

    // Timer countdown
    LaunchedEffect(isOtpRequested, otpTimer) {
        if (isOtpRequested && otpTimer > 0) {
            delay(1000)
            otpTimer -= 1
        }
    }

    // Simulate SMS delivery
    LaunchedEffect(isOtpRequested) {
        if (isOtpRequested) {
            delay(1800) // Beautiful delay
            val randomCode = (10000..99999).random().toString()
            smsCode = randomCode
            showSmsNotification = true
        }
    }

    // Auto-hide SMS after 8 seconds
    LaunchedEffect(showSmsNotification) {
        if (showSmsNotification) {
            delay(8000)
            showSmsNotification = false
        }
    }

    // Determine card layout flipping (Flip back if CVV2 is focused)
    val isCardFlipped = focusedField == 2
    val cardRotation by animateFloatAsState(
        targetValue = if (isCardFlipped) 180f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessLow, dampingRatio = Spring.DampingRatioMediumBouncy),
        label = "CardRotation"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.4f)) // overlay dim
    ) {
        // Main animated sliding box
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Top Header Gateway Info Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = { onDismiss() },
                        modifier = Modifier
                            .background(Color.LightGray.copy(alpha = 0.2f), CircleShape)
                            .size(36.dp)
                    ) {
                        Icon(imageVector = Icons.Rounded.Close, contentDescription = "انصراف", tint = Color.Red)
                    }

                    Column(horizontalAlignment = Alignment.End) {
                        Text(
                            text = "درگاه پرداخت امن فراهوش",
                            fontWeight = FontWeight.Bold,
                            fontSize = 17.sp,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(text = "پذیرنده: سیستم‌های ابری فراهوش", fontSize = 11.sp, color = Color.Gray)
                            Spacer(modifier = Modifier.width(4.dp))
                            Icon(imageVector = Icons.Rounded.Verified, contentDescription = "تایید", tint = Color(0xFF00E676), modifier = Modifier.size(14.dp))
                        }
                    }
                }

                HorizontalDivider(modifier = Modifier.padding(bottom = 16.dp))

                AnimatedContent(
                    targetState = paymentState,
                    transitionSpec = {
                        slideInVertically { height -> height } + fadeIn() with
                                slideOutVertically { height -> -height } + fadeOut()
                    },
                    label = "PaymentStateTransition"
                ) { state ->
                    when (state) {
                        0 -> { // INPUTTING PAYMENT INFO
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                // Purchase price block
                                Card(
                                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(bottom = 16.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(14.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = planPrice,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 18.sp,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Column(horizontalAlignment = Alignment.End) {
                                            Text(text = "خرید اشتراک: $planTitle", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                            Text(text = "کاربر: ویژه آنلاین فراهوش", fontSize = 11.sp, color = Color.Gray)
                                        }
                                    }
                                }

                                // Interactive Credit Card Mockup (3D holographic look with rotational flip)
                                Box(
                                    modifier = Modifier
                                        .graphicsLayer {
                                            rotationY = cardRotation
                                            cameraDistance = 12f * density
                                            translationX = shakeAnim.value
                                        }
                                        .shadow(8.dp, RoundedCornerShape(16.dp))
                                        .fillMaxWidth()
                                        .aspectRatio(1.586f) // ISO/IEC 7810 standard credit card aspect ratio
                                        .clip(RoundedCornerShape(16.dp))
                                ) {
                                    if (cardRotation <= 90f) {
                                        CardFront(cardNumber, expMonth, expYear, focusedField)
                                    } else {
                                        CardBack(cvv2, focusedField)
                                    }
                                }

                                Spacer(modifier = Modifier.height(18.dp))

                                // Real-time Form Inputs with Persian Styling
                                Column(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    // Field 1: Card Number
                                    GatewayInputField(
                                        value = formatCardNumberWithSpaces(cardNumber),
                                        onValueChange = {
                                            val digits = it.replace(Regex("[^0-9]"), "")
                                            if (digits.length <= 16) {
                                                cardNumber = digits
                                                focusedField = 0
                                            }
                                        },
                                        label = "شماره کارت ۱۶ رقمی شتاب",
                                        placeholder = "xxxx - xxxx - xxxx - xxxx",
                                        icon = Icons.Rounded.CreditCard,
                                        isFocused = focusedField == 0,
                                        onClick = { focusedField = 0 },
                                        keyboardType = KeyboardType.Number
                                    )

                                    // Field 2: Expiry & CVV2 Side-by-Side
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        // CVV2
                                        Box(modifier = Modifier.weight(1f)) {
                                            GatewayInputField(
                                                value = cvv2,
                                                onValueChange = {
                                                    val digits = it.replace(Regex("[^0-9]"), "")
                                                    if (digits.length <= 4) {
                                                        cvv2 = digits
                                                        focusedField = 2
                                                    }
                                                },
                                                label = "کد امنیتی CVV2",
                                                placeholder = "●●●●",
                                                icon = Icons.Rounded.Lock,
                                                isFocused = focusedField == 2,
                                                onClick = { focusedField = 2 },
                                                keyboardType = KeyboardType.Number
                                            )
                                        }

                                        // Expiration Date
                                        Row(
                                            modifier = Modifier.weight(1f),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Box(modifier = Modifier.weight(1f)) {
                                                GatewayInputField(
                                                    value = expMonth,
                                                    onValueChange = {
                                                        val digits = it.replace(Regex("[^0-9]"), "")
                                                        if (digits.length <= 2) {
                                                            expMonth = digits
                                                            focusedField = 1
                                                        }
                                                    },
                                                    label = "ماه انقضا",
                                                    placeholder = "01",
                                                    icon = null,
                                                    isFocused = focusedField == 1,
                                                    onClick = { focusedField = 1 },
                                                    keyboardType = KeyboardType.Number
                                                )
                                            }
                                            Box(modifier = Modifier.weight(1f)) {
                                                GatewayInputField(
                                                    value = expYear,
                                                    onValueChange = {
                                                        val digits = it.replace(Regex("[^0-9]"), "")
                                                        if (digits.length <= 2) {
                                                            expYear = digits
                                                            focusedField = 1
                                                        }
                                                    },
                                                    label = "سال انقضا",
                                                    placeholder = "08",
                                                    icon = null,
                                                    isFocused = focusedField == 1,
                                                    onClick = { focusedField = 1 },
                                                    keyboardType = KeyboardType.Number
                                                )
                                            }
                                        }
                                    }

                                    // Field 3: OTP Code (رمز دوم پویا)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                        Button(
                                            onClick = {
                                                isOtpRequested = true
                                                otpTimer = 120
                                                Toast.makeText(context, "درخواست رمز پویا ثبت شد. رمز به شماره همراه متصل پیامک می‌گردد.", Toast.LENGTH_SHORT).show()
                                            },
                                            enabled = cardNumber.length >= 16,
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = MaterialTheme.colorScheme.secondary,
                                                contentColor = Color.White
                                            ),
                                            shape = RoundedCornerShape(12.dp),
                                            modifier = Modifier
                                                .height(56.dp)
                                                .weight(0.45f)
                                        ) {
                                            if (isOtpRequested && otpTimer > 0) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    CircularProgressIndicator(
                                                        progress = otpTimer / 120f,
                                                        color = Color.White,
                                                        modifier = Modifier.size(16.dp),
                                                        strokeWidth = 2.dp
                                                    )
                                                    Spacer(modifier = Modifier.width(6.dp))
                                                    Text(text = "$otpTimer ثانیه", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                                }
                                            } else {
                                                Text(text = "دریافت رمز پویا", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }

                                        Box(modifier = Modifier.weight(0.55f)) {
                                            GatewayInputField(
                                                value = otp,
                                                onValueChange = {
                                                    val digits = it.replace(Regex("[^0-9]"), "")
                                                    if (digits.length <= 7) {
                                                        otp = digits
                                                        focusedField = 3
                                                    }
                                                },
                                                label = "رمز دوم (رمز اینترنتی)",
                                                placeholder = "●●●●●●",
                                                icon = Icons.Rounded.Key,
                                                isFocused = focusedField == 3,
                                                onClick = { focusedField = 3 },
                                                keyboardType = KeyboardType.Number
                                            )
                                        }
                                    }
                                }

                                Spacer(modifier = Modifier.height(20.dp))

                                // Secure Numeric Keypad on bottom
                                InteractiveSecureKeypad(
                                    onDigit = { digit ->
                                        when (focusedField) {
                                            0 -> if (cardNumber.length < 16) cardNumber += digit
                                            1 -> {
                                                if (expMonth.length < 2) expMonth += digit
                                                else if (expYear.length < 2) expYear += digit
                                            }
                                            2 -> if (cvv2.length < 4) cvv2 += digit
                                            3 -> if (otp.length < 6) otp += digit
                                        }
                                    },
                                    onDelete = {
                                        when (focusedField) {
                                            0 -> if (cardNumber.isNotEmpty()) cardNumber = cardNumber.dropLast(1)
                                            1 -> {
                                                if (expYear.isNotEmpty()) expYear = expYear.dropLast(1)
                                                else if (expMonth.isNotEmpty()) expMonth = expMonth.dropLast(1)
                                            }
                                            2 -> if (cvv2.isNotEmpty()) cvv2 = cvv2.dropLast(1)
                                            3 -> if (otp.isNotEmpty()) otp = otp.dropLast(1)
                                        }
                                    },
                                    onFieldSwitch = {
                                        focusedField = (focusedField + 1) % 4
                                    }
                                )

                                Spacer(modifier = Modifier.height(24.dp))

                                // Submit Big Button
                                Button(
                                    onClick = {
                                        // Validate inputs
                                        if (cardNumber.length < 16) {
                                            Toast.makeText(context, "❌ شماره کارت باید ۱۶ رقم باشد.", Toast.LENGTH_SHORT).show()
                                            coroutineScope.launch {
                                                repeat(3) {
                                                    shakeAnim.animateTo(25f, spring(stiffness = Spring.StiffnessHigh))
                                                    shakeAnim.animateTo(-25f, spring(stiffness = Spring.StiffnessHigh))
                                                }
                                                shakeAnim.animateTo(0f, spring(stiffness = Spring.StiffnessMedium))
                                            }
                                            return@Button
                                        }
                                        if (cvv2.length < 3) {
                                            Toast.makeText(context, "❌ کد CVV2 نامعتبر است.", Toast.LENGTH_SHORT).show()
                                            return@Button
                                        }
                                        if (expMonth.isEmpty() || expYear.isEmpty()) {
                                            Toast.makeText(context, "❌ تاریخ انقضا کارت را وارد کنید.", Toast.LENGTH_SHORT).show()
                                            return@Button
                                        }
                                                                                 if (!isOtpRequested) {
                                             Toast.makeText(context, "❌ لطفا ابتدا روی دکمه دریافت رمز پویا کلیک کنید تا رمز برای شما پیامک شود.", Toast.LENGTH_LONG).show()
                                             return@Button
                                         }
                                         if (otp.isEmpty() || otp.length < 5) {
                                             Toast.makeText(context, "❌ لطفا رمز پویا پیامک شده را به صورت کامل وارد نمایید.", Toast.LENGTH_SHORT).show()
                                             return@Button
                                         }
                                         if (smsCode.isEmpty() || otp != smsCode) {
                                             Toast.makeText(context, "❌ رمز پویا وارد شده نادرست یا منقضی شده است. لطفا مجددا تلاش کنید.", Toast.LENGTH_LONG).show()
                                             return@Button
                                         }
                                         /*
                                            
                                            return@Button
                                        }

                                        */ // Start loading process
                                        paymentState = 1
                                        coroutineScope.launch {
                                            delay(2500) // Realistic secure check delay
                                            paymentState = 2 // Move to receipt
                                        }
                                    },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(56.dp),
                                    shape = RoundedCornerShape(16.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = Color(0xFF00E676),
                                        contentColor = Color.White
                                    )
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Icon(imageVector = Icons.Rounded.Payment, contentDescription = "تایید پرداخت", tint = Color.White)
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(text = "پرداخت و تایید نهایی سفارش شتاب", fontSize = 15.sp, fontWeight = FontWeight.Bold)
                                    }
                                }

                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "این درگاه به صورت امن و تحت پروتکل نهایی شاپرک (سازمان هدایت الکترونیک بانک مرکزی) شبیه‌سازی شده است.",
                                    fontSize = 10.sp,
                                    color = Color.LightGray,
                                    textAlign = TextAlign.Center,
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp)
                                )
                            }
                        }

                        1 -> { // PROCESSING LOADER
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(350.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    val infiniteTransition = rememberInfiniteTransition(label = "PulseLoader")
                                    val pulseScale by infiniteTransition.animateFloat(
                                        initialValue = 0.85f,
                                        targetValue = 1.15f,
                                        animationSpec = infiniteRepeatable(
                                            animation = tween(1200, easing = FastOutSlowInEasing),
                                            repeatMode = RepeatMode.Reverse
                                        ),
                                        label = "PulseLoaderScale"
                                    )

                                    val rotateAngle by infiniteTransition.animateFloat(
                                        initialValue = 0f,
                                        targetValue = 360f,
                                        animationSpec = infiniteRepeatable(
                                            animation = tween(2000, easing = LinearEasing),
                                            repeatMode = RepeatMode.Restart
                                        ),
                                        label = "PulseLoaderRotate"
                                    )

                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.scale(pulseScale)
                                    ) {
                                        Canvas(modifier = Modifier.size(100.dp)) {
                                            drawCircle(
                                                color = Color(0xFF00E676).copy(alpha = 0.15f),
                                                radius = size.minDimension / 1.5f
                                            )
                                        }
                                        Icon(
                                            imageVector = Icons.Rounded.VerifiedUser,
                                            contentDescription = "اتصال ایمن",
                                            modifier = Modifier
                                                .size(56.dp)
                                                .rotate(rotateAngle),
                                            tint = Color(0xFF00E676)
                                        )
                                    }

                                    Spacer(modifier = Modifier.height(24.dp))
                                    Text(
                                        text = "در حال تراکنش ایمن با شبکه شاپرک...",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 16.sp
                                    )
                                    Spacer(modifier = Modifier.height(6.dp))
                                    Text(
                                        text = "تطبیق اطلاعات کارت با سیستم رمز پویا و کسر مبلغ...",
                                        fontSize = 11.sp,
                                        color = Color.Gray
                                    )
                                }
                            }
                        }

                        2 -> { // SUCCESS RECEIPT WITH CONFETTI
                            SuccessReceiptScreen(
                                planCode = planCode,
                                price = planPrice,
                                bankName = getBankName(cardNumber),
                                cardNumber = cardNumber,
                                onDone = {
                                    viewModel.completePayment(planCode)
                                }
                            )
                        }
                    }
                }
            }

            // Beautiful dropdown SMS push simulation banner
            AnimatedVisibility(
                visible = showSmsNotification,
                enter = slideInVertically(initialOffsetY = { -it }) + fadeIn(),
                exit = slideOutVertically(targetOffsetY = { -it }) + fadeOut(),
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .padding(16.dp)
                    .zIndex(99f)
            ) {
                Card(
                    modifier = Modifier
                        .fillMaxWidth()
                        .shadow(12.dp, RoundedCornerShape(14.dp))
                        .clickable {
                            otp = smsCode
                            showSmsNotification = false
                            focusedField = 3
                            Toast
                                .makeText(context, "✅ رمز پویا به صورت خودکار پر شد!", Toast.LENGTH_SHORT)
                                .show()
                        },
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = Color(0xFF1E1E24)),
                    border = BorderStroke(1.dp, Color(0xFF00E676).copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.End
                    ) {
                        Column(
                            horizontalAlignment = Alignment.End,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                text = "بانک مرکزی (هادک)",
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                color = Color(0xFF00E676)
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "رمز پویا اینترنتی شما: $smsCode است. برای خرید فراهوش استفاده کنید.",
                                fontSize = 11.sp,
                                color = Color.White,
                                textAlign = TextAlign.Right
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "💡 برای جاگذاری خودکار، روی این پیامک کلیک کنید.",
                                fontSize = 10.sp,
                                color = Color.LightGray,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        
                        Spacer(modifier = Modifier.width(12.dp))

                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.1f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(imageVector = Icons.Rounded.Sms, contentDescription = "اس‌ام‌اس", tint = Color.White)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GatewayInputField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    icon: ImageVector?,
    isFocused: Boolean,
    onClick: () -> Unit,
    keyboardType: KeyboardType
) {
    val borderColor by animateColorAsState(
        targetValue = if (isFocused) MaterialTheme.colorScheme.primary else Color.LightGray,
        animationSpec = tween(300),
        label = "FieldBorderColor"
    )

    Card(
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(if (isFocused) 2.dp else 1.dp, borderColor),
        colors = CardDefaults.cardColors(
            containerColor = if (isFocused) MaterialTheme.colorScheme.surface else Color.LightGray.copy(alpha = 0.08f)
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() }
            ) { onClick() }
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = if (isFocused) MaterialTheme.colorScheme.primary else Color.Gray,
                    modifier = Modifier.size(20.dp)
                )
            } else {
                Spacer(modifier = Modifier.width(20.dp))
            }

            Column(
                horizontalAlignment = Alignment.End,
                modifier = Modifier.weight(1f)
            ) {
                Text(text = label, fontSize = 10.sp, color = if (isFocused) MaterialTheme.colorScheme.primary else Color.Gray)
                Text(
                    text = value.ifEmpty { placeholder },
                    color = if (value.isEmpty()) Color.LightGray else MaterialTheme.colorScheme.onSurface,
                    fontWeight = if (value.isEmpty()) FontWeight.Normal else FontWeight.Bold,
                    fontSize = 14.sp,
                    textAlign = TextAlign.Right,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
fun CardFront(cardNumber: String, expMonth: String, expYear: String, focusedField: Int) {
    val bankName = getBankName(cardNumber)
    val cardColors = getCardGradient(cardNumber)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.linearGradient(cardColors))
            .padding(16.dp)
    ) {
        // Holographic sparkle grid simulation
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawCircle(
                color = Color.White.copy(alpha = 0.04f),
                radius = size.width / 2f,
                center = Offset(size.width * 0.8f, size.height * 0.2f)
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.03f),
                radius = size.width / 3f,
                center = Offset(size.width * 0.1f, size.height * 0.9f)
            )
        }

        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            // Row 1: Bank Name & Brand Emblem
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Bank Name Farsi
                Text(
                    text = bankName,
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    textAlign = TextAlign.Left
                )

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "عضو شتاب",
                        color = Color.White.copy(alpha = 0.8f),
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Rounded.Wifi,
                        contentDescription = "بیسیم",
                        tint = Color.White,
                        modifier = Modifier
                            .size(16.dp)
                            .rotate(90f)
                    )
                }
            }

            // Row 2: Gold chip and dynamic holographic elements
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                // Shiny gold contact chip
                Canvas(
                    modifier = Modifier
                        .size(width = 42.dp, height = 30.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color(0xFFE5A93B))
                ) {
                    val w = size.width
                    val h = size.height
                    // Draw microchip details
                    drawLine(Color.Black.copy(alpha = 0.15f), Offset(w * 0.33f, 0f), Offset(w * 0.33f, h), strokeWidth = 2f)
                    drawLine(Color.Black.copy(alpha = 0.15f), Offset(w * 0.66f, 0f), Offset(w * 0.66f, h), strokeWidth = 2f)
                    drawLine(Color.Black.copy(alpha = 0.15f), Offset(0f, h * 0.5f), Offset(w, h * 0.5f), strokeWidth = 2f)
                    drawRoundRect(
                        color = Color.Black.copy(alpha = 0.1f),
                        topLeft = Offset(w * 0.2f, h * 0.25f),
                        size = Size(w * 0.6f, h * 0.5f),
                        cornerRadius = CornerRadius(4f, 4f),
                        style = Stroke(2f)
                    )
                }

                // Holographic Circle Sticker
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.sweepGradient(
                                listOf(
                                    Color(0xFFFFD700),
                                    Color(0xFF00E676),
                                    Color(0xFF00B0FF),
                                    Color(0xFFD500F9),
                                    Color(0xFFFF3D00),
                                    Color(0xFFFFD700)
                                )
                            )
                        )
                )
            }

            // Row 3: Card Number (Formatted beautifully)
            val displayNum = formatCardNumberWithSpaces(cardNumber).ifEmpty { "xxxx   xxxx   xxxx   xxxx" }
            Text(
                text = displayNum,
                color = Color.White,
                fontWeight = FontWeight.Bold,
                fontSize = 19.sp,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
            )

            // Row 4: Exp Date & Owner Name
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(horizontalAlignment = Alignment.Start) {
                    Text(text = "دارنده کارت", fontSize = 8.sp, color = Color.White.copy(alpha = 0.6f))
                    Text(text = "کاربر فراهوش", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 11.sp)
                }

                Column(horizontalAlignment = Alignment.End) {
                    Text(text = "انقضا", fontSize = 8.sp, color = Color.White.copy(alpha = 0.6f))
                    Text(
                        text = "${expMonth.ifEmpty { "xx" }} / ${expYear.ifEmpty { "xx" }}",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp
                    )
                }
            }
        }
    }
}

@Composable
fun CardBack(cvv2: String, focusedField: Int) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.linearGradient(
                    listOf(
                        Color(0xFF263238),
                        Color(0xFF37474F)
                    )
                )
            )
            .graphicsLayer {
                // Render flipped for 180 flip simulation
                rotationY = 180f
            }
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Spacer(modifier = Modifier.height(14.dp))

            // Black Magnetic Stripe
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(36.dp)
                    .background(Color.Black)
            )

            Spacer(modifier = Modifier.height(10.dp))

            // Signature Panel
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                // White stripe with simulated signature
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(30.dp)
                        .background(Color.White)
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val w = size.width
                        val h = size.height
                        // Scribble pattern
                        val p = Path().apply {
                            moveTo(w * 0.1f, h * 0.5f)
                            quadraticTo(w * 0.3f, h * 0.1f, w * 0.5f, h * 0.6f)
                            quadraticTo(w * 0.7f, h * 0.9f, w * 0.9f, h * 0.3f)
                        }
                        drawPath(p, Color(0xFF1565C0), style = Stroke(3f))
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                // CVV2 Label & Box
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(text = "CVV2", fontSize = 8.sp, color = Color.White.copy(alpha = 0.7f))
                    Box(
                        modifier = Modifier
                            .background(Color(0xFFE5A93B), RoundedCornerShape(4.dp))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = cvv2.ifEmpty { "●●●" },
                            color = Color.Black,
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.sp
                        )
                    }
                }
            }

            // Customer service notice
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = "در صورت مفقود شدن، کارت را به نزدیک‌ترین شعبه تحویل دهید.",
                    color = Color.White.copy(alpha = 0.5f),
                    fontSize = 8.sp,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "پشتیبانی فراهوش: ۰۲۱-۹۱۰۰XXXX",
                    color = Color.White.copy(alpha = 0.7f),
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun InteractiveSecureKeypad(
    onDigit: (String) -> Unit,
    onDelete: () -> Unit,
    onFieldSwitch: () -> Unit
) {
    val keys = listOf(
        listOf("1", "2", "3"),
        listOf("4", "5", "6"),
        listOf("7", "8", "9"),
        listOf("بعدی 🔄", "0", "حذف ❌")
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f), RoundedCornerShape(16.dp))
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Scrambled Secure Notice
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(imageVector = Icons.Rounded.Lock, contentDescription = "امن", tint = Color.Gray, modifier = Modifier.size(12.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(text = "صفحه کلید شتابی امن و رمزنگاری شده فراهوش", fontSize = 9.sp, color = Color.Gray)
        }

        keys.forEach { row ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                row.forEach { key ->
                    Button(
                        onClick = {
                            when (key) {
                                "بعدی 🔄" -> onFieldSwitch()
                                "حذف ❌" -> onDelete()
                                else -> onDigit(key)
                            }
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = when (key) {
                                "بعدی 🔄" -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.15f)
                                "حذف ❌" -> Color.Red.copy(alpha = 0.1f)
                                else -> MaterialTheme.colorScheme.surface
                            },
                            contentColor = when (key) {
                                "بعدی 🔄" -> MaterialTheme.colorScheme.secondary
                                "حذف ❌" -> Color.Red
                                else -> MaterialTheme.colorScheme.onSurface
                            }
                        ),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp)
                            .border(
                                1.dp,
                                if (key.contains("🔄") || key.contains("❌")) Color.Transparent else Color.LightGray.copy(alpha = 0.4f),
                                RoundedCornerShape(10.dp)
                            ),
                        contentPadding = PaddingValues(0.dp)
                    ) {
                        Text(
                            text = key,
                            fontSize = if (key.length > 2) 11.sp else 16.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }
        }
    }
}

// Particle system for premium confetti effect
class ConfettiParticle(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var color: Color,
    var size: Float,
    var rotation: Float,
    var rotSpeed: Float
)

@Composable
fun SuccessReceiptScreen(
    planCode: String,
    price: String,
    bankName: String,
    cardNumber: String,
    onDone: () -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    val particles = remember { mutableStateListOf<ConfettiParticle>() }

    // Spawn burst of particles on launch
    LaunchedEffect(Unit) {
        val colors = listOf(
            Color(0xFFFFD700), Color(0xFF00E676), Color(0xFF00B0FF),
            Color(0xFFD500F9), Color(0xFFFF3D00), Color(0xFFFFEB3B),
            Color(0xFFE91E63), Color(0xFF00E5FF)
        )
        // Create 60 particles
        for (i in 0..70) {
            particles.add(
                ConfettiParticle(
                    x = Random.nextFloat() * 400f,
                    y = -20f,
                    vx = (Random.nextFloat() - 0.5f) * 15f,
                    vy = Random.nextFloat() * 20f + 5f,
                    color = colors.random(),
                    size = Random.nextFloat() * 12f + 8f,
                    rotation = Random.nextFloat() * 360f,
                    rotSpeed = (Random.nextFloat() - 0.5f) * 10f
                )
            )
        }

        // Particle physics loop
        while (true) {
            delay(16) // ~60fps
            for (i in particles.indices) {
                val p = particles[i]
                p.x += p.vx
                p.y += p.vy
                p.vy += 0.25f // Gravity
                p.rotation += p.rotSpeed
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 10.dp)
    ) {
        // Confetti physics rendering canvas behind
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(420.dp)
        ) {
            particles.forEach { p ->
                if (p.y in 0f..size.height && p.x in 0f..size.width) {
                    this.rotate(p.rotation, pivot = Offset(p.x, p.y)) {
                        drawRoundRect(
                            color = p.color,
                            topLeft = Offset(p.x, p.y),
                            size = Size(p.size, p.size * 0.5f),
                            cornerRadius = CornerRadius(2f, 2f)
                        )
                    }
                }
            }
        }

        // Bouncy slide in receipt block
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Big Pulsing Success Mark
            val pulseScale by rememberInfiniteTransition(label = "").animateFloat(
                initialValue = 0.95f,
                targetValue = 1.05f,
                animationSpec = infiniteRepeatable(
                    animation = tween(1000, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = ""
            )

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .scale(pulseScale)
                    .size(76.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF00E676))
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "موفق",
                    tint = Color.White,
                    modifier = Modifier.size(44.dp)
                )
            }

            Spacer(modifier = Modifier.height(14.dp))
            Text(
                text = "پرداخت شتابی با موفقیت انجام شد!",
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                color = Color(0xFF00C853)
            )
            Text(
                text = "سفارش ثبت شد و اشتراک فراهوش فعال گردید.",
                fontSize = 12.sp,
                color = Color.Gray
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Premium Bank Receipt Card
            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, Color.LightGray.copy(alpha = 0.4f)),
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(4.dp, RoundedCornerShape(16.dp))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalAlignment = Alignment.End
                ) {
                    Text(
                        text = "رسید دیجیتال پرداخت فراهوش",
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.fillMaxWidth(),
                        textAlign = TextAlign.Center
                    )
                    
                    HorizontalDivider(color = Color.LightGray.copy(alpha = 0.5f))

                    ReceiptRow("مبلغ پرداخت شده:", price)
                    ReceiptRow("طرح خریداری شده:", "طرح طلایی / الماسی فراهوش")
                    ReceiptRow("شماره تراکنش (تاییدیه):", "TRX-${(10000000..99999999).random()}")
                    ReceiptRow("کارت پرداخت کننده:", bankName)
                    ReceiptRow("شماره کارت ارجاعی:", maskCardNumber(cardNumber))
                    ReceiptRow("وضعیت تراکنش:", "موفق (دارای تاییدیه شاپرک)")
                    ReceiptRow("زمان دقیق:", "هم‌اکنون (سیستم برخط)")

                    Spacer(modifier = Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color(0xFF00E676).copy(alpha = 0.1f), RoundedCornerShape(8.dp))
                            .padding(8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "🔒 این رسید تراکنش شتابی در فراهوش دیتابیس ثبت شده است.",
                            fontSize = 9.sp,
                            color = Color(0xFF00C853),
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(24.dp))

            // Done Button
            Button(
                onClick = { onDone() },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
            ) {
                Text(text = "تکمیل فرآیند و بازگشت به فراهوش", fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
        }
    }
}

@Composable
fun ReceiptRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = value,
            fontWeight = FontWeight.Bold,
            fontSize = 11.sp,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = label,
            fontSize = 11.sp,
            color = Color.Gray
        )
    }
}

// --- Card formatting helpers ---
fun formatCardNumberWithSpaces(num: String): String {
    val digits = num.replace(Regex("[^0-9]"), "")
    val chunks = digits.chunked(4)
    return chunks.joinToString("   ")
}

fun maskCardNumber(num: String): String {
    if (num.length < 16) return num
    return "${num.take(4)} - **** - **** - ${num.takeLast(4)}"
}

fun getBankName(cardNumber: String): String {
    if (cardNumber.length < 6) return "کارت شتابی فراهوش"
    val prefix = cardNumber.take(6)
    return when (prefix) {
        "603799" -> "بانک ملی ایران"
        "610433" -> "بانک ملت"
        "621986" -> "بانک سامان"
        "502229" -> "بانک پاسارگاد"
        "627412" -> "بانک کارآفرین"
        "504172" -> "بانک قرض‌الحسنه رسالت"
        "589210" -> "بانک سپه"
        "622106" -> "بانک پارسیان"
        "505785" -> "بلو بانک (مدرن)"
        else -> "کارت شتابی عضو شتاب"
    }
}

fun getCardGradient(cardNumber: String): List<Color> {
    if (cardNumber.length < 6) {
        // High-end Purple Indigo default
        return listOf(Color(0xFF3F51B5), Color(0xFF00BCD4))
    }
    val prefix = cardNumber.take(6)
    return when (prefix) {
        "603799" -> listOf(Color(0xFFC62828), Color(0xFFD84315)) // Melli red
        "610433" -> listOf(Color(0xFF212121), Color(0xFFD32F2F)) // Mellat carbon red
        "621986" -> listOf(Color(0xFF0D47A1), Color(0xFF1976D2)) // Saman blue
        "502229" -> listOf(Color(0xFF1A1A1A), Color(0xFF8D6E63), Color(0xFFD4AF37)) // Pasargad Luxury Gold/Brown
        "505785" -> listOf(Color(0xFF00E5FF), Color(0xFF2979FF)) // Blue Bank vibrant blue cyan
        else -> listOf(Color(0xFF4A148C), Color(0xFF880E4F), Color(0xFF311B92)) // Futuristic Purple Magenta gradient
    }
}
