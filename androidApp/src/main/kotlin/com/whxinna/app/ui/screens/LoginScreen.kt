package com.whxinna.app.ui.screens

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.BitmapFactory
import android.graphics.Color as AndroidColor
import android.util.Base64
import android.view.View
import android.view.ViewGroup
import android.webkit.WebView
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.LocationCity
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Payment
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shower
import androidx.compose.material.icons.rounded.Sms
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.whxinna.app.ui.theme.ExpressiveEntrance
import com.whxinna.app.ui.theme.ExpressiveHeroCard
import com.whxinna.app.ui.theme.ExpressiveIconBadge
import com.whxinna.app.ui.theme.ExpressiveThemeButton
import com.whxinna.app.ui.theme.ExpressiveTonalCard
import com.whxinna.app.ui.theme.LocalExpressiveShapes
import com.whxinna.app.ui.theme.expressiveCanvasColor
import com.whxinna.app.ui.theme.expressiveCardSurfaceColor
import com.whxinna.app.ui.theme.expressivePressScale
import com.whxinna.app.viewmodel.WhxinnaUiState
import com.whxinna.app.viewmodel.WhxinnaViewModel
import com.whxinna.kmp.model.ProjectItem

@Composable
fun LoginScreen(
    uiState: WhxinnaUiState,
    viewModel: WhxinnaViewModel,
    onOpenThemeCustomizer: () -> Unit = {},
) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = expressiveCanvasColor(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            // M3 Expressive Header
            ExpressiveEntrance(delayMillis = 0) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        modifier = Modifier.weight(1f),
                    ) {
                        ExpressiveIconBadge(
                            icon = Icons.Rounded.Shower,
                            contentDescription = "住理洗浴",
                            size = 56.dp,
                            containerColor = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            scalloped = true,
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "住理洗浴",
                                style = MaterialTheme.typography.headlineMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onBackground,
                            )
                            Text(
                                text = when {
                                    uiState.needsProjectBind -> "已登录账号，请选择并绑定所属学校/项目"
                                    uiState.needsAuthBindPhone -> "首次支付宝登录，请绑定手机号完成认证"
                                    else -> "智慧校园洗浴 · 查找设备与一键开阀"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                    ExpressiveThemeButton(onClick = onOpenThemeCustomizer)
                }
            }

            // Error banner
            if (!uiState.errorMessage.isNullOrBlank()) {
                ExpressiveTonalCard(
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    border = null,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = uiState.errorMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = { viewModel.clearError() }) {
                            Text("关闭", color = MaterialTheme.colorScheme.onErrorContainer)
                        }
                    }
                }
            }

            // Status banner
            if (!uiState.statusMessage.isNullOrBlank()) {
                ExpressiveTonalCard(
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    border = null,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = uiState.statusMessage,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.weight(1f),
                        )
                        TextButton(onClick = { viewModel.clearStatus() }) {
                            Text("知道了", color = MaterialTheme.colorScheme.onSecondaryContainer)
                        }
                    }
                }
            }

            val loginStep = when {
                uiState.needsProjectBind -> 2
                uiState.needsAuthBindPhone -> 1
                else -> 0
            }

            AnimatedContent(
                targetState = loginStep,
                transitionSpec = {
                    (fadeIn(tween(260, easing = FastOutSlowInEasing)) +
                        scaleIn(initialScale = 0.96f, animationSpec = tween(260, easing = FastOutSlowInEasing)))
                        .togetherWith(fadeOut(tween(180)))
                },
                label = "login_or_bind_project",
            ) { step ->
                when (step) {
                    2 -> BindProjectSection(
                        uiState = uiState,
                        viewModel = viewModel,
                    )
                    1 -> AuthBindPhoneSection(
                        uiState = uiState,
                        viewModel = viewModel,
                    )
                    else -> PhonePasswordLoginSection(
                        uiState = uiState,
                        viewModel = viewModel,
                    )
                }
            }
        }
    }
}

