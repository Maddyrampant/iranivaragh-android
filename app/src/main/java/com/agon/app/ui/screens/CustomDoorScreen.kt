package com.agon.app.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.AttachFile
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.ReceiptLong
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.agon.app.R
import com.agon.app.data.CatalogRepository
import com.agon.app.data.CustomDoorOrder
import com.agon.app.data.CustomDoorType
import com.agon.app.data.DoorOpeningDirection
import com.agon.app.data.formatToman
import com.agon.app.data.toAsciiDigits
import com.agon.app.data.toPersian
import com.agon.app.ui.components.DoorBlueprintCanvas
import com.agon.app.ui.components.StepBadge
import com.agon.app.ui.theme.IraniyaraghSpacing
import com.agon.app.ui.theme.IraniyaraghTheme
import com.agon.app.viewmodel.AppViewModel

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomDoorScreen(
    vm: AppViewModel,
    onBack: () -> Unit,
    onViewCustomOrders: () -> Unit,
) {
    val cfg = vm.doorConfig
    val step = vm.doorWizardStep
    val brandColors = IraniyaraghTheme.brandColors
    var submittedOrder by remember { mutableStateOf<CustomDoorOrder?>(null) }

    val glass = CatalogRepository.glassOptions.find { it.id == cfg.glassId } ?: CatalogRepository.glassOptions.first()
    val profile = CatalogRepository.profileColors.find { it.id == cfg.profileColorId } ?: CatalogRepository.profileColors.first()

    val widthValid = cfg.widthMm in cfg.doorType.minWidthMm..cfg.doorType.maxWidthMm
    val heightValid = cfg.heightMm in cfg.doorType.minHeightMm..cfg.doorType.maxHeightMm
    val stepValid = when (step) {
        1 -> widthValid && heightValid && cfg.quantity >= 1
        else -> true
    }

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
                        IconButton(onClick = onBack) {
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = "بازگشت")
                        }
                        Text("سفارش اختصاصی درب شیشه‌ای", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        TextButton(onClick = onViewCustomOrders) {
                            Text("پیگیری سفارش‌ها")
                        }
                    }

                    if (submittedOrder == null) {
                        val stepNames = listOf("معرفی و مدل", "ابعاد میلی‌متر", "شیشه و فریم", "یراق و فایل", "خلاصه و ثبت")
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = IraniyaraghSpacing.lg, vertical = 8.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            stepNames.forEachIndexed { idx, label ->
                                StepBadge(
                                    number = idx + 1,
                                    label = label,
                                    active = step == idx,
                                    completed = step > idx,
                                    onClick = { if (idx <= step) vm.doorWizardStep = idx },
                                )
                            }
                        }
                    }
                    HorizontalDivider()
                }
            }
        },
        bottomBar = {
            if (submittedOrder == null) {
                Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 4.dp) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(IraniyaraghSpacing.lg),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column {
                            Text("برآورد تقریبی کل:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Text(
                                text = formatToman(vm.estimateCustomDoorTotalToman()),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            if (step > 0) {
                                OutlinedButton(onClick = { vm.doorWizardStep = step - 1 }) {
                                    Text("مرحله قبل")
                                }
                            }
                            Button(
                                enabled = stepValid,
                                onClick = {
                                    if (step < 4) {
                                        vm.doorWizardStep = step + 1
                                    } else {
                                        submittedOrder = vm.submitCustomDoorRequest()
                                    }
                                },
                            ) {
                                Text(if (step < 4) "مرحله بعد" else "ثبت درخواست پیش‌فاکتور")
                            }
                        }
                    }
                }
            }
        },
    ) { innerPadding ->
        if (submittedOrder != null) {
            val ord = submittedOrder!!
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .background(MaterialTheme.colorScheme.background),
                contentPadding = PaddingValues(IraniyaraghSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(IraniyaraghSpacing.md),
            ) {
                item {
                    Surface(
                        shape = MaterialTheme.shapes.large,
                        color = brandColors.successContainer,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Column(
                            modifier = Modifier.padding(IraniyaraghSpacing.xl),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(Icons.Filled.CheckCircle, contentDescription = null, tint = brandColors.success, modifier = Modifier.size(48.dp))
                            Text("درخواست سفارش درب اختصاصی ثبت شد", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                            Text("کد پیگیری سفارش: ${ord.orderNumber}", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                            Text(
                                text = "هیچ مبلغی به‌عنوان بیعانه دریافت نشد. پس از بررسی نقشه برش توسط مهندسان ایرانی یراق، پیش‌فاکتور رسمی و قطعی برای تایید شما ارسال می‌گردد.",
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }
                    }
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(onClick = onViewCustomOrders, modifier = Modifier.weight(1f)) {
                            Text("مشاهده و پیگیری سفارش")
                        }
                        OutlinedButton(
                            onClick = { submittedOrder = null },
                            modifier = Modifier.weight(1f),
                        ) {
                            Text("ثبت سفارش جدید")
                        }
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .background(MaterialTheme.colorScheme.background),
                contentPadding = PaddingValues(IraniyaraghSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(IraniyaraghSpacing.lg),
            ) {
                when (step) {
                    // Step 0: Service Intro & Door Type Selection
                    0 -> {
                        item {
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = brandColors.infoContainer,
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.Top,
                                ) {
                                    Icon(Icons.Outlined.Info, contentDescription = null, tint = brandColors.info)
                                    Text(
                                        text = "تولید سفارشی ایرانی یراق بدون دریافت پیش‌پرداخت اجباری: قیمت نهایی و پیش‌فاکتور پس از بررسی فنی ابعاد و تایید سرور صادر می‌شود.",
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                }
                            }
                        }
                        item {
                            Text("انتخاب سیستم پروفیل درب", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                        }
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                CustomDoorType.entries.forEach { type ->
                                    val selected = cfg.doorType == type
                                    val img = if (type == CustomDoorType.FRAMELEX) R.drawable.img_door_framelex else R.drawable.img_door_decofix
                                    Surface(
                                        onClick = {
                                            vm.doorConfig = cfg.copy(
                                                doorType = type,
                                                modelNameFa = if (type == CustomDoorType.FRAMELEX) "مدل F-20 فریم‌باریک" else "مدل D-45 کلوزت",
                                            )
                                        },
                                        shape = MaterialTheme.shapes.large,
                                        color = MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(if (selected) 2.dp else 1.dp, if (selected) MaterialTheme.colorScheme.primary else brandColors.cardBorder),
                                    ) {
                                        Column {
                                            Image(
                                                painter = painterResource(img),
                                                contentDescription = type.titleFa,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(145.dp),
                                            )
                                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                                    Text("${type.titleFa} (${type.codeEn})", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                                    if (selected) {
                                                        Text("انتخاب‌شده", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                                    }
                                                }
                                                Text(type.subtitleFa, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                Text(
                                                    text = "محدوده ابعاد: عرض ${type.minWidthMm.toPersian()} تا ${type.maxWidthMm.toPersian()} mm • ارتفاع تا ${type.maxHeightMm.toPersian()} mm",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = brandColors.bronze,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Step 1: Dimensions in mm, visual illustration, opening direction & quantity
                    1 -> {
                        item {
                            DoorBlueprintCanvas(
                                doorType = cfg.doorType,
                                widthMm = cfg.widthMm,
                                heightMm = cfg.heightMm,
                                profileColorHex = profile.colorHex,
                                glassTintHex = glass.tintColorHex,
                                isFlutedGlass = glass.isFluted,
                                openingDirection = cfg.openingDirection,
                            )
                        }
                        item {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                                    OutlinedTextField(
                                        value = cfg.widthMm.toString(),
                                        onValueChange = { v ->
                                            val num = v.toAsciiDigits().filter { it.isDigit() }.toIntOrNull() ?: 0
                                            vm.doorConfig = cfg.copy(widthMm = num.coerceAtMost(2000))
                                        },
                                        label = { Text("عرض (میلی‌متر)") },
                                        isError = !widthValid,
                                        supportingText = {
                                            Text(
                                                if (!widthValid) "بازه مجاز: ${cfg.doorType.minWidthMm.toPersian()} تا ${cfg.doorType.maxWidthMm.toPersian()}"
                                                else "میلی‌متر (${cfg.widthMm.toPersian()})"
                                            )
                                        },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f),
                                    )
                                    OutlinedTextField(
                                        value = cfg.heightMm.toString(),
                                        onValueChange = { v ->
                                            val num = v.toAsciiDigits().filter { it.isDigit() }.toIntOrNull() ?: 0
                                            vm.doorConfig = cfg.copy(heightMm = num.coerceAtMost(3000))
                                        },
                                        label = { Text("ارتفاع (میلی‌متر)") },
                                        isError = !heightValid,
                                        supportingText = {
                                            Text(
                                                if (!heightValid) "بازه مجاز: ${cfg.doorType.minHeightMm.toPersian()} تا ${cfg.doorType.maxHeightMm.toPersian()}"
                                                else "میلی‌متر (${cfg.heightMm.toPersian()})"
                                            )
                                        },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f),
                                    )
                                }

                                OutlinedTextField(
                                    value = cfg.quantity.toString(),
                                    onValueChange = { v ->
                                        val num = v.toAsciiDigits().filter { it.isDigit() }.toIntOrNull() ?: 1
                                        vm.doorConfig = cfg.copy(quantity = num.coerceIn(1, 200))
                                    },
                                    label = { Text("تعداد درب (لنگه)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                )

                                Text("جهت بازشو و موقعیت لولا", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    DoorOpeningDirection.entries.forEach { dir ->
                                        val selected = cfg.openingDirection == dir
                                        Surface(
                                            onClick = { vm.doorConfig = cfg.copy(openingDirection = dir) },
                                            shape = RoundedCornerShape(8.dp),
                                            color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                            border = BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.primary else brandColors.cardBorder),
                                        ) {
                                            Text(
                                                text = dir.labelFa,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Step 2: Glass Type & Aluminum Profile Color
                    2 -> {
                        item {
                            DoorBlueprintCanvas(
                                doorType = cfg.doorType,
                                widthMm = cfg.widthMm,
                                heightMm = cfg.heightMm,
                                profileColorHex = profile.colorHex,
                                glassTintHex = glass.tintColorHex,
                                isFlutedGlass = glass.isFluted,
                                openingDirection = cfg.openingDirection,
                            )
                        }
                        item {
                            Text("انتخاب نوع و ضخامت شیشه سکوریت", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(8.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                CatalogRepository.glassOptions.forEach { opt ->
                                    val selected = cfg.glassId == opt.id
                                    Surface(
                                        onClick = { vm.doorConfig = cfg.copy(glassId = opt.id) },
                                        shape = MaterialTheme.shapes.medium,
                                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.primary else brandColors.cardBorder),
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(28.dp)
                                                        .clip(RoundedCornerShape(6.dp))
                                                        .background(Color(opt.tintColorHex))
                                                )
                                                Column {
                                                    Text(opt.nameFa, style = MaterialTheme.typography.titleSmall)
                                                    Text("ضخامت ${opt.thicknessMm.toPersian()} میلی‌متر سکوریت", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                }
                                            }
                                            Text("+${formatToman(opt.extraSqmToman)}/متر", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                            }
                        }
                        item {
                            Text("انتخاب رنگ و سری پروفیل آلومینیوم", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(8.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                CatalogRepository.profileColors.forEach { prof ->
                                    val selected = cfg.profileColorId == prof.id
                                    Surface(
                                        onClick = { vm.doorConfig = cfg.copy(profileColorId = prof.id) },
                                        shape = MaterialTheme.shapes.medium,
                                        color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(1.dp, if (selected) MaterialTheme.colorScheme.primary else brandColors.cardBorder),
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(26.dp)
                                                        .clip(CircleShape)
                                                        .background(Color(prof.colorHex))
                                                )
                                                Column {
                                                    Text(prof.nameFa, style = MaterialTheme.typography.titleSmall)
                                                    Text(prof.profileSeriesFa, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                                }
                                            }
                                            Text("+${formatToman(prof.extraPerMeterToman)}/متر", style = MaterialTheme.typography.labelSmall)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Step 3: Hardware Addons & Reference Image Upload
                    3 -> {
                        item {
                            Text("یراق‌آلات و خدمات مکمل درب", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(8.dp))
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                CatalogRepository.doorHardwareAddons.forEach { addon ->
                                    val checked = addon.id in cfg.selectedAddonIds
                                    Surface(
                                        onClick = {
                                            val updated = if (checked) cfg.selectedAddonIds - addon.id else cfg.selectedAddonIds + addon.id
                                            vm.doorConfig = cfg.copy(selectedAddonIds = updated)
                                        },
                                        shape = MaterialTheme.shapes.medium,
                                        color = MaterialTheme.colorScheme.surface,
                                        border = BorderStroke(1.dp, brandColors.cardBorder),
                                    ) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            Checkbox(
                                                checked = checked,
                                                onCheckedChange = {
                                                    val updated = if (checked) cfg.selectedAddonIds - addon.id else cfg.selectedAddonIds + addon.id
                                                    vm.doorConfig = cfg.copy(selectedAddonIds = updated)
                                                },
                                            )
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(addon.nameFa, style = MaterialTheme.typography.titleSmall)
                                                Text("${formatToman(addon.pricePerDoorToman)} به ازای هر لنگه", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                        item {
                            Text("پیوست تصویر نقشه یا عکس یونیت (اختیاری)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Spacer(Modifier.height(8.dp))
                            Surface(
                                onClick = {
                                    vm.doorConfig = cfg.copy(
                                        hasReferenceImage = !cfg.hasReferenceImage,
                                        referenceImageLabel = if (!cfg.hasReferenceImage) "plan_kitchen_unit_04.jpg" else null,
                                    )
                                },
                                shape = MaterialTheme.shapes.medium,
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, brandColors.cardBorder),
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Icon(Icons.Outlined.AttachFile, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = if (cfg.hasReferenceImage) "فایل پیوست شد: ${cfg.referenceImageLabel}" else "انتخاب تصویر نقشه یا محل نصب از گالری",
                                            style = MaterialTheme.typography.titleSmall,
                                        )
                                        Text("فرمت‌های مجاز: JPG, PNG, PDF", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                            Spacer(Modifier.height(10.dp))
                            OutlinedTextField(
                                value = cfg.referenceNoteFa,
                                onValueChange = { vm.doorConfig = cfg.copy(referenceNoteFa = it) },
                                label = { Text("توضیحات فنی برای تیم برش (مثلاً محل جای دستگیره یا نوع یونیت)") },
                                minLines = 3,
                                modifier = Modifier.fillMaxWidth(),
                            )
                        }
                    }

                    // Step 4: Summary, Estimate & Server-Authoritative Quotation Note
                    4 -> {
                        item {
                            Surface(
                                shape = MaterialTheme.shapes.large,
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, brandColors.cardBorder),
                            ) {
                                Column(
                                    modifier = Modifier.padding(IraniyaraghSpacing.lg),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Icon(Icons.Outlined.ReceiptLong, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                        Text("خلاصه پیکربندی سفارش", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                    }
                                    HorizontalDivider()
                                    SummaryRow("نوع پروفیل", "${cfg.doorType.titleFa} (${cfg.modelNameFa})")
                                    SummaryRow("ابعاد دقیق", "${cfg.widthMm.toPersian()} × ${cfg.heightMm.toPersian()} میلی‌متر")
                                    SummaryRow("تعداد و بازشو", "${cfg.quantity.toPersian()} لنگه • ${cfg.openingDirection.labelFa}")
                                    SummaryRow("شیشه", "${glass.nameFa} (${glass.thicknessMm.toPersian()} میل)")
                                    SummaryRow("رنگ فریم", profile.nameFa)
                                    SummaryRow("یراق و خدمات", "${cfg.selectedAddonIds.size.toPersian()} مورد انتخاب‌شده")
                                    HorizontalDivider()
                                    SummaryRow("برآورد تقریبی واحد", formatToman(vm.estimateCustomDoorUnitToman()))
                                    SummaryRow("جمع برآورد اولیه", formatToman(vm.estimateCustomDoorTotalToman()), highlight = true)
                                }
                            }
                        }
                        item {
                            Surface(
                                shape = MaterialTheme.shapes.medium,
                                color = brandColors.bronzeContainer,
                            ) {
                                Text(
                                    text = "توجه: مبلغ فوق صرفاً برآورد اولیه است. قیمت قطعی و پیش‌فاکتور رسمی پس از بررسی فنی توسط سرور ایرانی یراق صادر می‌شود. ثبت این درخواست بدون نیاز به پرداخت بیعانه است.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = brandColors.onBronzeContainer,
                                    modifier = Modifier.padding(14.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SummaryRow(label: String, value: String, highlight: Boolean = false) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(
            text = value,
            style = if (highlight) MaterialTheme.typography.titleMedium else MaterialTheme.typography.bodyMedium,
            fontWeight = if (highlight) FontWeight.Bold else FontWeight.SemiBold,
            color = if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
        )
    }
}
