package com.agon.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.AddLocationAlt
import androidx.compose.material.icons.outlined.Cancel
import androidx.compose.material.icons.outlined.HourglassTop
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.agon.app.data.Address
import com.agon.app.data.NetworkStatus
import com.agon.app.data.PaymentFlowState
import com.agon.app.data.formatToman
import com.agon.app.data.toPersian
import com.agon.app.data.toPersianDigits
import com.agon.app.ui.components.StepBadge
import com.agon.app.ui.theme.IraniyaraghSpacing
import com.agon.app.ui.theme.IraniyaraghTheme
import com.agon.app.viewmodel.AppViewModel

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun CheckoutScreen(
    vm: AppViewModel,
    onBack: () -> Unit,
    onNavigateToAuth: () -> Unit,
    onOrderCompletedGoOrders: () -> Unit,
    onReturnToCart: () -> Unit,
) {
    val brandColors = IraniyaraghTheme.brandColors
    var checkoutStep by remember { mutableIntStateOf(0) }
    var showAddressSheet by remember { mutableStateOf(false) }
    var editingAddress by remember { mutableStateOf<Address?>(null) }

    val paymentState = vm.paymentFlowState
    val isOffline = vm.networkStatus == NetworkStatus.OFFLINE

    Scaffold(
        topBar = {
            Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        IconButton(onClick = {
                            vm.resetPaymentState()
                            onBack()
                        }) {
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "بازگشت")
                        }
                        Text("تکمیل خرید و پرداخت امن", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.size(48.dp))
                    }
                    if (paymentState == PaymentFlowState.IDLE) {
                        val labels = listOf("گیرنده و آدرس", "نحوه ارسال", "بازبینی و پرداخت")
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = IraniyaraghSpacing.xl, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            labels.forEachIndexed { idx, lbl ->
                                StepBadge(
                                    number = idx + 1,
                                    label = lbl,
                                    active = checkoutStep == idx,
                                    completed = checkoutStep > idx,
                                    onClick = { if (idx <= checkoutStep) checkoutStep = idx },
                                )
                            }
                        }
                    }
                    HorizontalDivider()
                }
            }
        },
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background),
        ) {
            when (paymentState) {
                PaymentFlowState.HANDOFF_GATEWAY -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(IraniyaraghSpacing.xl),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        CircularProgressIndicator()
                        Spacer(Modifier.height(16.dp))
                        Text("در حال ارتباط امن با درگاه پرداخت شاپرک...", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "پس از بازگشت از درگاه بانکی، نتیجه تراکنش به‌صورت مستقیم از سرور ایرانی یراق استعلام و تایید می‌شود.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }

                PaymentFlowState.VERIFIED_SUCCESS -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(IraniyaraghSpacing.xl),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Surface(
                            shape = MaterialTheme.shapes.large,
                            color = brandColors.successContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(IraniyaraghSpacing.xl),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = brandColors.success, modifier = Modifier.size(56.dp))
                                Text("پرداخت تایید و سفارش ثبت شد", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                                Text("شماره سفارش: ${vm.lastCompletedOrderNumber ?: "-"}", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                                Text("کد پیگیری بانکی: ${vm.lastPaymentRefCode ?: "-"}", style = MaterialTheme.typography.bodyMedium)
                                Spacer(Modifier.height(6.dp))
                                Button(
                                    onClick = {
                                        vm.resetPaymentState()
                                        onOrderCompletedGoOrders()
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text("پیگیری سفارش و دریافت فاکتور")
                                }
                            }
                        }
                    }
                }

                PaymentFlowState.PENDING_VERIFICATION -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(IraniyaraghSpacing.xl),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Surface(
                            shape = MaterialTheme.shapes.large,
                            color = brandColors.warningContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(IraniyaraghSpacing.xl),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(Icons.Outlined.HourglassTop, contentDescription = null, tint = brandColors.warning, modifier = Modifier.size(48.dp))
                                Text("تراکنش در انتظار تایید نهایی بانک است", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                Text(
                                    "پرداخت شما هنوز از سوی شبکه بانکی نهایی نشده است. تا زمان تایید سرور، سفارش قطعی تلقی نمی‌شود. کد ارجاع: ${vm.lastPaymentRefCode ?: "-"}",
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                                Button(
                                    onClick = { vm.verifyPendingPayment() },
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text("استعلام مجدد وضعیت پرداخت")
                                }
                                OutlinedButton(
                                    onClick = { vm.resetPaymentState() },
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text("بازگشت به صفحه پرداخت")
                                }
                            }
                        }
                    }
                }

                PaymentFlowState.FAILED_OR_CANCELLED -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(IraniyaraghSpacing.xl),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Surface(
                            shape = MaterialTheme.shapes.large,
                            color = MaterialTheme.colorScheme.errorContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(IraniyaraghSpacing.xl),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Icon(Icons.Outlined.Cancel, contentDescription = null, tint = MaterialTheme.colorScheme.error, modifier = Modifier.size(48.dp))
                                Text("پرداخت ناموفق یا لغو شده", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                Text(
                                    "تراکنش از سوی کاربر لغو شد یا از درگاه بانکی تایید نشد. در صورت کسر وجه، مبلغ ظرف ۷۲ ساعت به‌صورت خودکار به حساب شما بازمی‌گردد.",
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                                Button(
                                    onClick = { vm.startGatewayHandoff(PaymentFlowState.VERIFIED_SUCCESS) },
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text("تلاش مجدد برای پرداخت")
                                }
                                OutlinedButton(
                                    onClick = { vm.resetPaymentState() },
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text("تغییر روش پرداخت")
                                }
                            }
                        }
                    }
                }

                PaymentFlowState.PRICE_OR_STOCK_CHANGED -> {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(IraniyaraghSpacing.xl),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                    ) {
                        Surface(
                            shape = MaterialTheme.shapes.large,
                            color = brandColors.warningContainer,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.padding(IraniyaraghSpacing.xl),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Icon(Icons.Outlined.WarningAmber, contentDescription = null, tint = brandColors.warning)
                                    Text("تغییر موجودی یا قیمت پیش از پرداخت", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                }
                                Text(
                                    "در حین بررسی نهایی انبار، قیمت یا موجودی یکی از اقلام سبد خرید تغییر کرد. لطفاً سبد خرید خود را بازبینی و تایید کنید.",
                                    style = MaterialTheme.typography.bodyMedium,
                                )
                                Button(
                                    onClick = {
                                        vm.resetPaymentState()
                                        onReturnToCart()
                                    },
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text("بازگشت و بررسی سبد خرید")
                                }
                            }
                        }
                    }
                }

                PaymentFlowState.IDLE -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(IraniyaraghSpacing.lg),
                        verticalArrangement = Arrangement.spacedBy(IraniyaraghSpacing.md),
                    ) {
                        if (!vm.userProfile.isLoggedIn) {
                            item {
                                Surface(
                                    shape = MaterialTheme.shapes.medium,
                                    color = brandColors.infoContainer,
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text("برای استفاده از اعتبار حساب و پیگیری خودکار، وارد شوید.", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                        TextButton(onClick = onNavigateToAuth) { Text("ورود با موبایل") }
                                    }
                                }
                            }
                        }

                        when (checkoutStep) {
                            0 -> {
                                item {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text("انتخاب آدرس تحویل", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                        TextButton(onClick = {
                                            editingAddress = null
                                            showAddressSheet = true
                                        }) {
                                            Icon(Icons.Outlined.AddLocationAlt, contentDescription = null, modifier = Modifier.size(18.dp))
                                            Text(" آدرس جدید")
                                        }
                                    }
                                }
                                vm.addresses.forEach { addr ->
                                    item(key = addr.id) {
                                        val selected = vm.checkoutAddressId == addr.id
                                        Surface(
                                            onClick = { vm.checkoutAddressId = addr.id },
                                            shape = MaterialTheme.shapes.medium,
                                            color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surface,
                                            border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) MaterialTheme.colorScheme.primary else brandColors.cardBorder),
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(12.dp),
                                                verticalAlignment = Alignment.Top,
                                            ) {
                                                RadioButton(selected = selected, onClick = { vm.checkoutAddressId = addr.id })
                                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                        Text(addr.titleFa, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                                        TextButton(onClick = {
                                                            editingAddress = addr
                                                            showAddressSheet = true
                                                        }) { Text("ویرایش") }
                                                    }
                                                    Text("${addr.provinceFa}، ${addr.cityFa}، ${addr.fullAddressFa}", style = MaterialTheme.typography.bodySmall)
                                                    Text("گیرنده: ${addr.recipientNameFa} • ${addr.mobile.toPersianDigits()} • کدپستی: ${addr.postalCode.toPersianDigits()}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                }
                                            }
                                        }
                                    }
                                }
                                item {
                                    Button(
                                        onClick = { checkoutStep = 1 },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp),
                                    ) {
                                        Text("تایید آدرس و انتخاب روش ارسال")
                                    }
                                }
                            }

                            1 -> {
                                item {
                                    Text("روش ارسال و زمان تحویل", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                }
                                val shippingOptions = listOf(
                                    Triple("express_tehran", "پیک اختصاصی ایرانی یراق (تهران و حومه)", "ارسال همان‌روز یا فردا • رایگان برای خرید بالای ۱۰ میلیون"),
                                    Triple("tipax", "باربری تخصصی و تیپاکس (سراسر ایران)", "تحویل ۲ تا ۴ روز کاری • بسته‌بندی ایمن کارگاهی"),
                                    Triple("pickup_warehouse", "تحویل حضوری از انبار مرکزی شوش / چهاردانگه", "بدون هزینه ارسال • آماده تحویل ۲ ساعت پس از ثبت"),
                                )
                                shippingOptions.forEach { (id, title, desc) ->
                                    item(key = id) {
                                        val selected = vm.checkoutShippingId == id
                                        Surface(
                                            onClick = { vm.checkoutShippingId = id },
                                            shape = MaterialTheme.shapes.medium,
                                            color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f) else MaterialTheme.colorScheme.surface,
                                            border = BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.primary else brandColors.cardBorder),
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(12.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                            ) {
                                                RadioButton(selected = selected, onClick = { vm.checkoutShippingId = id })
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                                    Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                }
                                                Icon(Icons.Outlined.LocalShipping, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                            }
                                        }
                                    }
                                }
                                item {
                                    Text("انتخاب بازه زمانی تحویل (تقویم شمسی)", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Spacer(Modifier.height(6.dp))
                                    val slots = listOf(
                                        "یکشنبه ۹ آذر • بازه ۹ تا ۱۳",
                                        "یکشنبه ۹ آذر • بازه ۱۴ تا ۱۸",
                                        "دوشنبه ۱۰ آذر • بازه ۹ تا ۱۳",
                                    )
                                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        slots.forEach { slot ->
                                            val sel = vm.checkoutDeliverySlotFa == slot
                                            Surface(
                                                onClick = { vm.checkoutDeliverySlotFa = slot },
                                                shape = RoundedCornerShape(8.dp),
                                                color = if (sel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surface,
                                                border = BorderStroke(1.dp, brandColors.cardBorder),
                                            ) {
                                                Text(
                                                    text = slot,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = if (sel) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurface,
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                                item {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(onClick = { checkoutStep = 0 }, modifier = Modifier.weight(1f)) { Text("مرحله قبل") }
                                        Button(onClick = { checkoutStep = 2 }, modifier = Modifier.weight(2f)) { Text("ادامه به بازبینی و پرداخت") }
                                    }
                                }
                            }

                            2 -> {
                                item {
                                    Text("بازبینی نهایی و انتخاب روش پرداخت", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                                }
                                // Credit toggle if eligible
                                if (vm.userProfile.isLoggedIn && vm.userProfile.availableCreditToman > 0) {
                                    item {
                                        Surface(
                                            shape = MaterialTheme.shapes.medium,
                                            color = brandColors.bronzeContainer,
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(14.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween,
                                            ) {
                                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.weight(1f)) {
                                                    Icon(Icons.Outlined.AccountBalanceWallet, contentDescription = null, tint = brandColors.onBronzeContainer)
                                                    Column {
                                                        Text("استفاده از اعتبار حساب کاربری", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                                        Text("اعتبار قابل استفاده: ${formatToman(vm.userProfile.availableCreditToman)}", style = MaterialTheme.typography.bodySmall)
                                                    }
                                                }
                                                Switch(checked = vm.checkoutUseCredit, onCheckedChange = { vm.checkoutUseCredit = it })
                                            }
                                        }
                                    }
                                }

                                // Payment methods
                                val methods = listOf(
                                    Triple("shaparak", "درگاه پرداخت آنلاین شاپرک", "پرداخت امن با کلیه کارت‌های عضو شتاب"),
                                    Triple("invoice_pro", "پرداخت پس از تایید پیش‌فاکتور همکار", "ویژه پیمانکاران و سفارش‌های عمده"),
                                )
                                methods.forEach { (id, title, desc) ->
                                    item(key = id) {
                                        val selected = vm.checkoutPaymentMethodId == id
                                        Surface(
                                            onClick = { vm.checkoutPaymentMethodId = id },
                                            shape = MaterialTheme.shapes.medium,
                                            color = MaterialTheme.colorScheme.surface,
                                            border = BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.primary else brandColors.cardBorder),
                                        ) {
                                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                                RadioButton(selected = selected, onClick = { vm.checkoutPaymentMethodId = id })
                                                Column(Modifier.weight(1f)) {
                                                    Text(title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                                    Text(desc, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                }
                                                Icon(Icons.Outlined.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                            }
                                        }
                                    }
                                }

                                // Order Totals
                                item {
                                    Surface(
                                        shape = MaterialTheme.shapes.medium,
                                        color = MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(1.dp, brandColors.cardBorder),
                                    ) {
                                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                Text("تعداد اقلام")
                                                Text("${vm.cartItems.size.toPersian()} قلم")
                                            }
                                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                Text("بازه ارسال")
                                                Text(vm.checkoutDeliverySlotFa, style = MaterialTheme.typography.bodySmall)
                                            }
                                            HorizontalDivider()
                                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                Text("مبلغ قابل پرداخت:", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                                Text(
                                                    formatToman(vm.cartFinalTotal(includeCredit = vm.checkoutUseCredit)),
                                                    style = MaterialTheme.typography.titleLarge,
                                                    fontWeight = FontWeight.Bold,
                                                    color = MaterialTheme.colorScheme.primary,
                                                )
                                            }
                                        }
                                    }
                                }

                                // Action + Simulated Payment Outcome Controls for Prototype Verification
                                item {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Button(
                                            onClick = { vm.startGatewayHandoff(PaymentFlowState.VERIFIED_SUCCESS) },
                                            enabled = !isOffline,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(50.dp),
                                        ) {
                                            Text(if (isOffline) "پرداخت در حالت آفلاین غیرفعال است" else "انتقال به درگاه و پرداخت نهایی")
                                        }

                                        Text(
                                            text = "شبیه‌ساز سناریوهای بازگشت از درگاه بانکی:",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                            OutlinedButton(onClick = { vm.startGatewayHandoff(PaymentFlowState.PENDING_VERIFICATION) }, enabled = !isOffline) {
                                                Text("در انتظار تایید", style = MaterialTheme.typography.labelSmall)
                                            }
                                            OutlinedButton(onClick = { vm.startGatewayHandoff(PaymentFlowState.FAILED_OR_CANCELLED) }, enabled = !isOffline) {
                                                Text("تراکنش ناموفق/لغو", style = MaterialTheme.typography.labelSmall)
                                            }
                                            OutlinedButton(onClick = { vm.startGatewayHandoff(PaymentFlowState.PRICE_OR_STOCK_CHANGED) }, enabled = !isOffline) {
                                                Text("تغییر قیمت/موجودی", style = MaterialTheme.typography.labelSmall)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    // Add / Edit Address ModalBottomSheet
    if (showAddressSheet) {
        ModalBottomSheet(
            onDismissRequest = { showAddressSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        ) {
            var title by remember { mutableStateOf(editingAddress?.titleFa ?: "") }
            var recipient by remember { mutableStateOf(editingAddress?.recipientNameFa ?: vm.userProfile.fullNameFa) }
            var mobile by remember { mutableStateOf(editingAddress?.mobile ?: vm.userProfile.mobile) }
            var city by remember { mutableStateOf(editingAddress?.cityFa ?: "تهران") }
            var fullAddr by remember { mutableStateOf(editingAddress?.fullAddressFa ?: "") }
            var postal by remember { mutableStateOf(editingAddress?.postalCode ?: "") }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(IraniyaraghSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Text(if (editingAddress == null) "ثبت آدرس جدید" else "ویرایش آدرس", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("عنوان (مثلاً کارگاه، منزل)") }, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = recipient, onValueChange = { recipient = it }, label = { Text("نام و نام خانوادگی تحویل‌گیرنده") }, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = mobile, onValueChange = { mobile = it }, label = { Text("شماره موبایل") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone), modifier = Modifier.weight(1f))
                    OutlinedTextField(value = city, onValueChange = { city = it }, label = { Text("شهر") }, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(value = fullAddr, onValueChange = { fullAddr = it }, label = { Text("نشانی دقیق پستی") }, minLines = 2, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = postal, onValueChange = { postal = it }, label = { Text("کد پستی ۱۰ رقمی") }, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number), modifier = Modifier.fillMaxWidth())
                Button(
                    onClick = {
                        if (title.isNotBlank() && fullAddr.isNotBlank()) {
                            vm.saveAddress(
                                Address(
                                    id = editingAddress?.id ?: "addr_${System.currentTimeMillis()}",
                                    titleFa = title,
                                    recipientNameFa = recipient,
                                    mobile = mobile,
                                    provinceFa = city,
                                    cityFa = city,
                                    fullAddressFa = fullAddr,
                                    postalCode = postal.ifBlank { "1111111111" },
                                    isDefault = true,
                                )
                            )
                            showAddressSheet = false
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                ) {
                    Text("ذخیره آدرس")
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}