@Composable
private fun PhonePasswordLoginSection(
    uiState: WhxinnaUiState,
    viewModel: WhxinnaViewModel,
) {
    val shapes = LocalExpressiveShapes.current
    var phone by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var passwordVisible by rememberSaveable { mutableStateOf(false) }
    var captchaCode by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(uiState.captchaSvg) {
        if (uiState.captchaSvg.isNotBlank()) {
            captchaCode = ""
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // Avoid wrapping the login card in graphicsLayer (ExpressiveEntrance) so AndroidView/WebView
        // captcha always composites cleanly on all Android devices.
        ExpressiveTonalCard(containerColor = expressiveCardSurfaceColor()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Text(
                    text = "账号登录",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                )

                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("手机号") },
                    placeholder = { Text("请输入 11 位手机号") },
                    leadingIcon = {
                        Icon(Icons.Rounded.PhoneAndroid, contentDescription = null)
                    },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    shape = shapes.cardShape,
                    modifier = Modifier.fillMaxWidth(),
                )

                OutlinedTextField(
                    value = password,
                    onValueChange = { password = it },
                    label = { Text("登录密码（6 位）") },
                    placeholder = { Text("请输入住理账号密码") },
                    leadingIcon = {
                        Icon(Icons.Rounded.Lock, contentDescription = null)
                    },
                    trailingIcon = {
                        IconButton(onClick = { passwordVisible = !passwordVisible }) {
                            Icon(
                                imageVector = if (passwordVisible) {
                                    Icons.Rounded.VisibilityOff
                                } else {
                                    Icons.Rounded.Visibility
                                },
                                contentDescription = if (passwordVisible) "隐藏密码" else "显示密码",
                            )
                        }
                    },
                    singleLine = true,
                    visualTransformation = if (passwordVisible) {
                        VisualTransformation.None
                    } else {
                        PasswordVisualTransformation()
                    },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    shape = shapes.cardShape,
                    modifier = Modifier.fillMaxWidth(),
                )

                if (uiState.requiresCaptcha) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = "需要图形验证码",
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary,
                            )
                            TextButton(onClick = { viewModel.refreshCaptcha(phone) }) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text("刷新验证码")
                            }
                        }

                        CaptchaPreviewBox(
                            captchaSvg = uiState.captchaSvg,
                            isLoading = uiState.isLoading,
                            onRefresh = { viewModel.refreshCaptcha(phone) },
                        )

                        OutlinedTextField(
                            value = captchaCode,
                            onValueChange = { captchaCode = it },
                            label = { Text("图形验证码") },
                            placeholder = { Text("请输入上方字符") },
                            singleLine = true,
                            shape = shapes.cardShape,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(2.dp))

                val loginInteraction = remember { MutableInteractionSource() }
                Button(
                    onClick = { viewModel.login(phone = phone, pwd = password, code = captchaCode) },
                    enabled = !uiState.isLoading && !uiState.isAlipayAuthing && phone.isNotBlank() && password.isNotBlank(),
                    interactionSource = loginInteraction,
                    shape = shapes.buttonShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .expressivePressScale(loginInteraction),
                ) {
                    if (uiState.isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                    } else {
                        Text(
                            text = "立即登录",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
            }
        }

        // Prominent Alipay One-Tap Login Hero Card
        val context = LocalContext.current
        ExpressiveEntrance(delayMillis = 80) {
            ExpressiveHeroCard(
                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                accentColor = MaterialTheme.colorScheme.secondary,
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        ExpressiveIconBadge(
                            icon = Icons.Rounded.Payment,
                            contentDescription = null,
                            size = 42.dp,
                            containerColor = MaterialTheme.colorScheme.secondary,
                            contentColor = MaterialTheme.colorScheme.onSecondary,
                            scalloped = true,
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = "支付宝快捷登录",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                            )
                            Text(
                                text = "拉起支付宝官方授权，免输密码一键登录住理账户",
                                style = MaterialTheme.typography.bodySmall,
                            )
                        }
                    }

                    val alipayInteraction = remember { MutableInteractionSource() }
                    FilledTonalButton(
                        onClick = {
                            val activity = context.findLoginActivity()
                            if (activity != null) {
                                viewModel.loginWithAlipay(activity)
                            }
                        },
                        enabled = !uiState.isLoading && !uiState.isAlipayAuthing,
                        interactionSource = alipayInteraction,
                        shape = shapes.buttonShape,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp)
                            .expressivePressScale(alipayInteraction),
                    ) {
                        if (uiState.isAlipayAuthing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("正在唤起支付宝授权...")
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.VerifiedUser,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = "支付宝快捷登录",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthBindPhoneSection(
    uiState: WhxinnaUiState,
    viewModel: WhxinnaViewModel,
) {
    val shapes = LocalExpressiveShapes.current
    var bindMode by rememberSaveable { mutableIntStateOf(0) } // 0 = SMS code, 1 = Password
    var phone by rememberSaveable { mutableStateOf("") }
    var smsCode by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }
    var passwordVisible by rememberSaveable { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        ExpressiveHeroCard(
            containerColor = MaterialTheme.colorScheme.secondaryContainer,
            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            accentColor = MaterialTheme.colorScheme.secondary,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                ExpressiveIconBadge(
                    icon = Icons.Rounded.VerifiedUser,
                    contentDescription = null,
                    size = 44.dp,
                    containerColor = MaterialTheme.colorScheme.secondary,
                    contentColor = MaterialTheme.colorScheme.onSecondary,
                    scalloped = true,
                )
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "首次支付宝登录 · 绑定手机号",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                    )
                    Text(
                        text = "该支付宝尚未关联住理手机号，请验证手机号完成绑定。",
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }

        ExpressiveTonalCard(containerColor = expressiveCardSurfaceColor()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    val labels = listOf("短信验证码绑定", "账号密码绑定")
                    labels.forEachIndexed { idx, label ->
                        SegmentedButton(
                            selected = bindMode == idx,
                            onClick = { bindMode = idx },
                            shape = SegmentedButtonDefaults.itemShape(index = idx, count = labels.size),
                            label = { Text(label) },
                        )
                    }
                }

                OutlinedTextField(
                    value = phone,
                    onValueChange = { phone = it },
                    label = { Text("手机号") },
                    placeholder = { Text("请输入 11 位手机号") },
                    leadingIcon = { Icon(Icons.Rounded.PhoneAndroid, contentDescription = null) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
                    shape = shapes.cardShape,
                    modifier = Modifier.fillMaxWidth(),
                )

                if (bindMode == 0) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        OutlinedTextField(
                            value = smsCode,
                            onValueChange = { smsCode = it },
                            label = { Text("短信验证码") },
                            leadingIcon = { Icon(Icons.Rounded.Sms, contentDescription = null) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = shapes.cardShape,
                            modifier = Modifier.weight(1f),
                        )
                        FilledTonalButton(
                            onClick = { viewModel.sendOauthBindCode(phone) },
                            enabled = !uiState.isSendingOauthCode && phone.isNotBlank(),
                            shape = shapes.buttonShape,
                            modifier = Modifier.height(54.dp),
                        ) {
                            if (uiState.isSendingOauthCode) {
                                CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                            } else {
                                Text("获取验证码")
                            }
                        }
                    }

                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("设置/确认登录密码（可选）") },
                        leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        shape = shapes.cardShape,
                        modifier = Modifier.fillMaxWidth(),
                    )
                } else {
                    OutlinedTextField(
                        value = password,
                        onValueChange = { password = it },
                        label = { Text("住理登录密码（6 位）") },
                        leadingIcon = { Icon(Icons.Rounded.Lock, contentDescription = null) },
                        trailingIcon = {
                            IconButton(onClick = { passwordVisible = !passwordVisible }) {
                                Icon(
                                    imageVector = if (passwordVisible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                                    contentDescription = if (passwordVisible) "隐藏密码" else "显示密码",
                                )
                            }
                        },
                        singleLine = true,
                        visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        shape = shapes.cardShape,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                val bindInteraction = remember { MutableInteractionSource() }
                Button(
                    onClick = {
                        if (bindMode == 0) {
                            viewModel.bindPhoneByCode(phone = phone, smsCode = smsCode, password = password)
                        } else {
                            viewModel.bindPhoneByPassword(phone = phone, password = password)
                        }
                    },
                    enabled = !uiState.isLoading && phone.isNotBlank() &&
                        ((bindMode == 0 && smsCode.isNotBlank()) || (bindMode == 1 && password.isNotBlank())),
                    interactionSource = bindInteraction,
                    shape = shapes.buttonShape,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(50.dp)
                        .expressivePressScale(bindInteraction),
                ) {
                    if (uiState.isLoading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(20.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary,
                        )
                    } else {
                        Text("绑定并登录", fontWeight = FontWeight.Bold)
                    }
                }

                OutlinedButton(
                    onClick = { viewModel.cancelAuthBindPhone() },
                    shape = shapes.buttonShape,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("返回账号登录")
                }
            }
        }
    }
}

