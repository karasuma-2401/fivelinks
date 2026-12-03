package com.karasuma.fivelinks.fivelinks_cmp.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.BrandDark
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.BrandRed
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.CobaltMid
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.GoldAccent
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.PureWhite
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.TamThaiSon
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.TeamBlue

private data class OnboardingStep(
    val stepNumber: String,
    val title: String,
    val subtitle: String,
    val icon: LineIcon,
    val iconBgColor: Color,
    val iconColor: Color,
    val points: List<Pair<String?, String>>,
)

@Composable
fun OnboardingDialog(
    onDismiss: () -> Unit,
    onComplete: () -> Unit = onDismiss,
) {
    val steps = remember {
        listOf(
            OnboardingStep(
                stepNumber = "01 / 04",
                title = "Kết Mạch Ngũ Liên",
                subtitle = "MỤC TIÊU TRÊN PHÔI ĐĨA SỨ",
                icon = LineIcon.Sparkle,
                iconBgColor = TeamBlue.copy(alpha = 0.14f),
                iconColor = TeamBlue,
                points = listOf(
                    "NỐI 5 VIÊN GỐM" to "Chọn thẻ mẫu Tứ Quý (Hoa Mai, Hoa Cúc, Lá Trúc, Tán Tùng) để điểm men nối liền 5 viên thẳng hàng ngang, dọc hoặc chéo.",
                    "4 GÓC HOA CÚC TÂM" to "Bốn ô góc vẽ hoa cúc lam là ô tự do vĩnh viễn, được tính vào mạch cho cả hai xưởng.",
                    "ĐIỀU KIỆN THẮNG" to "Kết đủ số mạch Ngũ Liên quy định của ván đấu (1 mạch cho ván nhanh, 2 mạch cho ván chuẩn).",
                ),
            ),
            OnboardingStep(
                stepNumber = "02 / 04",
                title = "Thẻ Phóng Bút Rạn Men",
                subtitle = "HAI THẺ QUYỀN NĂNG",
                icon = LineIcon.Crosshair,
                iconBgColor = BrandRed.copy(alpha = 0.14f),
                iconColor = BrandRed,
                points = listOf(
                    "PHÓNG BÚT (Điểm tự do)" to "Phóng nét bút lam để điểm 1 viên men lên bất kỳ ô trống nào trên đĩa sứ.",
                    "RẠN MEN (Gỡ quân)" to "Vung búa gốm gỡ 1 viên men chưa nung khóa của đối thủ khỏi đĩa.",
                    "ĐỔI THẺ HẾT Ô" to "Khi cả 2 ô mẫu trên đĩa đều đã kín men, chọn thẻ đó để đổi lấy thẻ mẫu mới.",
                ),
            ),
            OnboardingStep(
                stepNumber = "03 / 04",
                title = "Phối Men Chiến Thuật",
                subtitle = "GHÉP THẺ TẠO NƯỚC ĐẶC BIỆT",
                icon = LineIcon.KilnFlame,
                iconBgColor = GoldAccent.copy(alpha = 0.16f),
                iconColor = BrandDark,
                points = listOf(
                    "HỢP ĐÔI (2 thẻ cùng bậc)" to "Ghép 2 thẻ cùng bậc (ví dụ: đôi 7, đôi Long) để kích hoạt lượt Phóng Bút điểm men tự do.",
                    "LIỀN MẠCH (2 thẻ liên tiếp cùng bộ)" to "Ghép hai thẻ liền bậc cùng bộ để gỡ một quân chưa khóa. Thẻ quyền năng nằm giữa 10 và Phượng. Ấn cũng nối với 2.",
                    "RÚT BÙ ĐỦ THẺ" to "Sau khi Phối Men bằng 2 thẻ, bạn tự động rút lại đủ 2 thẻ mẫu mới.",
                ),
            ),
            OnboardingStep(
                stepNumber = "04 / 04",
                title = "Hỏa Biến Lò Nung",
                subtitle = "TUYỆT KỸ LẬT THẾ CỜ",
                icon = LineIcon.KilnFlame,
                iconBgColor = BrandRed.copy(alpha = 0.14f),
                iconColor = BrandRed,
                points = listOf(
                    "5 THẺ LIỀN MẠCH CÙNG BỘ" to "Khi trên tay hội tụ đủ 5 thẻ liên tiếp cùng một bộ Tứ Quý, bạn mở khóa hiện tượng Hỏa Biến.",
                    "QUÉT SẠCH MẶT ĐĨA" to "Kích hoạt Hỏa Biến sẽ quét vỡ toàn bộ quân và cả mạch đã khóa của xưởng đối phương!",
                    "XOAY CHUYỂN CỤC DIỆN" to "Vũ khí chiến lược đỉnh cao giúp lật ngược thế cờ ngay cả ở phút chót.",
                ),
            ),
        )
    }

    var currentStepIndex by remember { mutableIntStateOf(0) }
    val step = steps[currentStepIndex]
    val isLastStep = currentStepIndex == steps.lastIndex

    ChuDauDialogFrame(
        onDismiss = onDismiss,
        eyebrow = "HƯỚNG DẪN NHANH · ${step.stepNumber}",
        title = step.title,
        maxWidth = 440.dp,
        maxHeight = 640.dp,
        footer = {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Step Indicator Dots
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 10.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    steps.indices.forEach { index ->
                        val isSelected = index == currentStepIndex
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 4.dp)
                                .height(6.dp)
                                .width(if (isSelected) 22.dp else 6.dp)
                                .clip(CircleShape)
                                .background(if (isSelected) TamThaiSon else MaterialTheme.colorScheme.outlineVariant)
                                .clickable { currentStepIndex = index }
                                .semantics {
                                    contentDescription = "Trang ${index + 1} trên ${steps.size}"
                                },
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    TextButton(
                        onClick = { if (currentStepIndex > 0) currentStepIndex-- else onDismiss() },
                        modifier = Modifier.height(48.dp),
                    ) {
                        Text(
                            text = if (currentStepIndex > 0) "QUAY LẠI" else "BỎ QUA",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Box(modifier = Modifier.weight(1f)) {
                        BoOCartoucheButton(
                            title = if (isLastStep) "Bắt Đầu Chơi" else "Tiếp Theo",
                            style = if (isLastStep) PorcelainPlaqueStyle.CINNABAR_ACCENT else PorcelainPlaqueStyle.COBALT_PRIMARY,
                            onClick = {
                                if (isLastStep) onComplete() else currentStepIndex++
                            }
                        )
                    }
                }
            }
        }
    ) {
        AnimatedContent(
            targetState = currentStepIndex,
            transitionSpec = {
                val direction = if (targetState > initialState) 1 else -1
                (slideInHorizontally { width -> width * direction } + fadeIn())
                    .togetherWith(slideOutHorizontally { width -> -width * direction } + fadeOut())
            },
            modifier = Modifier
                .weight(1f, fill = false)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 22.dp, vertical = 12.dp),
        ) { targetIndex ->
            val current = steps[targetIndex]
            Column {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(18.dp))
                        .background(current.iconBgColor)
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(CircleShape)
                            .background(PureWhite.copy(alpha = 0.88f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        LineIconView(
                            icon = current.icon,
                            color = current.iconColor,
                            modifier = Modifier.size(24.dp),
                            strokeWidth = 2.4f,
                        )
                    }
                    Spacer(modifier = Modifier.width(14.dp))
                    Column {
                        Text(
                            text = current.subtitle,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.5.sp,
                            color = current.iconColor,
                        )
                        Text(
                            text = current.title,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                current.points.forEach { (label, detail) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.Top,
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(top = 6.dp)
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(CobaltMid),
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            if (label != null) {
                                Text(
                                    text = label,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    letterSpacing = 0.5.sp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                            Text(
                                text = detail,
                                fontSize = 12.sp,
                                lineHeight = 17.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

