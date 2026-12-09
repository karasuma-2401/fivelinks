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
import fivelinks_cmp.app.shared.generated.resources.seal_hoa_luc
import fivelinks_cmp.app.shared.generated.resources.seal_phoi_men
import fivelinks_cmp.app.shared.generated.resources.seal_phong_but
import fivelinks_cmp.app.shared.generated.resources.seal_ran_men
import fivelinks_cmp.app.shared.generated.resources.seal_trien_son
import fivelinks_cmp.app.shared.generated.resources.seal_tu_quy
import org.jetbrains.compose.resources.DrawableResource
import org.jetbrains.compose.resources.painterResource

@Composable
fun RulesDialog(
    onDismiss: () -> Unit
) {
    ChuDauDialogFrame(
        onDismiss = onDismiss,
        eyebrow = "SỔ LUẬT XƯỞNG GỐM",
        title = "Luật Chơi Họa Men",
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
                title = "Thập Nhị Mẫu Gốm",
                subtitle = "PHÔI ĐĨA SỨ 10×10"
            ) {
                RuleItem(
                    text = "Phôi đĩa 10×10 gồm 96 ô thuộc 4 bộ Tứ Quý (Hoa Mai · Hoa Cúc · Lá Trúc · Tán Tùng) đánh số liên hoàn 1 → 12: 1 (Độc Bản), 2–10, 11 (Trân Phẩm), 12 (Kiệt Tác) và 4 góc Hoa Cúc tự do."
                )
                RuleItem(
                    text = "Nối 5 quân thẳng hàng (ngang, dọc, chéo) để Kết Mạch Ngũ Liên."
                )
                RuleItem(
                    tag = "PHÓNG BÚT",
                    sealDrawable = Res.drawable.seal_phong_but,
                    tagColor = TeamBlue,
                    title = "Thẻ kỹ nghệ điểm men tự do",
                    text = "Đặt 1 quân vào bất kỳ ô trống nào (độc lập ngoài vòng số 1–12)."
                )
                RuleItem(
                    tag = "RẠN MEN",
                    sealDrawable = Res.drawable.seal_ran_men,
                    tagColor = TamThaiSon,
                    title = "Thẻ kỹ nghệ gỡ quân đối thủ",
                    text = "Vung búa gốm gỡ 1 quân chưa khóa và chưa Tráng Men Khóa của đối thủ."
                )
                RuleItem(
                    text = "Đổi thẻ khóa: Chọn thẻ hết ô trống trên đĩa để rút thẻ mới."
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            RuleSection(
                number = "02",
                title = "Phối Men Tứ Quý",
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
                    title = "2 thẻ liền bậc cùng bộ Tứ Quý",
                    text = "Vòng bậc khép kín không khuyết số: 1 (Độc Bản) → 2 … 10 → 11 (Trân) → 12 (Kiệt) → nối vòng lại 1. Ghép 2 thẻ liền kề cùng bộ để gỡ 1 quân chưa khóa."
                )
                RuleItem(
                    tag = "TỨ QUÝ KHAI LÒ",
                    sealDrawable = Res.drawable.seal_tu_quy,
                    tagColor = TamThaiLuc,
                    title = "4 thẻ đủ 4 mùa Mai · Cúc · Trúc · Tùng",
                    text = "Đặt 1 quân tự do và tự động Tráng Men Khóa (viền vàng bảo hộ, bất tử trước Rạn Men & Hỏa Biến)."
                )
                RuleItem(
                    tag = "HỎA BIẾN NHẤT SẮC",
                    sealDrawable = Res.drawable.seal_hoa_luc,
                    tagColor = GoldAccent,
                    title = "5 thẻ cùng một bộ Tứ Quý",
                    text = "Quét sạch mọi quân chưa khóa của đối thủ trên đĩa (mạch Ngũ Liên và quân đã Tráng Men Khóa vẫn được bảo vệ)."
                )
            }

            Spacer(modifier = Modifier.height(12.dp))

            RuleSection(
                number = "03",
                title = "Hỏa Lực Lò Nung",
                subtitle = "KỸ NGHỆ LÒ GỐM (0/3)"
            ) {
                RuleItem(
                    text = "Tích +1 Hỏa Lực (tối đa 3/3) khi đánh thẻ Tam Quý (1 Độc Bản · 11 Trân · 12 Kiệt), đặt quân cạnh 4 góc Hoa Cúc, chặn mạch từ 2 quân đối thủ, hoặc dùng Rạn Men gỡ quân."
                )
                RuleItem(
                    tag = "KỸ NGHỆ 3/3",
                    sealDrawable = Res.drawable.seal_hoa_luc,
                    tagColor = GoldAccent,
                    title = "Tiêu 3 Hỏa Lực thay cho đánh thẻ",
                    text = "Chạm biểu tượng Lò 3/3 cạnh tên bạn để chọn 1 trong 3: Điểm Men tự do · Rạn Men gỡ quân · Tráng Men Khóa vĩnh viễn 1 quân của mình."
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
