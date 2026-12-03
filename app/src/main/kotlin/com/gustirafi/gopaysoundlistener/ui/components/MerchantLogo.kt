package com.gustirafi.gopaysoundlistener.ui.components

import android.graphics.Bitmap
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.gustirafi.gopaysoundlistener.R

private fun officialDrawableFor(merchantId: String): Int? = when (merchantId) {
    "gopay_merchant" -> R.drawable.logo_gopay_merchant
    "gopay" -> R.drawable.logo_gopay
    "dana_bisnis" -> R.drawable.logo_dana_bisnis
    "dana" -> R.drawable.logo_dana
    "ovo_merchant" -> R.drawable.logo_ovo_merchant
    "ovo" -> R.drawable.logo_ovo
    "shopee_partner" -> R.drawable.logo_shopee_partner
    "shopeepay" -> R.drawable.logo_shopeepay
    "bca_mobile" -> R.drawable.logo_bca
    "mybca" -> R.drawable.logo_mybca
    "brimo" -> R.drawable.logo_brimo
    "livin_mandiri" -> R.drawable.logo_livin
    "bni" -> R.drawable.logo_bni
    "seabank" -> R.drawable.logo_seabank
    "jago" -> R.drawable.logo_jago
    else -> null
}

@Composable
fun MerchantLogo(
    merchantId: String,
    displayName: String,
    iconBitmap: Bitmap? = null,
    size: Dp = 44.dp,
    cornerRadius: Dp = 999.dp
) {
    val shape = RoundedCornerShape(cornerRadius)

    if (iconBitmap != null) {
        Image(
            bitmap = iconBitmap.asImageBitmap(),
            contentDescription = displayName,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(size)
                .clip(shape)
        )
        return
    }

    val officialRes = officialDrawableFor(merchantId)
    if (officialRes != null) {
        if (officialRes == R.drawable.logo_gopay_merchant) {
            // Logo GoPay Merchant berlatar putih dengan teks "merchant" dekat tepi bawah;
            // beri padding aman agar tidak terpotong saat berbentuk lingkaran.
            Box(
                modifier = Modifier
                    .size(size)
                    .clip(shape)
                    .background(Color.White)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f), shape),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    painter = painterResource(id = officialRes),
                    contentDescription = displayName,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(size * 0.12f)
                )
            }
        } else {
            Image(
                painter = painterResource(id = officialRes),
                contentDescription = displayName,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .size(size)
                    .clip(shape)
            )
        }
        return
    }

    val initials = displayName.trim()
        .split(Regex("""\s+"""))
        .take(2)
        .joinToString("") { it.take(1).uppercase() }
        .ifBlank { "AP" }

    Box(
        modifier = Modifier
            .size(size)
            .clip(shape)
            .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = initials,
            color = MaterialTheme.colorScheme.onPrimaryContainer,
            fontWeight = FontWeight.Bold,
            fontSize = (size.value * 0.34f).sp
        )
    }
}

@Composable
fun PaySoundAppLogo(size: Dp = 36.dp) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(RoundedCornerShape(10.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFF0F766E), Color(0xFF14B8A6))
                )
            ),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize().padding(7.dp)) {
            val w = this.size.width
            val h = this.size.height
            val barW = w * 0.14f
            val bars = listOf(0.45f, 0.85f, 1.0f, 0.70f, 0.45f)
            val step = (w - barW * bars.size) / (bars.size - 1)
            bars.forEachIndexed { idx, ratio ->
                val bh = h * ratio
                val x = idx * (barW + step)
                val y = (h - bh) / 2f
                drawRoundRect(
                    color = if (idx == 2) Color(0xFFCCFBF1) else Color.White,
                    topLeft = Offset(x, y),
                    size = Size(barW, bh),
                    cornerRadius = CornerRadius(barW / 2f, barW / 2f)
                )
            }
        }
    }
}
