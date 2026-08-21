package com.nuttynest.storage.core.designsystem.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Shapes
import androidx.compose.ui.unit.dp

/**
 * §5.2 圆角。
 *
 * xs 8dp   小角标、chip 内元素
 * s  12dp  缩略图、输入框
 * m  16dp  小卡片、列表项背景
 * l  20dp  标准卡片
 * xl 28dp  大卡片、底部弹层顶角
 */
val NuttyShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(20.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

/**
 * radius-full。所有按钮、chip、头像一律胶囊，这是本产品的形状识别符，
 * §5.2 把它单列出来强调，不要用 RoundedCornerShape(50) 之外的写法糊弄。
 */
val CapsuleShape = RoundedCornerShape(percent = 50)

/** 底部弹层：只有顶部两个角是 28dp */
val SheetShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
