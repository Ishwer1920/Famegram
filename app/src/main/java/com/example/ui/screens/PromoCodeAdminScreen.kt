package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.LockOpen
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Security
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuAnchorType
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.PromoCodeLogic
import com.example.data.PromoCodeRecord
import com.example.data.PromoCodeStore
import com.example.ui.theme.BrandEmerald
import com.example.ui.theme.BrandInstagramBlue
import java.util.Calendar

private enum class PromoAdminStep {
    FIRST_TIME_PASSCODE_SETUP,
    ENTRY_CODE,
    DOB_GATE,
    MANAGER
}

private enum class UsageLimitMode(val label: String) {
    ONE_USER("1 User"),
    TWO_USERS("2 Users"),
    CUSTOM("Custom"),
    UNLIMITED("Unlimited")
}

private enum class PerUserLimitMode(val label: String) {
    ONCE("1 Time"),
    TWICE("2 Times"),
    CUSTOM("Custom"),
    REPEATABLE("Repeat")
}

private enum class CustomDurationUnit(val label: String, val multiplierDays: Int) {
    DAYS("Days", 1),
    MONTHS("Months", 30),
    YEARS("Years", 365)
}

private val MONTH_NAMES = listOf(
    "Jan", "Feb", "Mar", "Apr", "May", "Jun",
    "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
)

