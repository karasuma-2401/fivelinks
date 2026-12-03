package com.karasuma.fivelinks.fivelinks_cmp.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.BrandRed
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.ChuDauCalligraphyFont
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.ChuDauSerifFamily
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.CobaltMid
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.FiveLinksTheme
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.GoldAccent
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.MenTroTrauBase
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.MenTroTrauLight
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.TamThaiLuc
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.TamThaiSon
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.TeamBlue
import fivelinks_cmp.app.shared.generated.resources.Res
import fivelinks_cmp.app.shared.generated.resources.seal_phoi_men
import fivelinks_cmp.app.shared.generated.resources.seal_phong_but
import fivelinks_cmp.app.shared.generated.resources.seal_ran_men
import fivelinks_cmp.app.shared.generated.resources.seal_trien_son
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

@Composable
fun RulesDialog(
    onDismiss: () -> Unit
) {
    ChuDauDialogFrame(
        onDismiss = onDismiss,
        eyebrow = "SỔ LUẬT XƯỞNG GỐM",
        title = "Luật Chơi Five Links",
        maxWidth = 460.dp,
        maxHeight = 660.dp,
        footer = {
            BoOCartoucheButton(
                title = "Đã Hiểu",
                style = PorcelainPlaqueStyle.COBALT_PRIMARY,
                onClick = onDismiss
            )
        }
    ) {
        Column(
            modifier = Modifier
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 10.dp)
        ) {
            RuleSection(
                number = "01",
                title = "Họa Men Kết Mạch",
                subtitle = "PHÔI ĐĨA SỨ 10×10"
            ) {
                RuleItem(
                    text = "Phôi đĩa 10×10 gồm 96 ô Tứ Quý (2–10, P Phượng, L Long, Ấ Ấn) và 4 góc Hoa Cúc tự do."
                )
                RuleItem(
                    text = "Nối 5 quân thẳng hàng (ngang, dọc, chéo) để Kết Mạch Ngũ Liên."
                )
                RuleItem(
                    tag = "PHÓNG BÚT",
                    sealDrawable = Res.drawable.seal_phong_but,
                    tagColor = TeamBlue,
                    title = "Điểm men tự do",
                    text = "Đặt 1 quân vào bất kỳ ô trống nào."
                )
                RuleItem(
                    tag = "RẠN MEN",
                    sealDrawable = Res.drawable.seal_ran_men,
                    tagColor = TamThaiSon,
                    title = "Gỡ quân đối thủ",
                    text = "Vung búa gốm gỡ 1 quân chưa khóa của đối thủ."
                )
                RuleItem(
                    text = "Đổi thẻ khóa: Chọn thẻ hết ô trống trên đĩa để rút thẻ mới."
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            RuleSection(
                number = "02",
                title = "Phối Men Hỏa Biến",
                subtitle = "CHẾ ĐỘ CHIẾN THUẬT"
            ) {
                RuleItem(
                    tag = "HỢP ĐÔI",
                    sealDrawable = Res.drawable.seal_phoi_men,
                    tagColor = TeamBlue,
                    title = "2 thẻ cùng bậc",
                    text = "Đặt 1 quân tự do rồi rút lại 2 thẻ mới."
                )
                RuleItem(
                    tag = "LIỀN MẠCH",
                    sealDrawable = Res.drawable.seal_ran_men,
                    tagColor = TamThaiSon,
                    title = "2 thẻ liền bậc cùng bộ",
                    text = "Gỡ 1 quân chưa khóa bằng hai thẻ liền bậc cùng bộ. Cuối dãy là 10 → thẻ quyền năng → P → L → Ấ. Ấ cũng nối với 2."
                )
                RuleItem(
                    tag = "HỎA BIẾN",
                    tagIcon = LineIcon.KilnFlame,
                    tagColor = GoldAccent,
                    title = "5 thẻ liền mạch cùng bộ",
                    text = "Quét sạch mọi quân đối thủ, kể cả mạch đã khóa!"
                )
                RuleItem(
                    tag = "KHÓA MẠCH",
                    sealDrawable = Res.drawable.seal_trien_son,
                    tagColor = TamThaiLuc,
                    title = "Nung khóa mạch Ngũ Liên",
                    text = "Mạch 5 quân đã kết ánh ngọc chín, bất tử trước Rạn Men."
                )
            }
        }
    }
}

@Composable
private fun RuleSection(
    number: String,
    title: String,
    subtitle: String,
    content: @Composable () -> Unit
) {
    val isNight = FiveLinksTheme.colors.isNight
    val cardBg = if (isNight) Color(0xFF241E19) else MenTroTrauBase.copy(alpha = 0.58f)
    val rim = MaterialTheme.colorScheme.primary.copy(alpha = if (isNight) 0.25f else 0.20f)
    val shape = RoundedCornerShape(18.dp)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(cardBg)
            .border(1.dp, rim, shape)
            .padding(16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            // Square vermilion kiln-stamp chapter numeral
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(RoundedCornerShape(9.dp))
                    .background(TamThaiSon.copy(alpha = 0.12f))
                    .border(1.dp, TamThaiSon.copy(alpha = 0.45f), RoundedCornerShape(9.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = number,
                    fontFamily = ChuDauSerifFamily,
                    fontSize = 15.sp,
                    lineHeight = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = TamThaiSon
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column {
                Text(
                    text = title,
                    fontFamily = ChuDauCalligraphyFont,
                    fontSize = 22.sp,
                    lineHeight = 27.sp,
                    fontWeight = FontWeight.Normal,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    fontSize = 9.sp,
                    lineHeight = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.4.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(modifier = Modifier.height(12.dp))
        Column(verticalArrangement = Arrangement.spacedBy(11.dp)) {
            content()
        }
    }
}

@Composable
private fun RuleItem(
    text: String,
    title: String? = null,
    tag: String? = null,
    tagIcon: LineIcon? = null,
    sealDrawable: DrawableResource? = null,
    tagColor: Color = BrandRed
) {
    val hasBadge = tag != null || tagIcon != null || sealDrawable != null
    Row(verticalAlignment = Alignment.Top) {
        if (!hasBadge) {
            Box(
                modifier = Modifier
                    .padding(top = 6.dp)
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(CobaltMid)
            )
            Spacer(modifier = Modifier.width(10.dp))
        } else if (sealDrawable != null) {
            Image(
                painter = painterResource(sealDrawable),
                contentDescription = null,
                contentScale = ContentScale.Fit,
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(26.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
        } else if (tagIcon != null) {
            Box(
                modifier = Modifier
                    .padding(top = 2.dp)
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(tagColor.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                LineIconView(
                    icon = tagIcon,
                    color = tagColor,
                    modifier = Modifier.size(16.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
        }
        Column(modifier = Modifier.fillMaxWidth()) {
            if (tag != null) {
                Text(
                    text = tag,
                    fontSize = 10.sp,
                    lineHeight = 12.sp,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 0.9.sp,
                    color = tagColor,
                    modifier = Modifier.padding(bottom = 2.dp)
                )
            }
            if (title != null) {
                Text(
                    text = title,
                    fontSize = 13.sp,
                    lineHeight = 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.padding(bottom = 2.dp)
                )
            }
            Text(
                text = text,
                fontSize = 12.sp,
                lineHeight = 17.sp,
                color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.84f)
            )
        }
    }
}
