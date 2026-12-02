package com.agon.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.outlined.MarkEmailRead
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.agon.app.data.isValidIranianMobile
import com.agon.app.data.toAsciiDigits
import com.agon.app.data.toPersian
import com.agon.app.data.toPersianDigits
import com.agon.app.ui.components.IraniyaraghLogo
import com.agon.app.ui.theme.IraniyaraghSpacing
import com.agon.app.ui.theme.IraniyaraghTheme
import com.agon.app.viewmodel.AppViewModel
import kotlinx.coroutines.delay

@Composable
fun AuthScreen(
    vm: AppViewModel,
    onBack: () -> Unit,
    onAuthSuccess: () -> Unit,
) {
    val brandColors = IraniyaraghTheme.brandColors
    // step: 0 = welcome/mobile, 1 = OTP verify, 2 = profile completion
    var step by remember { mutableIntStateOf(0) }
    var mobileInput by remember { mutableStateOf("09123456789") }
    var mobileError by remember { mutableStateOf<String?>(null) }
    var otpInput by remember { mutableStateOf("") }
    var otpError by remember { mutableStateOf<String?>(null) }
    var countdownSec by remember { mutableIntStateOf(115) }
    var otpExpired by remember { mutableStateOf(false) }

    var fullName by remember { mutableStateOf("امیرحسین رضایی") }
    var accountType by remember { mutableStateOf("نصاب و پیمانکار همکار") }

    LaunchedEffect(step, countdownSec) {
        if (step == 1 && countdownSec > 0) {
            delay(1000)
            countdownSec -= 1
            if (countdownSec == 0) otpExpired = true
        }
    }

    Scaffold(
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "بازگشت")
                }
                TextButton(onClick = onBack) {
                    Text("ادامه به‌عنوان مهمان")
                }
            }
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
                .padding(IraniyaraghSpacing.xl),
            verticalArrangement = Arrangement.spacedBy(IraniyaraghSpacing.lg),
        ) {
            IraniyaraghLogo(showSubtitle = true)

            if (vm.authExpiredPrompt) {
                Surface(
                    shape = MaterialTheme.shapes.small,
                    color = brandColors.warningContainer,
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = brandColors.warning)
                        Text(
                            "نشست قبلی شما منقضی شده است. برای بازیابی سبد و سفارش‌ها مجدداً با شماره موبایل وارد شوید.",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            }

            when (step) {
                0 -> {
                    Text("ورود یا عضویت در ایرانی یراق", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text(
                        "شماره موبایل خود را وارد کنید. مرور کالاها و محاسبه قیمت درب اختصاصی بدون ورود هم آزاد است.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    OutlinedTextField(
                        value = mobileInput,
                        onValueChange = {
                            mobileInput = it.toAsciiDigits().filter { c -> c.isDigit() }.take(11)
                            mobileError = null
                        },
                        label = { Text("شماره تلفن همراه (مثال: 09123456789)") },
                        leadingIcon = { Icon(Icons.Outlined.PhoneAndroid, contentDescription = null) },
                        isError = mobileError != null,
                        supportingText = mobileError?.let { { Text(it) } },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Button(
                        onClick = {
                            if (isValidIranianMobile(mobileInput)) {
                                countdownSec = 115
                                otpExpired = false
                                otpInput = ""
                                otpError = null
                                step = 1
                            } else {
                                mobileError = "لطفاً یک شماره موبایل معتبر ایرانی (شروع با 09 و ۱۱ رقم) وارد کنید."
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                    ) {
                        Text("دریافت کد تایید پیامکی")
                    }
                }

                1 -> {
                    Text("تایید کد پیامکی", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text(
                        "کد ۵ رقمی به شماره ${mobileInput.toPersianDigits()} ارسال شد (کد آزمایشی صحیح: ۱۲۳۴۵).",
                        style = MaterialTheme.typography.bodyMedium,
                    )

                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = brandColors.infoContainer,
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Outlined.Sms, contentDescription = null, tint = brandColors.info, modifier = Modifier.size(18.dp))
                                Text("تکمیل خودکار پیامک فعال است", style = MaterialTheme.typography.labelMedium)
                            }
                            TextButton(onClick = {
                                otpInput = "12345"
                                otpError = null
                                otpExpired = false
                            }) {
                                Text("درج خودکار ۱۲۳۴۵")
                            }
                        }
                    }

                    OutlinedTextField(
                        value = otpInput,
                        onValueChange = {
                            otpInput = it.toAsciiDigits().filter { c -> c.isDigit() }.take(5)
                            otpError = null
                        },
                        label = { Text("کد ۵ رقمی") },
                        textStyle = MaterialTheme.typography.headlineSmall.copy(textAlign = TextAlign.Center),
                        isError = otpError != null || otpExpired,
                        supportingText = {
                            when {
                                otpExpired -> Text("کد تایید منقضی شده است؛ لطفاً درخواست ارسال مجدد بدهید.")
                                otpError != null -> Text(otpError!!)
                            }
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        val min = countdownSec / 60
                        val sec = countdownSec % 60
                        Text(
                            text = if (otpExpired) "زمان کد به پایان رسید" else "ارسال مجدد تا ${min.toPersian()}:${sec.toString().padStart(2, '0').toPersianDigits()}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row {
                            TextButton(onClick = {
                                countdownSec = 0
                                otpExpired = true
                            }) {
                                Text("تست انقضا", style = MaterialTheme.typography.labelSmall)
                            }
                            TextButton(
                                enabled = otpExpired || countdownSec < 95,
                                onClick = {
                                    countdownSec = 115
                                    otpExpired = false
                                    otpError = null
                                },
                            ) {
                                Text("ارسال مجدد کد")
                            }
                        }
                    }

                    Button(
                        onClick = {
                            when {
                                otpExpired -> otpError = "کد واردشده منقضی شده است"
                                otpInput == "12345" -> step = 2
                                else -> otpError = "کد تایید نادرست است (کد صحیح: ۱۲۳۴۵)"
                            }
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                    ) {
                        Text("تایید و ادامه")
                    }
                    OutlinedButton(onClick = { step = 0 }, modifier = Modifier.fillMaxWidth()) {
                        Text("تغییر شماره موبایل")
                    }
                }

                2 -> {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Icon(Icons.Outlined.MarkEmailRead, contentDescription = null, tint = brandColors.success)
                        Text("تکمیل پروفایل کاربری", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    }
                    OutlinedTextField(
                        value = fullName,
                        onValueChange = { fullName = it },
                        label = { Text("نام و نام خانوادگی یا نام کارگاه") },
                        modifier = Modifier.fillMaxWidth(),
                    )
                    Text("نوع فعالیت شما در ایرانی یراق", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    listOf("مشتری عادی", "نصاب و پیمانکار همکار", "طراح داخلی / معمار").forEach { role ->
                        val sel = accountType == role
                        Surface(
                            onClick = { accountType = role },
                            shape = MaterialTheme.shapes.small,
                            color = if (sel) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, if (sel) MaterialTheme.colorScheme.primary else brandColors.cardBorder),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(role, modifier = Modifier.padding(12.dp), style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                    Button(
                        onClick = {
                            vm.completeOtpLogin(mobileInput, fullName, accountType)
                            onAuthSuccess()
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                    ) {
                        Text("ورود به حساب کاربری")
                    }
                }
            }
        }
    }
}