/**
 * Minimal Promo Code Admin Panel.
 *
 * Flow:
 * 1. First-time setup (only if passcodes aren't configured yet): owner chooses Entry Code + DOB Reset Code.
 * 2. Entry Code gate.
 * 3. Proper Day / Month / Year DOB gate:
 *    - First time: select Day / Month / Year and confirm with DOB Setup/Reset Code.
 *    - Returning: select saved Day / Month / Year to unlock.
 *    - Same-page Reset/Change DOB action requires the DOB Reset Code.
 * 4. Promo Code Manager ONLY (create/toggle/delete promo codes with duration, total cap, per-user limit).
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PromoCodeAdminScreen(
    promoStore: PromoCodeStore,
    onBack: () -> Unit
) {
    val security by promoStore.securityState.collectAsStateWithLifecycle()
    val promoCodes by promoStore.codes.collectAsStateWithLifecycle()
    val cs = MaterialTheme.colorScheme

    var step by remember(security.isPasscodesConfigured) {
        mutableStateOf(
            if (security.isPasscodesConfigured) PromoAdminStep.ENTRY_CODE
            else PromoAdminStep.FIRST_TIME_PASSCODE_SETUP
        )
    }
    var bannerMessage by remember { mutableStateOf<String?>(null) }

    BackHandler { onBack() }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = when (step) {
                            PromoAdminStep.FIRST_TIME_PASSCODE_SETUP -> "Set Admin Codes"
                            PromoAdminStep.ENTRY_CODE -> "Admin Access"
                            PromoAdminStep.DOB_GATE -> if (security.isDobConfigured) "Verify Date of Birth" else "Set Date of Birth"
                            PromoAdminStep.MANAGER -> "Promo Codes"
                        },
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("promo_admin_back_button")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (step == PromoAdminStep.MANAGER) {
                        IconButton(
                            onClick = { step = PromoAdminStep.ENTRY_CODE },
                            modifier = Modifier.testTag("promo_admin_lock_button")
                        ) {
                            Icon(Icons.Default.Lock, contentDescription = "Lock admin panel")
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(cs.background)
                .padding(innerPadding)
        ) {
            when (step) {
                PromoAdminStep.FIRST_TIME_PASSCODE_SETUP -> FirstTimePasscodeSetupView(
                    onConfigured = { entry, reset ->
                        val res = promoStore.configurePasscodesFirstTime(entry, reset)
                        if (res.isSuccess) {
                            bannerMessage = "Codes saved securely. Select your Date of Birth next."
                            step = PromoAdminStep.DOB_GATE
                        }
                        res.exceptionOrNull()?.message
                    }
                )

                PromoAdminStep.ENTRY_CODE -> EntryCodeGateView(
                    onVerify = { supplied ->
                        val res = promoStore.verifyEntryCode(supplied)
                        if (res.isSuccess) {
                            bannerMessage = null
                            step = PromoAdminStep.DOB_GATE
                        }
                        res.exceptionOrNull()?.message
                    }
                )

                PromoAdminStep.DOB_GATE -> DobGateView(
                    isDobConfigured = security.isDobConfigured,
                    infoMessage = bannerMessage,
                    onSubmitFirstTimeDob = { year, month, day, resetCode ->
                        val res = promoStore.setOrResetDob(year, month, day, resetCode)
                        if (res.isSuccess) {
                            bannerMessage = "Date of Birth saved."
                            step = PromoAdminStep.MANAGER
                        }
                        res.exceptionOrNull()?.message
                    },
                    onVerifyDob = { year, month, day ->
                        val res = promoStore.verifyDob(year, month, day)
                        if (res.isSuccess) {
                            bannerMessage = null
                            step = PromoAdminStep.MANAGER
                        }
                        res.exceptionOrNull()?.message
                    },
                    onResetDob = { year, month, day, resetCode ->
                        val res = promoStore.setOrResetDob(year, month, day, resetCode)
                        if (res.isSuccess) {
                            bannerMessage = "Date of Birth updated."
                        }
                        res.exceptionOrNull()?.message
                    }
                )

                PromoAdminStep.MANAGER -> PromoCodeManagerView(
                    codes = promoCodes,
                    onUpsertCode = { rec -> promoStore.upsertCode(rec) },
                    onToggleActive = { code, active -> promoStore.toggleCodeActive(code, active) },
                    onDeleteCode = { code -> promoStore.deleteCode(code) }
                )
            }
        }
    }
}

@Composable
private fun FirstTimePasscodeSetupView(
    onConfigured: (entryCode: String, dobResetCode: String) -> String?
) {
    val cs = MaterialTheme.colorScheme
    var entryCode by remember { mutableStateOf("") }
    var resetCode by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = BrandInstagramBlue.copy(alpha = 0.14f),
            modifier = Modifier.size(52.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Default.Security, contentDescription = null, tint = BrandInstagramBlue)
            }
        }
        Text(
            text = "First-Time Admin Setup",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "Set your two private codes once. They are stored as salted hashes and never saved as plain text.",
            style = MaterialTheme.typography.bodyMedium,
            color = cs.onSurfaceVariant
        )
        OutlinedTextField(
            value = entryCode,
            onValueChange = { entryCode = it; error = null },
            label = { Text("Admin Entry Code (min 4 chars)") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            leadingIcon = { Icon(Icons.Default.Key, contentDescription = null) },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("promo_admin_setup_entry_input")
        )
        OutlinedTextField(
            value = resetCode,
            onValueChange = { resetCode = it; error = null },
            label = { Text("DOB Setup / Reset Code (min 4 chars)") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            leadingIcon = { Icon(Icons.Default.Refresh, contentDescription = null) },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("promo_admin_setup_reset_input")
        )
        error?.let {
            Text(it, color = cs.error, style = MaterialTheme.typography.bodySmall)
        }
        Spacer(Modifier.height(4.dp))
        Button(
            onClick = { error = onConfigured(entryCode, resetCode) },
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = BrandInstagramBlue),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("promo_admin_setup_save_button")
        ) {
            Text("Save & Continue", color = Color.White, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun EntryCodeGateView(
    onVerify: (String) -> String?
) {
    val cs = MaterialTheme.colorScheme
    var codeInput by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Surface(
            shape = CircleShape,
            color = BrandInstagramBlue.copy(alpha = 0.14f),
            modifier = Modifier.size(52.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(Icons.Default.Lock, contentDescription = null, tint = BrandInstagramBlue)
            }
        }
        Text(
            text = "Enter Admin Code",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = "Enter your admin access code to continue to Date of Birth verification.",
            style = MaterialTheme.typography.bodyMedium,
            color = cs.onSurfaceVariant
        )
        OutlinedTextField(
            value = codeInput,
            onValueChange = { codeInput = it; error = null },
            label = { Text("Admin Entry Code") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            isError = error != null,
            leadingIcon = { Icon(Icons.Default.Key, contentDescription = null) },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("promo_admin_entry_code_input")
        )
        error?.let {
            Text(it, color = cs.error, style = MaterialTheme.typography.bodySmall)
        }
        Button(
            onClick = { error = onVerify(codeInput) },
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = BrandInstagramBlue),
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("promo_admin_entry_submit_button")
        ) {
            Text("Next", color = Color.White, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun DobGateView(
    isDobConfigured: Boolean,
    infoMessage: String?,
    onSubmitFirstTimeDob: (year: Int, month: Int, day: Int, resetCode: String) -> String?,
    onVerifyDob: (year: Int, month: Int, day: Int) -> String?,
    onResetDob: (year: Int, month: Int, day: Int, resetCode: String) -> String?
) {
    val cs = MaterialTheme.colorScheme
    val currentYear = remember { Calendar.getInstance().get(Calendar.YEAR) }
    var selectedDay by remember { mutableIntStateOf(1) }
    var selectedMonth by remember { mutableIntStateOf(1) }
    var selectedYear by remember { mutableIntStateOf(2000.coerceAtMost(currentYear)) }
    var resetCode by remember { mutableStateOf("") }
    var isResetMode by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var successMsg by remember { mutableStateOf(infoMessage) }

    val maxDays = remember(selectedYear, selectedMonth) {
        PromoCodeLogic.daysInMonth(selectedYear, selectedMonth)
    }
    if (selectedDay > maxDays) selectedDay = maxDays

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(24.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Surface(
                shape = CircleShape,
                color = BrandInstagramBlue.copy(alpha = 0.14f),
                modifier = Modifier.size(52.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.CalendarMonth, contentDescription = null, tint = BrandInstagramBlue)
                }
            }
        }
        item {
            Text(
                text = when {
                    !isDobConfigured -> "Set Your Date of Birth"
                    isResetMode -> "Reset / Change Date of Birth"
                    else -> "Confirm Your Date of Birth"
                },
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.ExtraBold
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = when {
                    !isDobConfigured -> "Select your Day, Month, and Year, then enter your DOB setup code to lock it in."
                    isResetMode -> "Choose your new Day, Month, and Year and enter your DOB reset code to update it."
                    else -> "Select your saved Day, Month, and Year to unlock the Promo Code Manager."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = cs.onSurfaceVariant
            )
        }

        successMsg?.let { msg ->
            item {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = BrandEmerald.copy(alpha = 0.12f),
                    border = BorderStroke(1.dp, BrandEmerald.copy(alpha = 0.45f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = msg,
                        color = BrandEmerald,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }
        }

        item {
            DobTripleSelectorRow(
                day = selectedDay,
                month = selectedMonth,
                year = selectedYear,
                maxDays = maxDays,
                maxYear = currentYear,
                onDayChange = { selectedDay = it; error = null },
                onMonthChange = { selectedMonth = it; error = null },
                onYearChange = { selectedYear = it; error = null }
            )
        }

        if (!isDobConfigured || isResetMode) {
            item {
                OutlinedTextField(
                    value = resetCode,
                    onValueChange = { resetCode = it; error = null },
                    label = { Text(if (!isDobConfigured) "DOB Setup Code" else "DOB Reset Code") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    leadingIcon = { Icon(Icons.Default.Key, contentDescription = null) },
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("promo_admin_dob_reset_code_input")
                )
            }
        }

        error?.let { errText ->
            item {
                Text(errText, color = cs.error, style = MaterialTheme.typography.bodySmall)
            }
        }

        item {
            Button(
                onClick = {
                    error = when {
                        !isDobConfigured -> onSubmitFirstTimeDob(selectedYear, selectedMonth, selectedDay, resetCode)
                        isResetMode -> {
                            val err = onResetDob(selectedYear, selectedMonth, selectedDay, resetCode)
                            if (err == null) {
                                isResetMode = false
                                resetCode = ""
                                successMsg = "Date of Birth updated. Now select it to unlock."
                            }
                            err
                        }
                        else -> onVerifyDob(selectedYear, selectedMonth, selectedDay)
                    }
                },
                shape = RoundedCornerShape(14.dp),
                colors = ButtonDefaults.buttonColors(containerColor = BrandInstagramBlue),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .testTag("promo_admin_dob_submit_button")
            ) {
                Icon(Icons.Default.LockOpen, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = when {
                        !isDobConfigured -> "Save DOB & Open Panel"
                        isResetMode -> "Save New DOB"
                        else -> "Unlock Promo Codes"
                    },
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        if (isDobConfigured) {
            item {
                TextButton(
                    onClick = {
                        isResetMode = !isResetMode
                        resetCode = ""
                        error = null
                    },
                    modifier = Modifier.testTag("promo_admin_toggle_reset_dob")
                ) {
                    Text(
                        text = if (isResetMode) "Cancel DOB Reset" else "Reset / Change DOB",
                        color = BrandInstagramBlue,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun DobTripleSelectorRow(
    day: Int,
    month: Int,
    year: Int,
    maxDays: Int,
    maxYear: Int,
    onDayChange: (Int) -> Unit,
    onMonthChange: (Int) -> Unit,
    onYearChange: (Int) -> Unit
) {
    var dayOpen by remember { mutableStateOf(false) }
    var monthOpen by remember { mutableStateOf(false) }
    var yearOpen by remember { mutableStateOf(false) }
    val years = remember(maxYear) { (maxYear downTo 1920).toList() }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Day
        ExposedDropdownMenuBox(
            expanded = dayOpen,
            onExpandedChange = { dayOpen = it },
            modifier = Modifier.weight(0.9f)
        ) {
            OutlinedTextField(
                value = String.format("%02d", day),
                onValueChange = {},
                readOnly = true,
                label = { Text("Day") },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = dayOpen) },
                modifier = Modifier
                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    .fillMaxWidth()
                    .testTag("dob_day_selector")
            )
            ExposedDropdownMenu(expanded = dayOpen, onDismissRequest = { dayOpen = false }) {
                (1..maxDays).forEach { d ->
                    DropdownMenuItem(
                        text = { Text(String.format("%02d", d)) },
                        onClick = { onDayChange(d); dayOpen = false }
                    )
                }
            }
        }

        // Month
        ExposedDropdownMenuBox(
            expanded = monthOpen,
            onExpandedChange = { monthOpen = it },
            modifier = Modifier.weight(1.1f)
        ) {
            OutlinedTextField(
                value = MONTH_NAMES[(month - 1).coerceIn(0, 11)],
                onValueChange = {},
                readOnly = true,
                label = { Text("Month") },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = monthOpen) },
                modifier = Modifier
                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    .fillMaxWidth()
                    .testTag("dob_month_selector")
            )
            ExposedDropdownMenu(expanded = monthOpen, onDismissRequest = { monthOpen = false }) {
                MONTH_NAMES.forEachIndexed { idx, name ->
                    DropdownMenuItem(
                        text = { Text(name) },
                        onClick = { onMonthChange(idx + 1); monthOpen = false }
                    )
                }
            }
        }

        // Year
        ExposedDropdownMenuBox(
            expanded = yearOpen,
            onExpandedChange = { yearOpen = it },
            modifier = Modifier.weight(1.15f)
        ) {
            OutlinedTextField(
                value = year.toString(),
                onValueChange = {},
                readOnly = true,
                label = { Text("Year") },
                trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = yearOpen) },
                modifier = Modifier
                    .menuAnchor(MenuAnchorType.PrimaryNotEditable)
                    .fillMaxWidth()
                    .testTag("dob_year_selector")
            )
            ExposedDropdownMenu(expanded = yearOpen, onDismissRequest = { yearOpen = false }) {
                years.forEach { y ->
                    DropdownMenuItem(
                        text = { Text(y.toString()) },
                        onClick = { onYearChange(y); yearOpen = false }
                    )
                }
            }
        }
    }
}

@Composable
private fun PromoCodeManagerView(
    codes: List<PromoCodeRecord>,
    onUpsertCode: (PromoCodeRecord) -> Result<PromoCodeRecord>,
    onToggleActive: (String, Boolean) -> Unit,
    onDeleteCode: (String) -> Unit
) {
    val cs = MaterialTheme.colorScheme
    var codeDraft by remember { mutableStateOf("") }
    var selectedDurationDays by remember { mutableIntStateOf(30) }
    var isCustomDuration by remember { mutableStateOf(false) }
    var customDurationAmount by remember { mutableStateOf("14") }
    var customDurationUnit by remember { mutableStateOf(CustomDurationUnit.DAYS) }
    var limitMode by remember { mutableStateOf(UsageLimitMode.ONE_USER) }
    var customLimitInput by remember { mutableStateOf("10") }
    var perUserMode by remember { mutableStateOf(PerUserLimitMode.ONCE) }
    var customPerUserInput by remember { mutableStateOf("3") }
    var noteDraft by remember { mutableStateOf("") }
    var formError by remember { mutableStateOf<String?>(null) }
    var formSuccess by remember { mutableStateOf<String?>(null) }
    var pendingDelete by remember { mutableStateOf<PromoCodeRecord?>(null) }

    val durationPresetsRow1 = listOf(
        1 to "1d",
        2 to "2d",
        7 to "1w",
        30 to "1m"
    )
    val durationPresetsRow2 = listOf(
        365 to "1y",
        0 to "Infinite",
        -1 to "Custom"
    )

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("promo_code_manager_list"),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = cs.surface,
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Create Redeem Code",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.ExtraBold
                    )

                    OutlinedTextField(
                        value = codeDraft,
                        onValueChange = { codeDraft = it.uppercase(); formError = null; formSuccess = null },
                        label = { Text("Code (e.g. PROWEEK)") },
                        singleLine = true,
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("promo_create_code_input")
                    )

                    Text("Pro Duration", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        durationPresetsRow1.forEach { (days, label) ->
                            FilterChip(
                                selected = !isCustomDuration && selectedDurationDays == days,
                                onClick = {
                                    isCustomDuration = false
                                    selectedDurationDays = days
                                },
                                label = { Text(label, fontSize = 11.sp, maxLines = 1) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        durationPresetsRow2.forEach { (days, label) ->
                            val active = if (days == -1) isCustomDuration else (!isCustomDuration && selectedDurationDays == days)
                            FilterChip(
                                selected = active,
                                onClick = {
                                    if (days == -1) {
                                        isCustomDuration = true
                                    } else {
                                        isCustomDuration = false
                                        selectedDurationDays = days
                                    }
                                },
                                label = { Text(label, fontSize = 11.sp, maxLines = 1) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    if (isCustomDuration) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = customDurationAmount,
                                onValueChange = { customDurationAmount = it.filter(Char::isDigit).take(4) },
                                label = { Text("Amount") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier
                                    .weight(0.9f)
                                    .testTag("promo_custom_duration_input")
                            )
                            Row(
                                modifier = Modifier.weight(1.4f),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                CustomDurationUnit.entries.forEach { unit ->
                                    FilterChip(
                                        selected = customDurationUnit == unit,
                                        onClick = { customDurationUnit = unit },
                                        label = { Text(unit.label, fontSize = 10.sp, maxLines = 1) },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                            }
                        }
                    }

                    Text("Total User Limit", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        UsageLimitMode.entries.forEach { mode ->
                            FilterChip(
                                selected = limitMode == mode,
                                onClick = { limitMode = mode },
                                label = { Text(mode.label, fontSize = 11.sp, maxLines = 1) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    if (limitMode == UsageLimitMode.CUSTOM) {
                        OutlinedTextField(
                            value = customLimitInput,
                            onValueChange = { customLimitInput = it.filter(Char::isDigit).take(6) },
                            label = { Text("Max number of users") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("promo_custom_user_limit_input")
                        )
                    }

                    Text("Uses Per User", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        PerUserLimitMode.entries.forEach { mode ->
                            FilterChip(
                                selected = perUserMode == mode,
                                onClick = { perUserMode = mode },
                                label = { Text(mode.label, fontSize = 11.sp, maxLines = 1) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    if (perUserMode == PerUserLimitMode.CUSTOM) {
                        OutlinedTextField(
                            value = customPerUserInput,
                            onValueChange = { customPerUserInput = it.filter(Char::isDigit).take(3) },
                            label = { Text("Max redemptions per user") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("promo_custom_per_user_input")
                        )
                    }

                    OutlinedTextField(
                        value = noteDraft,
                        onValueChange = { noteDraft = it.take(80) },
                        label = { Text("Note (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    formError?.let {
                        Text(it, color = cs.error, style = MaterialTheme.typography.bodySmall)
                    }
                    formSuccess?.let {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.CheckCircle, contentDescription = null, tint = BrandEmerald, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(it, color = BrandEmerald, style = MaterialTheme.typography.bodySmall)
                        }
                    }

                    Button(
                        onClick = {
                            val effectiveDurationDays = if (isCustomDuration) {
                                val amt = customDurationAmount.toIntOrNull()?.coerceAtLeast(1) ?: 1
                                (amt.toLong() * customDurationUnit.multiplierDays).coerceAtMost(36_500L).toInt()
                            } else {
                                selectedDurationDays
                            }
                            val maxUses = when (limitMode) {
                                UsageLimitMode.ONE_USER -> 1
                                UsageLimitMode.TWO_USERS -> 2
                                UsageLimitMode.UNLIMITED -> 0
                                UsageLimitMode.CUSTOM -> customLimitInput.toIntOrNull()?.coerceAtLeast(1) ?: 10
                            }
                            val perUserCap = when (perUserMode) {
                                PerUserLimitMode.ONCE -> 1
                                PerUserLimitMode.TWICE -> 2
                                PerUserLimitMode.REPEATABLE -> 0
                                PerUserLimitMode.CUSTOM -> customPerUserInput.toIntOrNull()?.coerceAtLeast(1) ?: 3
                            }
                            val res = onUpsertCode(
                                PromoCodeRecord(
                                    code = codeDraft,
                                    durationDays = effectiveDurationDays,
                                    maxRedemptions = maxUses,
                                    perUserLimit = perUserCap,
                                    active = true,
                                    note = noteDraft.trim()
                                )
                            )
                            res.onSuccess { saved ->
                                formError = null
                                formSuccess = "Saved ${saved.code} (${saved.durationLabel()}, ${saved.limitLabel()}, ${saved.perUserLabel()})"
                                codeDraft = ""
                                noteDraft = ""
                            }.onFailure { err ->
                                formSuccess = null
                                formError = err.message ?: "Could not save code."
                            }
                        },
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BrandInstagramBlue),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .testTag("promo_create_save_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Create / Update Code", color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        item {
            Text(
                text = "Active & Saved Codes (${codes.size})",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = cs.onSurfaceVariant,
                modifier = Modifier.padding(top = 4.dp)
            )
        }

        items(codes, key = { it.code }) { rec ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = cs.surface,
                border = BorderStroke(
                    1.dp,
                    if (rec.active) cs.outlineVariant.copy(alpha = 0.6f) else cs.error.copy(alpha = 0.35f)
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("promo_code_item_${rec.code}")
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = rec.code,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.ExtraBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (rec.isBuiltInDefault) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = BrandEmerald.copy(alpha = 0.14f)
                                    ) {
                                        Text(
                                            text = "DEFAULT",
                                            color = BrandEmerald,
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            val maxStr = if (rec.maxRedemptions <= 0) "∞" else rec.maxRedemptions.toString()
                            Text(
                                text = "${rec.durationLabel()} • Used ${rec.usedCount}/$maxStr • ${rec.perUserLabel()}",
                                style = MaterialTheme.typography.bodySmall,
                                color = cs.onSurfaceVariant
                            )
                            if (rec.note.isNotBlank()) {
                                Text(
                                    text = rec.note,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = cs.onSurfaceVariant.copy(alpha = 0.8f)
                                )
                            }
                        }

                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Switch(
                                checked = rec.active,
                                onCheckedChange = { onToggleActive(rec.code, it) }
                            )
                            if (!rec.isBuiltInDefault) {
                                IconButton(
                                    onClick = { pendingDelete = rec },
                                    modifier = Modifier.testTag("promo_delete_${rec.code}")
                                ) {
                                    Icon(
                                        Icons.Default.DeleteOutline,
                                        contentDescription = "Delete ${rec.code}",
                                        tint = cs.error
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    pendingDelete?.let { target ->
        AlertDialog(
            onDismissRequest = { pendingDelete = null },
            title = { Text("Delete ${target.code}?") },
            text = { Text("Players will no longer be able to redeem this code.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        onDeleteCode(target.code)
                        pendingDelete = null
                    }
                ) {
                    Text("Delete", color = cs.error, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDelete = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}