private tailrec fun Context.findLoginActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findLoginActivity()
    else -> null
}

@Composable
private fun CaptchaPreviewBox(
    captchaSvg: String,
    isLoading: Boolean,
    onRefresh: () -> Unit,
) {
    val shapes = LocalExpressiveShapes.current
    val trimmed = captchaSvg.trim()

    val decodedBitmap = remember(trimmed) {
        if (trimmed.startsWith("data:image/", ignoreCase = true) &&
            !trimmed.startsWith("data:image/svg", ignoreCase = true)
        ) {
            val commaIdx = trimmed.indexOf(',')
            if (commaIdx > 0) {
                runCatching {
                    val bytes = Base64.decode(trimmed.substring(commaIdx + 1), Base64.DEFAULT)
                    BitmapFactory.decodeByteArray(bytes, 0, bytes.size)?.asImageBitmap()
                }.getOrNull()
            } else {
                null
            }
        } else {
            null
        }
    }

    val isWebRenderable = remember(trimmed) {
        trimmed.contains("<svg", ignoreCase = true) ||
            trimmed.contains("<img", ignoreCase = true) ||
            trimmed.contains("<html", ignoreCase = true) ||
            trimmed.startsWith("data:image/svg", ignoreCase = true)
    }

    Surface(
        shape = shapes.cardShape,
        color = if (trimmed.isNotBlank()) Color.White else MaterialTheme.colorScheme.surfaceContainerHighest,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier
            .fillMaxWidth()
            .height(84.dp),
    ) {
        when {
            trimmed.isBlank() -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable(enabled = !isLoading) { onRefresh() },
                    contentAlignment = Alignment.Center,
                ) {
                    if (isLoading) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                            )
                            Text(
                                text = "正在加载图形验证码...",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    } else {
                        Text(
                            text = "点击获取验证码",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
            decodedBitmap != null -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable { onRefresh() }
                        .padding(6.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        bitmap = decodedBitmap,
                        contentDescription = "点击刷新图形验证码",
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
            isWebRenderable -> {
                val bodyContent = if (trimmed.startsWith("data:image/svg", ignoreCase = true)) {
                    """<img src="$trimmed" style="width:100%;height:100%;max-width:100%;max-height:100%;object-fit:contain;" />"""
                } else {
                    trimmed
                }
                val html = remember(bodyContent) {
                    """
                    <!DOCTYPE html>
                    <html>
                    <head>
                    <meta name="viewport" content="width=device-width,initial-scale=1.0,user-scalable=no" />
                    <style>
                    html,body{margin:0;padding:0;width:100%;height:100%;overflow:hidden;background:#FFFFFF;display:flex;align-items:center;justify-content:center;}
                    svg,img{width:100%;height:100%;max-width:100%;max-height:100%;display:block;}
                    </style>
                    </head>
                    <body>$bodyContent</body>
                    </html>
                    """.trimIndent()
                }
                Box(modifier = Modifier.fillMaxSize()) {
                    AndroidView(
                        factory = { ctx ->
                            WebView(ctx).apply {
                                layoutParams = ViewGroup.LayoutParams(
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                    ViewGroup.LayoutParams.MATCH_PARENT,
                                )
                                setBackgroundColor(AndroidColor.WHITE)
                                setLayerType(View.LAYER_TYPE_SOFTWARE, null)
                                isVerticalScrollBarEnabled = false
                                isHorizontalScrollBarEnabled = false
                                settings.javaScriptEnabled = false
                                settings.setSupportZoom(false)
                                settings.builtInZoomControls = false
                            }
                        },
                        update = { webView ->
                            if (webView.tag != html) {
                                webView.tag = html
                                webView.loadDataWithBaseURL(null, html, "text/html", "UTF-8", null)
                            }
                        },
                        modifier = Modifier.fillMaxSize(),
                    )
                    // Transparent clickable overlay so tap-to-refresh always triggers reliably
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .clickable { onRefresh() },
                    )
                }
            }
            else -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable { onRefresh() }
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = trimmed.take(80),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = Color.Black,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun BindProjectSection(
    uiState: WhxinnaUiState,
    viewModel: WhxinnaViewModel,
) {
    val shapes = LocalExpressiveShapes.current
    var query by rememberSaveable { mutableStateOf(uiState.projectSearchQuery) }
    var referralCode by rememberSaveable { mutableStateOf("") }

    LaunchedEffect(Unit) {
        if (uiState.projectList.isEmpty() && !uiState.isSearchingProjects) {
            viewModel.loadHistoryProjects()
            viewModel.searchProjects("")
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        ExpressiveHeroCard {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    ExpressiveIconBadge(
                        icon = Icons.Rounded.LocationCity,
                        contentDescription = null,
                        size = 44.dp,
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        scalloped = true,
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "绑定学校 / 项目",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "账号：${uiState.session?.userInfo?.phone?.ifBlank { uiState.session.userInfo.displayName } ?: "--"}",
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
                OutlinedButton(
                    onClick = { viewModel.logout() },
                    shape = shapes.buttonShape,
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.Logout,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("切换账号")
                }
            }
        }

        ExpressiveTonalCard(containerColor = expressiveCardSurfaceColor()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = { query = it },
                        label = { Text("搜索学校或校区") },
                        placeholder = { Text("输入学校关键字") },
                        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                        singleLine = true,
                        shape = shapes.cardShape,
                        modifier = Modifier.weight(1f),
                    )
                    Button(
                        onClick = { viewModel.searchProjects(query) },
                        enabled = !uiState.isSearchingProjects,
                        shape = shapes.buttonShape,
                        modifier = Modifier.height(54.dp),
                    ) {
                        if (uiState.isSearchingProjects) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(18.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onPrimary,
                            )
                        } else {
                            Text("搜索")
                        }
                    }
                }

                OutlinedTextField(
                    value = referralCode,
                    onValueChange = { referralCode = it },
                    label = { Text("邀请码 / 推荐码（可选）") },
                    singleLine = true,
                    shape = shapes.cardShape,
                    modifier = Modifier.fillMaxWidth(),
                )

                if (uiState.historyProjects.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = "历史绑定",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(uiState.historyProjects, key = { "history_${it.id}" }) { item ->
                                AssistChip(
                                    onClick = { viewModel.bindProject(item, referralCode) },
                                    label = { Text(item.name.ifBlank { item.id }) },
                                )
                            }
                        }
                    }
                }
            }
        }

        if (uiState.projectList.isEmpty() && !uiState.isSearchingProjects) {
            ExpressiveTonalCard(containerColor = expressiveCardSurfaceColor()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "未找到匹配的学校或项目，请尝试更换关键字搜索。",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                uiState.projectList.forEach { project ->
                    ProjectBindItemCard(
                        project = project,
                        isLoading = uiState.isLoading,
                        onBind = { viewModel.bindProject(project, referralCode) },
                    )
                }
            }
        }
    }
}

@Composable
private fun ProjectBindItemCard(
    project: ProjectItem,
    isLoading: Boolean,
    onBind: () -> Unit,
) {
    val shapes = LocalExpressiveShapes.current
    ExpressiveTonalCard(
        containerColor = expressiveCardSurfaceColor(),
        onClick = if (isLoading) null else onBind,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = project.name.ifBlank { "项目 #${project.id}" },
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                val subtitle = listOf(project.areaName, project.address)
                    .filter { it.isNotBlank() }
                    .joinToString(" · ")
                if (subtitle.isNotBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(modifier = Modifier.width(10.dp))
            Button(
                onClick = onBind,
                enabled = !isLoading,
                shape = shapes.buttonShape,
            ) {
                Text("绑定")
            }
        }
    }
}
