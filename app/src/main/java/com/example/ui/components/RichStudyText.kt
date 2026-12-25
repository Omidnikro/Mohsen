package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Functions
import androidx.compose.material.icons.rounded.Lightbulb
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.i18n.LocalAppStrings

private sealed interface StudyLine {
    data class Formula(val text: String) : StudyLine
    data class Tip(val label: String, val text: String) : StudyLine
    data class Bullet(val text: String) : StudyLine
    data class Numbered(val badge: String, val text: String) : StudyLine
    data class VocabPair(val term: String, val meaning: String) : StudyLine
    data class Paragraph(val text: String) : StudyLine
}

private val NUMBERED_REGEX = Regex("^([0-9۰-۹]+)[.)]\\s*(.+)$")
private val TIP_PREFIXES = listOf(
    "نکته ریز:", "نکته:", "اشتباه رایج امتحان:", "اشتباه رایج:",
    "Key tip:", "Fine tip:", "Tip:", "Common exam trap:",
)

private fun parseStudyLines(raw: String, maxLines: Int? = null): List<StudyLine> {
    val lines = raw.lineSequence()
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .let { if (maxLines != null) it.take(maxLines) else it }
        .toList()

    return lines.map { line ->
        val matchedTip = TIP_PREFIXES.firstOrNull { line.startsWith(it, ignoreCase = true) }
        when {
            matchedTip != null -> {
                val body = line.removePrefix(matchedTip).trim()
                StudyLine.Tip(matchedTip.removeSuffix(":").trim(), body)
            }
            line.startsWith("•") || line.startsWith("- ") -> {
                val content = line.removePrefix("•").removePrefix("-").trim()
                if (looksLikeVocab(content)) {
                    val parts = content.split("=", limit = 2)
                    StudyLine.VocabPair(parts[0].trim(), parts[1].trim())
                } else {
                    StudyLine.Bullet(content)
                }
            }
            NUMBERED_REGEX.matches(line) -> {
                val m = NUMBERED_REGEX.find(line)!!
                StudyLine.Numbered(m.groupValues[1], m.groupValues[2].trim())
            }
            looksLikeVocab(line) -> {
                val parts = line.split("=", limit = 2)
                StudyLine.VocabPair(parts[0].trim(), parts[1].trim())
            }
            line.contains("=") && line.length <= 96 && !line.endsWith(".") -> {
                StudyLine.Formula(line)
            }
            else -> StudyLine.Paragraph(line)
        }
    }
}

private fun looksLikeVocab(line: String): Boolean {
    if (!line.contains("=")) return false
    val parts = line.split("=", limit = 2)
    if (parts.size != 2) return false
    val left = parts[0].trim()
    val right = parts[1].trim()
    val leftAsciiWords = left.split(" ").size <= 4 && left.all { it in 'A'..'Z' || it in 'a'..'z' || it == ' ' || it == '/' || it == '\'' }
    val rightHasMath = right.contains("+") || right.contains("÷") || right.contains("×") || right.contains("(")
    return leftAsciiWords && left.isNotEmpty() && right.isNotEmpty() && !rightHasMath && right.length <= 36
}

/**
 * Visually rich renderer for course notes, formulas, exam tips, and vocabulary.
 * Turns plain text blocks into formula boxes, golden tip callouts, colored bullets,
 * numbered steps, and bilingual vocab badges for effortless reading.
 */
@Composable
fun RichStudyText(
    text: String,
    accentColor: Color,
    modifier: Modifier = Modifier,
    compactPreview: Boolean = false,
) {
    val strings = LocalAppStrings.current
    val parsed = remember(text, compactPreview) {
        parseStudyLines(text, maxLines = if (compactPreview) 2 else null)
    }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(if (compactPreview) 5.dp else 7.dp),
    ) {
        parsed.forEach { block ->
            when (block) {
                is StudyLine.Formula -> {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = accentColor.copy(alpha = 0.09f),
                        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.28f)),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(accentColor.copy(alpha = 0.16f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Functions,
                                    contentDescription = strings.richFormulaLabel,
                                    tint = accentColor,
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                            Text(
                                text = block.text,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    lineHeight = 20.sp,
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = if (compactPreview) 1 else 3,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }

                is StudyLine.Tip -> {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(modifier = Modifier.fillMaxWidth().height(IntrinsicSize.Min)) {
                            Box(
                                modifier = Modifier
                                    .width(4.dp)
                                    .fillMaxHeight()
                                    .padding(vertical = 4.dp)
                                    .background(MaterialTheme.colorScheme.secondary, RoundedCornerShape(4.dp))
                            )
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 10.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.Top,
                                horizontalArrangement = Arrangement.spacedBy(7.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Lightbulb,
                                    contentDescription = strings.richTipLabel,
                                    tint = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier
                                        .padding(top = 2.dp)
                                        .size(16.dp),
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                                    Text(
                                        text = block.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    )
                                    Text(
                                        text = block.text,
                                        style = MaterialTheme.typography.bodySmall.copy(lineHeight = 19.sp),
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        maxLines = if (compactPreview) 1 else Int.MAX_VALUE,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }

                is StudyLine.Bullet -> {
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(horizontal = 2.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(top = 7.dp)
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(accentColor)
                        )
                        Text(
                            text = block.text,
                            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 21.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = if (compactPreview) 1 else Int.MAX_VALUE,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                is StudyLine.Numbered -> {
                    Row(
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(20.dp)
                                .clip(CircleShape)
                                .background(accentColor.copy(alpha = 0.14f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = block.badge,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = accentColor,
                            )
                        }
                        Text(
                            text = block.text,
                            style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 21.sp),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = if (compactPreview) 1 else Int.MAX_VALUE,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                is StudyLine.VocabPair -> {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = block.term,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Bold,
                                color = accentColor,
                            )
                            Text(
                                text = block.meaning,
                                style = MaterialTheme.typography.bodySmall,
                                fontWeight = FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                        }
                    }
                }

                is StudyLine.Paragraph -> {
                    Text(
                        text = block.text,
                        style = MaterialTheme.typography.bodyMedium.copy(lineHeight = 22.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = if (compactPreview) 2 else Int.MAX_VALUE,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
