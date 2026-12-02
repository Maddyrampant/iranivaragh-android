package com.agon.app.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Devices
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.agon.app.data.NetworkStatus
import com.agon.app.data.ThemeMode
import com.agon.app.data.toPersianDigits
import com.agon.app.ui.components.IraniyaraghLogo
import com.agon.app.ui.theme.IraniyaraghSpacing
import com.agon.app.ui.theme.IraniyaraghTheme
import com.agon.app.viewmodel.AppViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    vm: AppViewModel,
    onBack: () -> Unit,
    onTriggerAuthScreen: () -> Unit,
) {
    val brandColors = IraniyaraghTheme.brandColors
    var showUpdateDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "بازگشت")
                    }
                    Text("تنظیمات و مدیریت نشست", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(IraniyaraghSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(IraniyaraghSpacing.md),
        ) {
            // Theme Mode
            item {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, brandColors.cardBorder),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("پوسته و ظاهر اپلیکیشن", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ThemeMode.entries.forEach { mode ->
                                FilterChip(
                                    selected = vm.themeMode == mode,
                                    onClick = { vm.updateTheme(mode) },
                                    label = { Text(mode.labelFa) },
                                )
                            }
                        }
                    }
                }
            }

            // Notification Preferences
            item {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, brandColors.cardBorder),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("تنظیمات اعلان‌ها", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        SettingSwitchRow("اعلان وضعیت سفارش و ارسال", vm.pushOrdersEnabled) { vm.pushOrdersEnabled = it }
                        SettingSwitchRow("اعلان پیش‌فاکتور و تولید درب اختصاصی", vm.pushCustomDoorEnabled) { vm.pushCustomDoorEnabled = it }
                        SettingSwitchRow("تخفیف‌های کارگاهی و جشنواره‌ها", vm.pushPromosEnabled) { vm.pushPromosEnabled = it }
                        SettingSwitchRow("پیامک اطلاع‌رسانی تحویل پیک", vm.smsAlertsEnabled) { vm.smsAlertsEnabled = it }
                    }
                }
            }

            // Saved Addresses Summary
            item {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, brandColors.cardBorder),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Outlined.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("آدرس‌های ثبت‌شده", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        vm.addresses.forEach { addr ->
                            Text("• ${addr.titleFa}: ${addr.cityFa}، ${addr.fullAddressFa}", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }

            // Active Devices & Session Management
            item {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, brandColors.cardBorder),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Outlined.Devices, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Text("دستگاه‌ها و نشست‌های فعال", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        }
                        vm.sessions.forEach { s ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(s.deviceNameFa, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                                    Text("${s.locationFa} • ${s.lastActiveFa}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                if (!s.isCurrent) {
                                    TextButton(onClick = { vm.revokeSession(s.id) }) {
                                        Text("لغو نشست", color = MaterialTheme.colorScheme.error)
                                    }
                                }
                            }
                        }
                        HorizontalDivider()
                        OutlinedButton(
                            onClick = {
                                vm.triggerExpiredSessionDemo()
                                onTriggerAuthScreen()
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("شبیه‌سازی انقضای نشست و بازیابی ورود")
                        }
                    }
                }
            }

            // Network & UI States Prototype Lab
            item {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, brandColors.cardBorder),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("وضعیت اتصال و شبیه‌ساز حالت‌های رابط کاربری", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text("برای بررسی حالت‌های آفلاین، اینترنت ضعیف و خطای سرور وضعیت شبکه را تغییر دهید:", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            NetworkStatus.entries.forEach { st ->
                                FilterChip(
                                    selected = vm.networkStatus == st,
                                    onClick = { vm.updateNetworkStatus(st) },
                                    label = { Text(st.labelFa) },
                                )
                            }
                        }
                    }
                }
            }

            // App Update Check
            item {
                Surface(
                    onClick = { showUpdateDialog = true },
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, brandColors.cardBorder),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Outlined.SystemUpdate, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Column {
                                Text("بررسی به‌روزرسانی اپلیکیشن", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("نسخه فعلی: ۳.۲.۰ (مهر ۱۴۰۵)".toPersianDigits(), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        Text("بررسی", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
    }

    if (showUpdateDialog) {
        AlertDialog(
            onDismissRequest = { showUpdateDialog = false },
            title = { Text("به‌روزرسانی اپلیکیشن ایرانی یراق") },
            text = { Text("نسخه جدید ۳.۳.۰ با بهبود نمایشگر سه‌بعدی ابعاد درب فرملکس و تسریع جستجوی فنی آماده نصب است.") },
            confirmButton = {
                Button(onClick = {
                    vm.showMessage("بسته به‌روزرسانی با موفقیت در صف دریافت قرار گرفت")
                    showUpdateDialog = false
                }) { Text("به‌روزرسانی اکنون") }
            },
            dismissButton = {
                TextButton(onClick = { showUpdateDialog = false }) { Text("بعداً") }
            },
        )
    }
}

@Composable
private fun SettingSwitchRow(label: String, checked: Boolean, onCheckedChange: (Boolean) -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
fun SupportAboutScreen(
    vm: AppViewModel,
    onBack: () -> Unit,
) {
    val brandColors = IraniyaraghTheme.brandColors
    var ticketText by remember { mutableStateOf("") }
    var expandedFaqId by remember { mutableStateOf<String?>(vm.faqs.firstOrNull()?.id) }

    Scaffold(
        topBar = {
            Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "بازگشت")
                    }
                    Text("پشتیبانی، پرسش‌های متداول و درباره ما", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(IraniyaraghSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(IraniyaraghSpacing.md),
        ) {
            // About Us Card
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, brandColors.cardBorder),
                ) {
                    Column(modifier = Modifier.padding(IraniyaraghSpacing.lg), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        IraniyaraghLogo(showSubtitle = true)
                        Text(
                            "پلتفرم تخصصی تامین یراق‌آلات کابینت، تجهیزات کمد، اکسسوری آشپزخانه و تولید سفارشی درب‌های فریم آلومینیومی فرملکس و دکوفیکس با تضمین اصالت کالا و ارسال سراسری.",
                            style = MaterialTheme.typography.bodyMedium,
                        )
                        HorizontalDivider()
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Outlined.Call, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                            Text("تلفن پشتیبانی و مشاوره فنی: ۰۲۱-۵۵۶۷۸۹۱۰ • ۰۹۱۲۰۰۰۱۲۳۴", style = MaterialTheme.typography.labelLarge)
                        }
                        Text("نشانی دفتر مرکزی: تهران، سه‌راه امین‌حضور و انبار مرکزی چهاردانگه", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            // Support Ticket Form
            item {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, brandColors.cardBorder),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("ارسال پیام یا درخواست مشاوره فنی به پشتیبانی", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        OutlinedTextField(
                            value = ticketText,
                            onValueChange = { ticketText = it },
                            label = { Text("پیام یا شماره سفارش خود را بنویسید") },
                            minLines = 3,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        Button(
                            onClick = {
                                if (ticketText.isNotBlank()) {
                                    vm.showMessage("پیام شما با کد پیگیری #SUP-409 ثبت شد؛ کارشناس با شما تماس می‌گیرد")
                                    ticketText = ""
                                }
                            },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text("ثبت پیام پشتیبانی")
                        }
                    }
                }
            }

            // FAQ Accordion
            item {
                Text("پرسش‌های متداول", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
            items(vm.faqs, key = { it.id }) { faq ->
                val expanded = expandedFaqId == faq.id
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, brandColors.cardBorder),
                    modifier = Modifier.clickable { expandedFaqId = if (expanded) null else faq.id },
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(faq.questionFa, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f))
                            Icon(if (expanded) Icons.Filled.ExpandLess else Icons.Filled.ExpandMore, contentDescription = null)
                        }
                        AnimatedVisibility(visible = expanded) {
                            Text(faq.answerFa, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(top = 8.dp))
                        }
                    }
                }
            }

            // Privacy Policy Card
            item {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text("حریم خصوصی و امنیت داده‌ها", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            "اطلاعات شماره تماس، آدرس پروژه و نقشه‌های ابعاد درب اختصاصی کاربران ایرانی یراق صرفاً برای پردازش سفارش و صدور فاکتور رسمی نگهداری شده و در اختیار اشخاص ثالث قرار نمی‌گیرد.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
        }
    }
}
