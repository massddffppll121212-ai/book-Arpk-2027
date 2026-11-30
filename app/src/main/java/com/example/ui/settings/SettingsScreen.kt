package com.example.ui.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.FormatSize
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.ArabicFontOption
import com.example.data.model.ColorPaletteOption
import com.example.data.model.EnglishFontOption
import com.example.data.model.FontSizeOption
import com.example.data.model.Grade
import com.example.ui.theme.LocalEnglishFontFamily
import com.example.ui.theme.paletteSwatchColor
import com.example.ui.theme.tashkeelText

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
  currentGrade: Grade,
  darkModeEnabled: Boolean?,
  colorPalette: ColorPaletteOption,
  arabicFont: ArabicFontOption,
  englishFont: EnglishFontOption,
  fontSizeOption: FontSizeOption,
  tashkeelEnabled: Boolean,
  onDarkModeChange: (Boolean?) -> Unit,
  onColorPaletteChange: (ColorPaletteOption) -> Unit,
  onArabicFontChange: (ArabicFontOption) -> Unit,
  onEnglishFontChange: (EnglishFontOption) -> Unit,
  onFontSizeChange: (FontSizeOption) -> Unit,
  onTashkeelChange: (Boolean) -> Unit,
  onChangeGradeClick: () -> Unit,
  onBackClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Scaffold(
    modifier = modifier.fillMaxSize(),
    containerColor = MaterialTheme.colorScheme.background,
    contentWindowInsets = WindowInsets.safeDrawing,
    topBar = {
      TopAppBar(
        title = {
          Text(
            text = stringResource(id = R.string.settings_screen_title),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
          )
        },
        navigationIcon = {
          IconButton(
            onClick = onBackClick,
            modifier = Modifier.testTag("settings_back_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Filled.ArrowBack,
              contentDescription = stringResource(id = R.string.cd_back),
            )
          }
        },
        colors =
          TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background,
            titleContentColor = MaterialTheme.colorScheme.onBackground,
          ),
      )
    },
  ) { innerPadding ->
    Box(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      Column(
        modifier =
          Modifier.widthIn(max = 620.dp)
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        SettingsCard(title = "الصف الدراسي المحفوظ", icon = Icons.Default.School) {
          Text(
            text = "الصف الحالي: ${currentGrade.displayName}",
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Button(
            onClick = onChangeGradeClick,
            shape = RoundedCornerShape(14.dp),
            modifier =
              Modifier.fillMaxWidth().height(52.dp).testTag("settings_change_grade_button"),
          ) {
            Icon(imageVector = Icons.Default.SwapHoriz, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("تغيير الصف الدراسي")
          }
        }

        SettingsCard(title = "الألوان والمظهر", icon = Icons.Default.Palette) {
          Text(
            text = "وضع الإضاءة",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            FilterChip(
              selected = darkModeEnabled == null,
              onClick = { onDarkModeChange(null) },
              label = { Text("تلقائي") },
              modifier = Modifier.weight(1f),
            )
            FilterChip(
              selected = darkModeEnabled == false,
              onClick = { onDarkModeChange(false) },
              label = { Text("فاتح") },
              modifier = Modifier.weight(1f),
            )
            FilterChip(
              selected = darkModeEnabled == true,
              onClick = { onDarkModeChange(true) },
              label = { Text("داكن") },
              modifier = Modifier.weight(1f),
            )
          }

          Text(
            text = "نظام الألوان القابل للتخصيص",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            ColorPaletteOption.entries.forEach { option ->
              FilterChip(
                selected = colorPalette == option,
                onClick = { onColorPaletteChange(option) },
                leadingIcon = {
                  Box(
                    modifier =
                      Modifier.size(16.dp)
                        .clip(CircleShape)
                        .background(paletteSwatchColor(option))
                  )
                },
                label = { Text(option.displayName) },
                modifier = Modifier.testTag("palette_chip_${option.key}"),
              )
            }
          }
          Text(
            text = colorPalette.description,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }

        SettingsCard(title = "الخطوط وحجم النص والتشكيل", icon = Icons.Default.FormatSize) {
          Text(
            text = "الخط العربي (3 خطوط)",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            ArabicFontOption.entries.forEach { option ->
              FilterChip(
                selected = arabicFont == option,
                onClick = { onArabicFontChange(option) },
                label = { Text(option.displayName) },
                modifier = Modifier.testTag("arabic_font_chip_${option.key}"),
              )
            }
          }

          Text(
            text = "الخط الإنجليزي (3 خطوط لمادة اللغة الإنجليزية)",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            EnglishFontOption.entries.forEach { option ->
              FilterChip(
                selected = englishFont == option,
                onClick = { onEnglishFontChange(option) },
                label = { Text(option.displayName) },
                modifier = Modifier.testTag("english_font_chip_${option.key}"),
              )
            }
          }

          Text(
            text = "حجم الخط",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            FontSizeOption.entries.forEach { option ->
              FilterChip(
                selected = fontSizeOption == option,
                onClick = { onFontSizeChange(option) },
                label = { Text(option.displayName) },
                modifier = Modifier.testTag("font_size_chip_${option.name.lowercase()}"),
              )
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = "تفعيل التشكيل",
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = "إظهار الحركات الإعرابية على النصوص التعليمية",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Switch(
              checked = tashkeelEnabled,
              onCheckedChange = onTashkeelChange,
              modifier = Modifier.testTag("tashkeel_switch"),
            )
          }

          Surface(
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
            modifier = Modifier.fillMaxWidth(),
          ) {
            Column(
              modifier = Modifier.fillMaxWidth().padding(14.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                  imageVector = Icons.Default.TextFields,
                  contentDescription = null,
                  tint = MaterialTheme.colorScheme.primary,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                  text = "معاينة حية للخط والتشكيل",
                  style = MaterialTheme.typography.labelLarge,
                  color = MaterialTheme.colorScheme.primary,
                )
              }
              Text(
                text = tashkeelText("مَعاً نَحْوَ جِيلٍ مُتَعَلِّمٍ وَمُبْدِعٍ فِي مَنَاهِجِ اليَمَنِ."),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.testTag("settings_arabic_preview"),
              )
              Text(
                text = "English Subject Preview • Unit 1",
                style =
                  MaterialTheme.typography.bodyMedium.copy(
                    fontFamily = LocalEnglishFontFamily.current
                  ),
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f),
                modifier = Modifier.testTag("settings_english_preview"),
              )
            }
          }
        }

        SettingsCard(title = "عن التطبيق", icon = Icons.Default.Info) {
          Text(
            text = stringResource(id = R.string.app_name),
            style = MaterialTheme.typography.bodyLarge,
            fontWeight = FontWeight.SemiBold,
          )
          Text(
            text = tashkeelText("مَعاً نَحْوَ جِيلٍ مُتَعَلِّمٍ وَمُبْدِعٍ."),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Text(
            text =
              "يعمل محلياً بدون حساب أو رقم هاتف أو بريد إلكتروني، مع حفظ الصف والتفضيلات في DataStore والكتب والوحدات والدروس في Room.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }
  }
}

@Composable
private fun SettingsCard(
  title: String,
  icon: ImageVector,
  content: @Composable () -> Unit,
) {
  Card(
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = MaterialTheme.colorScheme.primary,
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
          text = title,
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.Bold,
        )
      }
      content()
    }
  }
}
