package com.mobilesw.diet.ui.screens.settings

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.mobilesw.diet.R
import com.mobilesw.diet.ui.components.AppCard
import com.mobilesw.diet.ui.theme.DietTheme
import com.mobilesw.diet.ui.theme.MintSoft
import com.mobilesw.diet.ui.theme.WatermelonPink

/** 설정 화면 (담당: 팀원 2). Figma "06 설정" 참고. */
@Composable
fun SettingsScreen() {
    val context = LocalContext.current
    val url = "https://www.data.go.kr/data/15100070/standard.do"

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        // 상단 타이틀
        Text(
            text = "설정",
            style = MaterialTheme.typography.headlineLarge,
        )

        // 데이터 출처 섹션
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "데이터 출처",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            AppCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(MintSoft),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_database),
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "식품의약품안전처",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = "식품영양성분 데이터베이스",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }

                Spacer(Modifier.height(4.dp))

                Text(
                    text = "식품의약품안전처 「전국통합식품영양성분정보(음식)표준데이터」를 기반으로 학생식당 메뉴 100종의 100g당 열량·탄수화물·단백질·지방 값을 사용하여 섭취량에 맞춰 영양소를 계산합니다.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )

                Spacer(Modifier.height(4.dp))

                Text(
                    text = "www.data.go.kr/data/15100070/standard.do",
                    style = MaterialTheme.typography.bodyMedium,
                    color = WatermelonPink,
                    textDecoration = TextDecoration.Underline,
                    modifier = Modifier.clickable {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
                        context.startActivity(intent)
                    },
                )
            }
        }

        // 앱 정보 섹션
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = "앱 정보",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            AppCard {
                InfoRow(label = "앱 이름", value = "식단 기록")
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                InfoRow(label = "버전", value = "1.0.0")
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                InfoRow(label = "음식 데이터", value = "100종")
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                InfoRow(label = "프로젝트", value = "2026 모바일 소프트웨어")
            }
        }
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Preview(showBackground = true)
@Composable
private fun SettingsScreenPreview() {
    DietTheme {
        SettingsScreen()
    }
}
