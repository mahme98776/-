package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Science
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ContemplationMiracleEntry
import com.example.data.model.ContemplationStudyRecord
import com.example.data.model.MiracleItem
import com.example.data.model.MiracleSourceType
import com.example.ui.theme.AmiriFontFamily
import com.example.ui.theme.AmiriQuranFontFamily
import com.example.ui.theme.EmeraldPrimary
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.OliveGoldBorder

enum class ContemplationStudyStatusFilter(val id: String, val labelArabic: String) {
    ALL("all", "الكل"),
    UNSTUDIED("unstudied", "غير مدروس بعد"),
    STUDIED("studied", "المدروسة"),
    MASTERED("mastered", "متقن بالاختبار"),
    LINKED_QURAN("quran_linked", "مرتبط بآية في المصحف")
}

@Composable
fun ContemplationSpotlightCard(
    miracle: MiracleItem,
    entry: ContemplationMiracleEntry,
    onNextSpotlight: () -> Unit,
    onStudySpotlight: () -> Unit,
    onOpenInQuran: ((surahNumber: Int, ayahNumber: Int) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val isQuran = miracle.sourceType == MiracleSourceType.QURAN_MIRACLE
    GoldFramedCard(
        modifier = modifier
            .fillMaxWidth()
            .widthIn(max = 760.dp)
            .testTag("contemplation_spotlight_card"),
        containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.28f),
        showPattern = true
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = GoldAccent,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "إعجاز وتأمل مختار لك",
                        style = MaterialTheme.typography.labelLarge.copy(textDirection = TextDirection.Rtl),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.secondary
                    )
                }
                TextButton(
                    onClick = onNextSpotlight,
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("contemplation_next_spotlight")
                ) {
                    Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("موضوع آخر")
                }
            }

            Text(
                text = miracle.title,
                style = MaterialTheme.typography.titleMedium.copy(textDirection = TextDirection.Rtl),
                fontWeight = FontWeight.Bold
            )

            Text(
                text = miracle.verseOrHadithText,
                fontFamily = if (isQuran) AmiriQuranFontFamily else AmiriFontFamily,
                fontSize = 18.sp,
                lineHeight = 31.sp,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Rtl)
            )

            Text(
                text = entry.beautyOfContemplation,
                style = MaterialTheme.typography.bodySmall.copy(textDirection = TextDirection.Rtl),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 3,
                overflow = TextOverflow.Ellipsis
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = onStudySpotlight,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                ) {
                    Text("استكشف الدليل العلمي")
                }
                if (onOpenInQuran != null && miracle.relatedSurahNumber != null && miracle.relatedAyahNumber != null) {
                    OutlinedButton(
                        onClick = { onOpenInQuran(miracle.relatedSurahNumber, miracle.relatedAyahNumber) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.height(48.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("في المصحف")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EnhancedContemplationMiracleCard(
    miracle: MiracleItem,
    backingEntry: ContemplationMiracleEntry,
    record: ContemplationStudyRecord?,
    onClickStudy: () -> Unit,
    onToggleStudied: () -> Unit,
    onOpenAyahInQuran: ((surahNumber: Int, ayahNumber: Int, autoPlay: Boolean) -> Unit)? = null,
    onCopy: () -> Unit = {},
    onShare: () -> Unit = {}
) {
    val isStudied = record?.isStudied == true
    val isQuizPassed = record?.quizAnsweredCorrectly == true
    val isQuran = miracle.sourceType == MiracleSourceType.QURAN_MIRACLE
    var expanded by rememberSaveable(miracle.id) { mutableStateOf(false) }

    GoldFramedCard(
        modifier = Modifier
            .fillMaxWidth()
            .widthIn(max = 760.dp)
            .clickable(onClick = onClickStudy)
            .testTag("miracle_card_${miracle.id}")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        color = if (isQuran) MaterialTheme.colorScheme.primaryContainer else GoldContainer,
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = miracle.sourceType.labelArabic,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = if (isQuran) MaterialTheme.colorScheme.onPrimaryContainer else EmeraldPrimary,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = miracle.category.labelArabic,
                            style = MaterialTheme.typography.labelSmall,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    if (isQuizPassed) {
                        Surface(
                            color = GoldContainer,
                            shape = RoundedCornerShape(50)
                        ) {
                            Text(
                                text = "اختبار متقن ★",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = EmeraldPrimary,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.Default.Verified,
                        contentDescription = "موثّق",
                        tint = GoldAccent,
                        modifier = Modifier.size(18.dp)
                    )
                    IconButton(onClick = onCopy, modifier = Modifier.testTag("copy_miracle_card_${miracle.id}")) {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = "نسخ الإعجاز العلمي",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = onToggleStudied, modifier = Modifier.testTag("toggle_studied_miracle_${miracle.id}")) {
                        Icon(
                            imageVector = Icons.Default.CheckCircle,
                            contentDescription = "تحديد كمدروس",
                            tint = if (isStudied) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                        )
                    }
                }
            }

            // 1. العنوان
            Text(
                text = miracle.title,
                style = MaterialTheme.typography.titleLarge.copy(textDirection = TextDirection.Rtl),
                fontWeight = FontWeight.Bold
            )

            // 2. نص الآية أو الحديث
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = miracle.verseOrHadithText,
                        fontFamily = if (isQuran) AmiriQuranFontFamily else AmiriFontFamily,
                        fontSize = 19.sp,
                        lineHeight = 34.sp,
                        style = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Rtl),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    if (miracle.scriptureReference.isNotBlank()) {
                        Text(
                            text = miracle.scriptureReference,
                            style = MaterialTheme.typography.labelMedium.copy(textDirection = TextDirection.Rtl),
                            color = MaterialTheme.colorScheme.secondary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // 3. الشرح العلمي (قابل للتوسيع داخل البطاقة)
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = "الشرح العلمي:",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = miracle.scientificExplanation,
                    style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Rtl),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = if (expanded) Int.MAX_VALUE else 4,
                    overflow = TextOverflow.Ellipsis
                )

                AnimatedVisibility(visible = expanded) {
                    Column(
                        modifier = Modifier.padding(top = 6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.48f),
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = "🌿 جمال التأمل والمعنى الإيماني:",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = backingEntry.beautyOfContemplation,
                                    style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Rtl)
                                )
                            }
                        }
                        Text(
                            text = "التحقيق الشرعي: ${backingEntry.authenticityNote}",
                            style = MaterialTheme.typography.bodySmall.copy(textDirection = TextDirection.Rtl),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                TextButton(
                    onClick = { expanded = !expanded },
                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 2.dp),
                    modifier = Modifier
                        .height(48.dp)
                        .testTag("expand_miracle_${miracle.id}")
                ) {
                    Icon(
                        imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(if (expanded) "طيّ التفاصيل" else "قراءة الشرح الكامل ومعنى التأمل")
                }
            }

            // 4. المصدر العلمي الموثق
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Science,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "المصدر العلمي الموثّق: ${miracle.verifiedScientificSource}",
                        style = MaterialTheme.typography.labelMedium.copy(textDirection = TextDirection.Rtl),
                        color = MaterialTheme.colorScheme.secondary,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            // 5. أزرار الربط المباشر بالمصحف (للآيات المرتبطة)
            if (onOpenAyahInQuran != null && miracle.relatedSurahNumber != null && miracle.relatedAyahNumber != null) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AssistChip(
                        onClick = { onOpenAyahInQuran(miracle.relatedSurahNumber, miracle.relatedAyahNumber, false) },
                        label = { Text("اقرأ الآية وتفسيرها بالمصحف") },
                        leadingIcon = { Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.testTag("miracle_open_quran_${miracle.id}")
                    )
                    AssistChip(
                        onClick = { onOpenAyahInQuran(miracle.relatedSurahNumber, miracle.relatedAyahNumber, true) },
                        label = { Text("تلاوة الآية") },
                        leadingIcon = { Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        modifier = Modifier.testTag("miracle_play_quran_${miracle.id}")
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = if (record?.notes?.isNotBlank() == true) "✓ مسجّل بملاحظاتك" else if (isStudied) "✓ تمت الدراسة" else "اضغط للدراسة والاختبار والتوثيق ←",
                    style = MaterialTheme.typography.labelLarge.copy(textDirection = TextDirection.Rtl),
                    color = if (isStudied) MaterialTheme.colorScheme.primary else GoldAccent,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onShare,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("share_miracle_card_${miracle.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Share,
                            contentDescription = "مشاركة ${miracle.title}",
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("مشاركة")
                    }
                    Button(
                        onClick = onClickStudy,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                    ) {
                        Text("ادرس وتعلّم وسجّل")
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ContemplationStudySheet(
    miracle: MiracleItem,
    entry: ContemplationMiracleEntry,
    existingRecord: ContemplationStudyRecord?,
    onDismiss: () -> Unit,
    onSaveStudy: (isStudied: Boolean, quizPassed: Boolean, confidenceLevel: Int, notes: String) -> Unit,
    onOpenAyahInQuran: (surahNumber: Int, ayahNumber: Int, autoPlay: Boolean) -> Unit,
    onCopyEntry: () -> Unit,
    onShareEntry: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var notesInput by remember(entry.id) { mutableStateOf(existingRecord?.notes ?: "") }
    var isStudied by remember(entry.id) { mutableStateOf(existingRecord?.isStudied ?: false) }
    var confidenceLevel by remember(entry.id) { mutableIntStateOf(existingRecord?.confidenceLevel ?: 2) }
    var selectedQuizOption by remember(entry.id) { mutableIntStateOf(-1) }
    var quizPassed by remember(entry.id) { mutableStateOf(existingRecord?.quizAnsweredCorrectly ?: false) }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = GoldContainer,
                    shape = RoundedCornerShape(50)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Default.Verified, contentDescription = null, tint = EmeraldPrimary, modifier = Modifier.size(16.dp))
                        Text(
                            text = entry.sourceType.labelArabic,
                            color = EmeraldPrimary,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onCopyEntry) {
                        Icon(Icons.Default.ContentCopy, contentDescription = "نسخ الفائدة")
                    }
                    IconButton(onClick = onShareEntry) {
                        Icon(Icons.Default.Share, contentDescription = "مشاركة الفائدة")
                    }
                }
            }

            Text(
                text = entry.titleArabic,
                style = MaterialTheme.typography.headlineSmall.copy(textDirection = TextDirection.Rtl),
                fontWeight = FontWeight.Bold
            )

            // Authentic Scripture Box
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .border(1.dp, OliveGoldBorder.copy(alpha = 0.45f), RoundedCornerShape(16.dp))
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = entry.scriptureText,
                        fontFamily = if (entry.sourceType == MiracleSourceType.QURAN_MIRACLE) AmiriQuranFontFamily else AmiriFontFamily,
                        fontSize = 21.sp,
                        lineHeight = 38.sp,
                        style = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Rtl)
                    )
                    Text(
                        text = "التخريج والمصدر: ${entry.sourceReference}",
                        style = MaterialTheme.typography.labelLarge.copy(textDirection = TextDirection.Rtl),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Text(
                        text = "درجة التوثيق: ${entry.authenticityNote}",
                        style = MaterialTheme.typography.bodySmall.copy(textDirection = TextDirection.Rtl),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (entry.relatedSurahNumber != null && entry.relatedAyahNumber != null) {
                        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            AssistChip(
                                onClick = {
                                    onOpenAyahInQuran(entry.relatedSurahNumber, entry.relatedAyahNumber, false)
                                },
                                label = { Text("اقرأ الآية وتفسيرها وإعرابها في المصحف") },
                                leadingIcon = { Icon(Icons.AutoMirrored.Filled.MenuBook, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            )
                            AssistChip(
                                onClick = {
                                    onOpenAyahInQuran(entry.relatedSurahNumber, entry.relatedAyahNumber, true)
                                },
                                label = { Text("استمع بتلاوة الشيخ ماهر") },
                                leadingIcon = { Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            )
                        }
                    }
                }
            }

            // Beauty of Contemplation
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "🌿 جمال التأمل والمعنى الإيماني",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = entry.beautyOfContemplation,
                        style = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Rtl)
                    )
                }
            }

            // Verified Modern Scientific Proof
            Surface(
                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.4f),
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "🔬 الشرح العلمي والدراسات الحديثة (${entry.scientificDiscipline})",
                        style = MaterialTheme.typography.titleMedium.copy(textDirection = TextDirection.Rtl),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.secondary
                    )
                    Text(
                        text = miracle.scientificExplanation,
                        style = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Rtl)
                    )
                    Text(
                        text = "📚 المصدر العلمي الموثّق: ${miracle.verifiedScientificSource}",
                        style = MaterialTheme.typography.labelLarge.copy(textDirection = TextDirection.Rtl),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }

            HorizontalDivider()

            // Active Learning Check
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Default.Quiz, contentDescription = null, tint = GoldAccent)
                Text(
                    text = "تدرّب وتعلّم: تحقّق من فهمك",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            Text(
                text = entry.studyQuestion,
                style = MaterialTheme.typography.bodyLarge.copy(textDirection = TextDirection.Rtl),
                fontWeight = FontWeight.SemiBold
            )

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                entry.quizOptions.forEachIndexed { idx, opt ->
                    val isSelected = selectedQuizOption == idx
                    val isCorrect = idx == entry.correctOptionIndex
                    val chipBg = when {
                        selectedQuizOption == -1 -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                        isSelected && isCorrect -> MaterialTheme.colorScheme.primaryContainer
                        isSelected && !isCorrect -> MaterialTheme.colorScheme.errorContainer
                        else -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                    }
                    Surface(
                        color = chipBg,
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                selectedQuizOption = idx
                                if (idx == entry.correctOptionIndex) {
                                    quizPassed = true
                                    isStudied = true
                                }
                            }
                    ) {
                        Text(
                            text = opt,
                            style = MaterialTheme.typography.bodyMedium.copy(textDirection = TextDirection.Rtl),
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }
            }
            if (selectedQuizOption != -1) {
                Text(
                    text = if (selectedQuizOption == entry.correctOptionIndex) {
                        "✓ إجابة صحيحة! أحسنت الفهم والتعلّم."
                    } else {
                        "تأمّل الدليل العلمي أعلاه ثم حاول اختيار الإجابة الدقيقة."
                    },
                    style = MaterialTheme.typography.labelLarge.copy(textDirection = TextDirection.Rtl),
                    color = if (selectedQuizOption == entry.correctOptionIndex) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                )
            }

            HorizontalDivider()

            // Personal Study Recording & Confidence Tracker
            Text(
                text = "سجّل دراستك وملاحظاتك داخل التطبيق",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("تمت دراسة الموضوع واستيعابه", style = MaterialTheme.typography.bodyLarge)
                Switch(
                    checked = isStudied,
                    onCheckedChange = { isStudied = it }
                )
            }

            Text("مستوى الإتقان والحفظ:", style = MaterialTheme.typography.labelLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(1 to "قيد المراجعة", 2 to "فهم جيد", 3 to "إتقان وتثبيت").forEach { (lvl, lbl) ->
                    FilterChip(
                        selected = confidenceLevel == lvl,
                        onClick = { confidenceLevel = lvl },
                        label = { Text(lbl) }
                    )
                }
            }

            OutlinedTextField(
                value = notesInput,
                onValueChange = { notesInput = it },
                label = { Text("اكتب خلاصتك أو ما استنبطته أو مراجعك الإضافية") },
                minLines = 3,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("contemplation_study_notes_input")
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f).height(48.dp)
                ) {
                    Text("إغلاق")
                }
                Button(
                    onClick = {
                        onSaveStudy(isStudied, quizPassed, confidenceLevel, notesInput.trim())
                        onDismiss()
                    },
                    modifier = Modifier
                        .weight(1.5f)
                        .height(48.dp)
                        .testTag("contemplation_save_study_button")
                ) {
                    Text("حفظ وتوثيق الدراسة")
                }
            }

            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}
