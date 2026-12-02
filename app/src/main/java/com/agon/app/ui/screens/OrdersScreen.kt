package com.agon.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.Architecture
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.LocalShipping
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.agon.app.data.CatalogRepository
import com.agon.app.data.CustomDoorOrder
import com.agon.app.data.CustomDoorStage
import com.agon.app.data.OrderStatus
import com.agon.app.data.formatToman
import com.agon.app.data.toPersian
import com.agon.app.ui.components.EmptyStateCard
import com.agon.app.ui.theme.IraniyaraghSpacing
import com.agon.app.ui.theme.IraniyaraghTheme
import com.agon.app.viewmodel.AppViewModel

@Composable
fun OrdersScreen(
    vm: AppViewModel,
    initialTab: Int = 0,
    onBack: () -> Unit,
    onNavigateToOrderDetail: (String) -> Unit,
    onNavigateToNewCustomDoor: () -> Unit,
) {
    var activeTab by remember { mutableIntStateOf(initialTab.coerceIn(0, 1)) }
    val brandColors = IraniyaraghTheme.brandColors

    Scaffold(
        topBar = {
            Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 1.dp) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "بازگشت")
                        }
                        Text("سفارش‌ها و پیگیری مرسوله", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    TabRow(selectedTabIndex = activeTab) {
                        Tab(
                            selected = activeTab == 0,
                            onClick = { activeTab = 0 },
                            text = { Text("سفارش‌های کالا (${vm.orders.size.toPersian()})") },
                        )
                        Tab(
                            selected = activeTab == 1,
                            onClick = { activeTab = 1 },
                            text = { Text("درب اختصاصی (${vm.customDoorOrders.size.toPersian()})") },
                        )
                    }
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
            if (activeTab == 0) {
                if (vm.orders.isEmpty()) {
                    item {
                        EmptyStateCard(
                            icon = Icons.Outlined.Inventory2,
                            title = "هنوز سفارشی ثبت نشده است",
                            description = "سفارش‌های یراق‌آلات شما پس از ثبت در این بخش نمایش داده می‌شوند.",
                        )
                    }
                } else {
                    items(vm.orders, key = { it.id }) { order ->
                        val statusColor = when (order.status) {
                            OrderStatus.DELIVERED -> brandColors.success
                            OrderStatus.SHIPPED -> MaterialTheme.colorScheme.primary
                            OrderStatus.CANCELLED -> MaterialTheme.colorScheme.error
                            else -> brandColors.warning
                        }
                        Surface(
                            onClick = { onNavigateToOrderDetail(order.id) },
                            shape = MaterialTheme.shapes.medium,
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, brandColors.cardBorder),
                        ) {
                            Column(modifier = Modifier.padding(IraniyaraghSpacing.md), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text(order.orderNumber, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                    Surface(shape = RoundedCornerShape(6.dp), color = statusColor.copy(alpha = 0.14f)) {
                                        Text(
                                            text = order.status.labelFa,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = statusColor,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        )
                                    }
                                }
                                Text("تاریخ ثبت: ${order.dateFa} • ${order.items.size.toPersian()} قلم کالا", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    order.items.take(4).forEach { line ->
                                        Image(
                                            painter = painterResource(line.imageRes),
                                            contentDescription = line.titleFa,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier
                                                .size(46.dp)
                                                .clip(RoundedCornerShape(6.dp)),
                                        )
                                    }
                                }
                                HorizontalDivider()
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                    Text("مبلغ کل:", style = MaterialTheme.typography.bodySmall)
                                    Text(formatToman(order.totalPaidToman), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                                }
                            }
                        }
                    }
                }
            } else {
                item {
                    OutlinedButton(onClick = onNavigateToNewCustomDoor, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Outlined.Architecture, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("ثبت سفارش جدید درب فرملکس / دکوفیکس")
                    }
                }
                items(vm.customDoorOrders, key = { it.id }) { cdOrder ->
                    CustomDoorOrderCard(
                        order = cdOrder,
                        onSimulateQuote = { vm.simulateQuoteIssued(cdOrder.id) },
                        onApproveQuote = { vm.approveCustomDoorQuote(cdOrder.id) },
                        onSettle = { vm.settleCustomDoorOrder(cdOrder.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun CustomDoorOrderCard(
    order: CustomDoorOrder,
    onSimulateQuote: () -> Unit,
    onApproveQuote: () -> Unit,
    onSettle: () -> Unit,
) {
    val brandColors = IraniyaraghTheme.brandColors
    val glassName = CatalogRepository.glassOptions.find { it.id == order.config.glassId }?.nameFa ?: ""
    val profileName = CatalogRepository.profileColors.find { it.id == order.config.profileColorId }?.nameFa ?: ""
    val progress = (order.stage.stepIndex + 1).toFloat() / CustomDoorStage.entries.size.toFloat()

    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, brandColors.cardBorder),
    ) {
        Column(modifier = Modifier.padding(IraniyaraghSpacing.lg), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text("${order.config.doorType.titleFa} • ${order.orderNumber}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Text(order.createdDateFa, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Text(
                text = "ابعاد: ${order.config.widthMm.toPersian()}×${order.config.heightMm.toPersian()} میلی‌متر • ${order.config.quantity.toPersian()} لنگه",
                style = MaterialTheme.typography.bodySmall,
            )
            Text(
                text = "$glassName • پروفیل $profileName",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape),
                color = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = "وضعیت فعلی: ${order.stage.labelFa}",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )
            if (order.quotationNoteFa != null) {
                Text(order.quotationNoteFa, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            HorizontalDivider()
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(
                    text = if (order.serverQuotedTotalToman != null) "مبلغ پیش‌فاکتور قطعی:" else "برآورد اولیه:",
                    style = MaterialTheme.typography.bodySmall,
                )
                Text(
                    text = formatToman(order.serverQuotedTotalToman ?: order.estimatedTotalToman),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            Text("زمان‌بندی تحویل: ${order.deliveryEstimateFa}", style = MaterialTheme.typography.labelSmall, color = brandColors.bronze)

            // Interactive stage actions
            when (order.stage) {
                CustomDoorStage.SUBMITTED -> {
                    OutlinedButton(onClick = onSimulateQuote, modifier = Modifier.fillMaxWidth()) {
                        Text("شبیه‌سازی صدور پیش‌فاکتور از سرور")
                    }
                }
                CustomDoorStage.QUOTED -> {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(onClick = onApproveQuote, modifier = Modifier.weight(1f)) {
                            Text("تایید پیش‌فاکتور")
                        }
                        OutlinedButton(onClick = onSettle, modifier = Modifier.weight(1f)) {
                            Text("تایید و تسویه مستقیم")
                        }
                    }
                }
                CustomDoorStage.APPROVED -> {
                    Button(onClick = onSettle, modifier = Modifier.fillMaxWidth()) {
                        Text("پرداخت و شروع تولید")
                    }
                }
                else -> Unit
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OrderDetailScreen(
    orderId: String,
    vm: AppViewModel,
    onBack: () -> Unit,
    onNavigateToInvoices: () -> Unit,
    onNavigateToCart: () -> Unit,
) {
    val order = vm.orders.find { it.id == orderId } ?: vm.orders.firstOrNull()
    val brandColors = IraniyaraghTheme.brandColors
    var showReturnSheet by remember { mutableStateOf(false) }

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
                    Text(
                        text = "جزئیات سفارش ${order?.orderNumber ?: ""}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }
        }
    ) { innerPadding ->
        if (order == null) {
            Box(Modifier.fillMaxSize().padding(innerPadding), contentAlignment = Alignment.Center) {
                Text("سفارش یافت نشد")
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .background(MaterialTheme.colorScheme.background),
                contentPadding = PaddingValues(IraniyaraghSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(IraniyaraghSpacing.md),
            ) {
                // Visual Order Timeline
                item {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, brandColors.cardBorder),
                    ) {
                        Column(modifier = Modifier.padding(IraniyaraghSpacing.lg), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Text("وضعیت و مراحل ارسال", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            order.timelineSteps.forEach { (stepName, done) ->
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Icon(
                                        imageVector = if (done) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                                        contentDescription = null,
                                        tint = if (done) brandColors.success else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(20.dp),
                                    )
                                    Text(
                                        text = stepName,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (done) FontWeight.SemiBold else FontWeight.Normal,
                                    )
                                }
                            }
                            if (order.trackingCode != null) {
                                Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(10.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Icon(Icons.Outlined.LocalShipping, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                            Text("کد رهگیری مرسوله:", style = MaterialTheme.typography.labelMedium)
                                        }
                                        Text(order.trackingCode, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }

                // Delivery & Payment Info
                item {
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, brandColors.cardBorder),
                    ) {
                        Column(modifier = Modifier.padding(IraniyaraghSpacing.lg), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("اطلاعات تحویل و پرداخت", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text("آدرس: ${order.addressSummaryFa}", style = MaterialTheme.typography.bodySmall)
                            Text("روش ارسال: ${order.shippingMethodFa}", style = MaterialTheme.typography.bodySmall)
                            Text("روش پرداخت: ${order.paymentMethodFa}", style = MaterialTheme.typography.bodySmall)
                            HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp))
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("جمع پرداختی:")
                                Text(formatToman(order.totalPaidToman), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }

                // Item Breakdown
                item {
                    Text("اقلام سفارش (${order.items.size.toPersian()})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                }
                items(order.items) { line ->
                    Surface(
                        shape = MaterialTheme.shapes.medium,
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, brandColors.cardBorder),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Image(
                                painter = painterResource(line.imageRes),
                                contentDescription = line.titleFa,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(RoundedCornerShape(8.dp)),
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(line.titleFa, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text("${line.variantFa} • تعداد: ${line.quantity.toPersian()}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(formatToman(line.unitPriceToman * line.quantity), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        }
                    }
                }

                // Actions: Reorder, Invoice, Cancel, Return
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = {
                                    vm.reorderItems(order)
                                    onNavigateToCart()
                                },
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Outlined.Replay, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("سفارش مجدد")
                            }
                            OutlinedButton(
                                onClick = onNavigateToInvoices,
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Icons.Outlined.ReceiptLong, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(6.dp))
                                Text("مشاهده فاکتور")
                            }
                        }
                        if (order.status == OrderStatus.PROCESSING) {
                            TextButton(onClick = { vm.cancelOrder(order.id) }, modifier = Modifier.fillMaxWidth()) {
                                Text("لغو سفارش (پیش از ارسال)", color = MaterialTheme.colorScheme.error)
                            }
                        } else if (order.status == OrderStatus.DELIVERED || order.status == OrderStatus.SHIPPED) {
                            OutlinedButton(onClick = { showReturnSheet = true }, modifier = Modifier.fillMaxWidth()) {
                                Text("ثبت درخواست مرجوعی کالا")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showReturnSheet && order != null) {
        ModalBottomSheet(
            onDismissRequest = { showReturnSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        ) {
            var reason by remember { mutableStateOf("عدم تطابق سایز یا ابعاد فنی در پروژه") }
            Column(modifier = Modifier.padding(IraniyaraghSpacing.lg), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("ثبت درخواست مرجوعی برای ${order.orderNumber}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                OutlinedTextField(
                    value = reason,
                    onValueChange = { reason = it },
                    label = { Text("دلیل مرجوعی") },
                    minLines = 2,
                    modifier = Modifier.fillMaxWidth(),
                )
                Button(
                    onClick = {
                        vm.submitReturnRequest(
                            orderNumber = order.orderNumber,
                            productTitle = order.items.firstOrNull()?.titleFa ?: "اقلام سفارش",
                            reason = reason,
                            amount = order.totalPaidToman,
                        )
                        showReturnSheet = false
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("ثبت درخواست مرجوعی")
                }
                Spacer(Modifier.height(12.dp))
            }
        }
    }
}
