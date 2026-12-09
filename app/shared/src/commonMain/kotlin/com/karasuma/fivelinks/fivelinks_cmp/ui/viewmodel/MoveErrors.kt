package com.karasuma.fivelinks.fivelinks_cmp.ui.viewmodel

/**
 * The engine reports rule violations in English (it is shared with the server),
 * so translate the ones a player can trigger before showing them.
 */
internal fun localizeMoveError(message: String?): String {
    val text = message.orEmpty()
    return when {
        text.startsWith("Game is over") -> "Ván đấu đã kết thúc."
        text.startsWith("It's not your turn") -> "Chưa đến lượt của bạn."
        text.startsWith("Card not in hand") -> "Thẻ mẫu này không có trên tay."
        text.startsWith("Cannot place on a corner") -> "Không thể đặt quân vào ô góc Hoa Cúc."
        text.startsWith("Position is already occupied") -> "Ô này đã có quân."
        text.startsWith("Cannot place a one-eyed jack") -> "Thẻ Rạn Men chỉ dùng để gỡ quân đối thủ."
        text.startsWith("Cannot place a card that is not the same") -> "Thẻ mẫu không khớp với ô trên đĩa gốm."
        text.startsWith("Remove requires a one-eyed Jack") -> "Cần thẻ Rạn Men để gỡ quân đối thủ."
        text.startsWith("no chip at") -> "Ô này không có quân để gỡ."
        text.startsWith("cannot remove own team's chip") -> "Không thể gỡ quân của xưởng mình."
        text.startsWith("cannot remove a chip that is glaze-protected") -> "Quân này đã Tráng Men Khóa, bất tử trước Rạn Men."
        text.startsWith("cannot remove a chip that is locked") -> "Quân đã khóa trong Mạch Ngũ Liên, không thể gỡ."
        text.startsWith("Jacks are never dead") -> "Thẻ Phóng Bút và Rạn Men không bao giờ bị khóa."
        text.endsWith("is not on the board") -> "Thẻ mẫu này không có trên đĩa gốm."
        text.endsWith("is not dead") -> "Thẻ mẫu này vẫn còn ô trống trên đĩa gốm."
        text.startsWith("cannot swap") -> "Chồng thẻ mẫu đã hết để đổi."
        text.startsWith("Tactical crafting is disabled") -> "Luật Phối Men & Lò Nung đang tắt."
        text.startsWith("Player does not hold both") -> "Bạn chưa chọn đủ 2 thẻ để Phối Men."
        text.startsWith("CraftPlace requires") -> "Phối Men Hợp Đôi cần 2 thẻ cùng bậc."
        text.startsWith("CraftRemove requires") -> "Phối Men Liền Mạch cần 2 thẻ liền bậc cùng bộ Tứ Quý."
        text.startsWith("CraftTuQuy requires") -> "Tứ Quý Khai Lò cần đủ 4 thẻ Mai · Cúc · Trúc · Tùng."
        text.startsWith("Player does not hold all 4") -> "Bạn chưa chọn đủ 4 thẻ Tứ Quý."
        text.startsWith("DivineWipe requires exactly") -> "Hỏa Biến Nhất Sắc cần đúng 5 thẻ trên tay."
        text.startsWith("Player does not hold all 5") -> "Bạn chưa chọn đủ 5 thẻ."
        text.startsWith("DivineWipe requires") -> "Hỏa Biến Nhất Sắc cần 5 thẻ cùng một bộ Tứ Quý."
        text.startsWith("Kiln fire is not full") -> "Cần đủ 3/3 Hỏa Lực Lò Nung để dùng Kỹ Nghệ Lò Gốm."
        text.startsWith("can only glaze own") -> "Chỉ có thể Tráng Men Khóa quân của mình."
        text.startsWith("chip is already glaze-protected") -> "Quân này đã được Tráng Men Khóa rồi."
        text.startsWith("chip is already locked") -> "Quân này đã khóa trong Mạch Ngũ Liên rồi."
        else -> "Nước đi không hợp lệ!"
    }
}
