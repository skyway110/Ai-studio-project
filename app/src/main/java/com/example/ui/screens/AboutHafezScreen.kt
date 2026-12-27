package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.db.HafezPoetryCorpus
import com.example.ui.components.OrnamentalCard
import com.example.ui.components.PersianScreenHeader

@Composable
fun AboutHafezScreen(onBack: () -> Unit) {
    BackHandler { onBack() }
    val heroPainter = if (LocalInspectionMode.current) painterResource(R.drawable.img_hafez_sanctuary) else null

    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        PersianScreenHeader(title = "درباره حافظ و منابع", onBack = onBack)

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 600.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(18.dp))
                ) {
                    AsyncImage(
                        model = R.drawable.img_hafez_sanctuary,
                        contentDescription = "آرامگاه حافظ در شیراز",
                        placeholder = heroPainter,
                        error = heroPainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            item {
                OrnamentalCard {
                    Text(
                        text = "خواجه شمس‌الدین محمد حافظ شیرازی",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "حافظ شیرازی (حدود ۷۲۶ تا ۷۹۲ هجری قمری)، ملقب به «لسان‌الغیب»، یکی از بلندآوازه‌ترین شاعران غزل‌سرای فارسی در تاریخ ادبیات جهان است. دیوان حافظ از سده‌ها پیش همدم لحظه‌های شادی، تردید و امید ایرانیان بوده است.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            item {
                OrnamentalCard {
                    Text(
                        text = "آداب سنتی فال حافظ",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.secondary,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = "در سنت ایرانی، پیش از گشودن دیوان، لحظه‌ای سکوت می‌کنند، در دل نیتی پاک می‌پرورند و با دلی آرام از حافظ الهام می‌گیرند. فال حافظ آیینی ادبی و شاعرانه برای تأمل و امید است و نه پیش‌بینی قطعی رویدادهای آینده.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }

            item {
                OrnamentalCard {
                    Text(
                        text = "شفافیت منابع و پوشش پایگاه داده",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = HafezPoetryCorpus.COVERAGE_DISCLOSURE_FA,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = "تفسیر هوشمند برنامه تنها بر مبنای معنای ابیات اصیل ارائه می‌شود و هیچ‌گاه متن شعر را تغییر نمی‌دهد یا شعری به حافظ نسبت نمی‌دهد.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }
}
