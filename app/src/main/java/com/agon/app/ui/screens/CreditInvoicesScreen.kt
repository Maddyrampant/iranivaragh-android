package com.agon.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.outlined.AccountBalanceWallet
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.PictureAsPdf
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material3.Button
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.agon.app.data.Invoice
import com.agon.app.data.formatToman
import com.agon.app.ui.components.IraniyaraghLogo
import com.agon.app.ui.theme.IraniyaraghSpacing
import com.agon.app.ui.theme.IraniyaraghTheme
import com.agon.app.viewmodel.AppViewModel

@Composable
fun CreditInvoicesScreen(
    vm: AppViewModel,
    onBack: () -> Unit,
) {
    val brandColors = IraniyaraghTheme.brandColors
    var previewInvoice by remember { mutableStateOf<Invoice?>(null) }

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
                    Text("اعتبار حساب و فاکتورهای رسمی", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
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
            // Credit Summary Card
            item {
                Surface(
                    shape = MaterialTheme.shapes.large,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Column(modifier = Modifier.padding(IraniyaraghSpacing.lg), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Icon(Icons.Outlined.AccountBalanceWallet, contentDescription = null, tint = brandColors.bronze)
                            Text("مانده اعتبار در دسترس", style = MaterialTheme.typography.labelLarge, color = Color.White.copy(alpha = 0.85f))
                        }
                        Text(
                            text = formatToman(vm.userProfile.availableCreditToman),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold,
                            color = Color.White,
                        )
                        HorizontalDivider(color = Color.White.copy(alpha = 0.2f))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("بدهی تسویه‌نشده:", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.8f))
                            Text(formatToman(vm.userProfile.outstandingBalanceToman), style = MaterialTheme.typography.titleSmall, color = Color.White, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Invoices List
            item {
                Text("فاکتورها و پیش‌فاکتورها", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
            items(vm.invoices, key = { it.id }) { inv ->
                Surface(
                    onClick = { previewInvoice = inv },
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, brandColors.cardBorder),
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Outlined.PictureAsPdf, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                Text(inv.invoiceNumber, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            }
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = if (inv.isPaid) brandColors.successContainer else brandColors.warningContainer,
                            ) {
                                Text(
                                    text = if (inv.isPaid) "تسویه‌شده" else "در انتظار تایید/پرداخت",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (inv.isPaid) brandColors.success else brandColors.warning,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                )
                            }
                        }
                        Text(inv.summaryFa, style = MaterialTheme.typography.bodySmall)
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text("تاریخ: ${inv.dateFa} • سفارش ${inv.orderNumber}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(formatToman(inv.amountToman), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }

            // Credit Transactions
            item {
                Spacer(Modifier.height(4.dp))
                Text("گردش اعتبار مالی", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
            }
            items(vm.creditTransactions, key = { it.id }) { tx ->
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, brandColors.cardBorder),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Icon(
                            imageVector = if (tx.isCreditIncrease) Icons.Outlined.ArrowDownward else Icons.Outlined.ArrowUpward,
                            contentDescription = null,
                            tint = if (tx.isCreditIncrease) brandColors.success else MaterialTheme.colorScheme.error,
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(tx.titleFa, style = MaterialTheme.typography.titleSmall)
                            Text("${tx.dateFa} • ${tx.referenceFa}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(
                            text = (if (tx.isCreditIncrease) "+ " else "- ") + formatToman(tx.amountToman),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = if (tx.isCreditIncrease) brandColors.success else MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }
        }
    }

    // Invoice PDF Preview Dialog
    if (previewInvoice != null) {
        val inv = previewInvoice!!
        Dialog(onDismissRequest = { previewInvoice = null }) {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surface,
            ) {
                Column(modifier = Modifier.padding(IraniyaraghSpacing.lg), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        IraniyaraghLogo(showSubtitle = false, compact = true)
                        Text("پیش‌نمایش PDF", style = MaterialTheme.typography.labelMedium, color = brandColors.bronze)
                    }
                    HorizontalDivider()
                    Text(if (inv.isCustomDoor) "پیش‌فاکتور رسمی درب اختصاصی" else "صورت‌حساب رسمی فروش یراق‌آلات", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("شماره سند: ${inv.invoiceNumber}", style = MaterialTheme.typography.bodySmall)
                    Text("شماره سفارش: ${inv.orderNumber} • تاریخ: ${inv.dateFa}", style = MaterialTheme.typography.bodySmall)
                    Text("شرح: ${inv.summaryFa}", style = MaterialTheme.typography.bodyMedium)
                    Surface(shape = RoundedCornerShape(8.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
                        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("مبلغ پایه", style = MaterialTheme.typography.bodySmall)
                                Text(formatToman(inv.amountToman - inv.taxToman), style = MaterialTheme.typography.bodySmall)
                            }
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("مالیات بر ارزش افزوده (۹٪)", style = MaterialTheme.typography.bodySmall)
                                Text(formatToman(inv.taxToman), style = MaterialTheme.typography.bodySmall)
                            }
                            HorizontalDivider()
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                Text("جمع کل", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                Text(formatToman(inv.amountToman), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = {
                                vm.showMessage("فایل PDF فاکتور ${inv.invoiceNumber} دانلود شد")
                                previewInvoice = null
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Outlined.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("دانلود PDF")
                        }
                        OutlinedButton(
                            onClick = {
                                vm.showMessage("لینک امن اشتراک‌گذاری فاکتور کپی شد")
                                previewInvoice = null
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("اشتراک‌گذاری")
                        }
                    }
                    TextButton(onClick = { previewInvoice = null }, modifier = Modifier.align(Alignment.End)) {
                        Text("بستن")
                    }
                }
            }
        }
    }
}
