package com.karasuma.fivelinks.fivelinks_cmp.ui.screens.tutorial

import com.karasuma.fivelinks.fivelinks_cmp.online.LocalProductTelemetry
import com.karasuma.fivelinks.fivelinks_cmp.protocol.ProductEventName
import com.karasuma.fivelinks.fivelinks_cmp.protocol.ProductContext

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.karasuma.fivelinks.fivelinks_cmp.PlatformBackHandler
import com.karasuma.fivelinks.fivelinks_cmp.domain.Board
import com.karasuma.fivelinks.fivelinks_cmp.domain.BoardPosition
import com.karasuma.fivelinks.fivelinks_cmp.domain.Card
import com.karasuma.fivelinks.fivelinks_cmp.domain.ChipMap
import com.karasuma.fivelinks.fivelinks_cmp.domain.ChipSequence
import com.karasuma.fivelinks.fivelinks_cmp.domain.Deck
import com.karasuma.fivelinks.fivelinks_cmp.domain.GameConfig
import com.karasuma.fivelinks.fivelinks_cmp.domain.GameState
import com.karasuma.fivelinks.fivelinks_cmp.domain.Hand
import com.karasuma.fivelinks.fivelinks_cmp.domain.Move
import com.karasuma.fivelinks.fivelinks_cmp.domain.Player
import com.karasuma.fivelinks.fivelinks_cmp.domain.Rank
import com.karasuma.fivelinks.fivelinks_cmp.domain.Suit
import com.karasuma.fivelinks.fivelinks_cmp.domain.Team
import com.karasuma.fivelinks.fivelinks_cmp.ui.components.BoOCartoucheButton
import com.karasuma.fivelinks.fivelinks_cmp.ui.components.BoardGrid
import com.karasuma.fivelinks.fivelinks_cmp.ui.components.ChuDauDialogFrame
import com.karasuma.fivelinks.fivelinks_cmp.ui.components.ChuDauScreenFrame
import com.karasuma.fivelinks.fivelinks_cmp.ui.components.GameHeader
import com.karasuma.fivelinks.fivelinks_cmp.ui.components.GameNotice
import com.karasuma.fivelinks.fivelinks_cmp.ui.components.GameNoticeBanner
import com.karasuma.fivelinks.fivelinks_cmp.ui.components.HandView
import com.karasuma.fivelinks.fivelinks_cmp.ui.components.LineIcon
import com.karasuma.fivelinks.fivelinks_cmp.ui.components.LineIconView
import com.karasuma.fivelinks.fivelinks_cmp.ui.components.PorcelainPlaqueStyle
import com.karasuma.fivelinks.fivelinks_cmp.ui.components.RulesDialog
import com.karasuma.fivelinks.fivelinks_cmp.ui.components.TacticalCraftingBar
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.ChuDauCalligraphyFont
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.CobaltInkDeep
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.CobaltMid
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.CobaltMist
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.FiveLinksTheme
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.MenTroTrauLight
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.TamThaiLuc
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.TamThaiSon
import com.karasuma.fivelinks.fivelinks_cmp.ui.theme.VanhNauSoCoLa
import com.karasuma.fivelinks.fivelinks_cmp.ui.viewmodel.TacticalAction
import fivelinks_cmp.app.shared.generated.resources.Res
import fivelinks_cmp.app.shared.generated.resources.chudau_hero_plate
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.painterResource

enum class TutorialStep(
    val stepIndex: Int,
    val stepLabel: String,
    val title: String,
    val instruction: String,
    val successText: String,
    val icon: LineIcon,
) {
    STEP_1_SEQUENCE(
        1,
        "01 / 04",
        "Kết Mạch Ngũ Liên",
        "Chạm 9 Hoa Cúc, rồi chạm ô sáng để kết Mạch Ngũ Liên!",
        "Chuẩn xác! Mạch 5 quân đã khóa an toàn.",
        LineIcon.Sparkle
    ),
    STEP_2_JACK_WILD(
        2,
        "02 / 04",
        "Phóng Bút",
        "Chọn Phóng Bút rồi chạm ô sáng để đặt quân tự do.",
        "Tuyệt vời! Phóng Bút đặt được mọi ô trống.",
        LineIcon.Star
    ),
    STEP_3_JACK_SNIPE(
        3,
        "03 / 04",
        "Rạn Men",
        "Chọn Rạn Men rồi chạm quân Son Đỏ để gỡ bỏ.",
        "Chuẩn xác! Bạn đã phá mạch uy hiếp của đối thủ.",
        LineIcon.Crosshair
    ),
    STEP_4_TACTICAL_CRAFTING(
        4,
        "04 / 04",
        "Phối Men",
        "Chọn cả 2 thẻ số 7 để Phối Men thành Phóng Bút!",
        "Xuất sắc! Bạn đã làm chủ kỹ thuật Phối Men.",
        LineIcon.KilnFlame
    )
}

@Composable
fun TutorialScreen(
    onFinishTutorial: () -> Unit,
    modifier: Modifier = Modifier
) {
    PlatformBackHandler(onBack = onFinishTutorial)

    var currentStep by remember { mutableStateOf(TutorialStep.STEP_1_SEQUENCE) }
    var stepSuccess by remember { mutableStateOf(false) }
    val telemetry = LocalProductTelemetry.current
    LaunchedEffect(currentStep, stepSuccess) {
        if (stepSuccess) telemetry.record(ProductEventName.ONBOARDING_STEP_COMPLETED, ProductContext.TUTORIAL, step = currentStep.stepIndex)
    }
    var showCompletionDialog by remember { mutableStateOf(false) }
    var showRules by remember { mutableStateOf(false) }
    var tutorialNotice by remember { mutableStateOf<GameNotice?>(null) }
    var elapsedSeconds by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(1000)
            elapsedSeconds++
        }
    }

    val bluePlayer = remember { Player(id = "player_blue", name = "Bạn", team = Team.BLUE) }
    val redPlayer = remember { Player(id = "player_red", name = "Đối thủ", team = Team.RED) }
    val players = remember { listOf(bluePlayer, redPlayer) }
    val baseConfig = remember { GameConfig.tactical(playerCount = 2, teams = 2, seed = 42L) }

    // Interactive step-specific board and hand state
    var selectedIndices by remember { mutableStateOf(emptySet<Int>()) }
    var activeTacticalAction by remember { mutableStateOf<TacticalAction?>(null) }
    var placedChips by remember(currentStep) {
        mutableStateOf(
            when (currentStep) {
                TutorialStep.STEP_1_SEQUENCE -> ChipMap()
                    .place(BoardPosition(0, 1), Team.BLUE)
                    .place(BoardPosition(0, 2), Team.BLUE)
                    .place(BoardPosition(0, 3), Team.BLUE)
                    .place(BoardPosition(2, 2), Team.RED)
                    .place(BoardPosition(2, 3), Team.RED)
                TutorialStep.STEP_2_JACK_WILD -> ChipMap()
                    .place(BoardPosition(0, 1), Team.BLUE)
                    .place(BoardPosition(0, 2), Team.BLUE)
                    .place(BoardPosition(0, 3), Team.BLUE)
                    .place(BoardPosition(0, 4), Team.BLUE)
                    .place(BoardPosition(2, 2), Team.RED)
                    .place(BoardPosition(2, 3), Team.RED)
                    .place(BoardPosition(3, 3), Team.RED)
                TutorialStep.STEP_3_JACK_SNIPE -> ChipMap()
                    .place(BoardPosition(5, 3), Team.RED)
                    .place(BoardPosition(5, 4), Team.RED)
                    .place(BoardPosition(5, 5), Team.RED)
                    .place(BoardPosition(5, 6), Team.RED)
                    .place(BoardPosition(1, 1), Team.BLUE)
                    .place(BoardPosition(1, 2), Team.BLUE)
                TutorialStep.STEP_4_TACTICAL_CRAFTING -> ChipMap()
                    .place(BoardPosition(3, 1), Team.BLUE)
                    .place(BoardPosition(3, 2), Team.BLUE)
                    .place(BoardPosition(4, 4), Team.RED)
                    .place(BoardPosition(4, 5), Team.RED)
            }
        )
    }

    var lockedSequences by remember(currentStep) {
        mutableStateOf(
            if (currentStep != TutorialStep.STEP_1_SEQUENCE) {
                listOf(
                    ChipSequence(
                        team = Team.BLUE,
                        positions = listOf(
                            BoardPosition(0, 0),
                            BoardPosition(0, 1),
                            BoardPosition(0, 2),
                            BoardPosition(0, 3),
                            BoardPosition(0, 4)
                        )
                    )
                )
            } else emptyList()
        )
    }

    val handCards by remember(currentStep) {
        mutableStateOf(
            when (currentStep) {
                TutorialStep.STEP_1_SEQUENCE -> listOf(
                    Card(Suit.DIAMONDS, Rank.NINE),
                    Card(Suit.HEARTS, Rank.FOUR),
                    Card(Suit.SPADES, Rank.KING),
                    Card(Suit.CLUBS, Rank.TEN),
                )
                TutorialStep.STEP_2_JACK_WILD -> listOf(
                    Card(Suit.DIAMONDS, Rank.JACK),
                    Card(Suit.HEARTS, Rank.FOUR),
                    Card(Suit.SPADES, Rank.KING),
                    Card(Suit.CLUBS, Rank.TEN),
                )
                TutorialStep.STEP_3_JACK_SNIPE -> listOf(
                    Card(Suit.SPADES, Rank.JACK),
                    Card(Suit.HEARTS, Rank.FOUR),
                    Card(Suit.CLUBS, Rank.EIGHT),
                    Card(Suit.DIAMONDS, Rank.ACE),
                )
                TutorialStep.STEP_4_TACTICAL_CRAFTING -> listOf(
                    Card(Suit.CLUBS, Rank.SEVEN),
                    Card(Suit.HEARTS, Rank.SEVEN),
                    Card(Suit.SPADES, Rank.KING),
                    Card(Suit.DIAMONDS, Rank.ACE),
                )
            }
        )
    }

    // Build synthetic GameState for native rendering components
    var tutorialTurn by remember { mutableIntStateOf(1) }
    var tutorialLastMove by remember(currentStep) { mutableStateOf<Move?>(null) }
    val board = remember { Board.standard }
    val currentGameState = remember(placedChips, lockedSequences, handCards, tutorialTurn, tutorialLastMove) {
        GameState(
            config = baseConfig,
            board = board,
            players = players,
            hands = mapOf(bluePlayer.id to Hand(handCards), redPlayer.id to Hand(emptyList())),
            deck = Deck(emptyList()),
            discard = emptyList(),
            chips = placedChips,
            completedSequence = lockedSequences,
            currentPlayerIndex = 0,
            turnNumber = tutorialTurn,
            winner = null,
            lastMove = tutorialLastMove,
        )
    }

    // Calculate highlighted positions based on tutorial stage and card selection
    val validPlacementPositions = remember(currentStep, selectedIndices, activeTacticalAction, stepSuccess) {
        if (stepSuccess) return@remember emptySet<BoardPosition>()
        when (currentStep) {
            TutorialStep.STEP_1_SEQUENCE -> {
                if (0 in selectedIndices) setOf(BoardPosition(0, 4)) else emptySet()
            }
            TutorialStep.STEP_2_JACK_WILD -> {
                if (0 in selectedIndices) {
                    setOf(BoardPosition(4, 4), BoardPosition(4, 5), BoardPosition(3, 4))
                } else emptySet()
            }
            TutorialStep.STEP_3_JACK_SNIPE -> emptySet()
            TutorialStep.STEP_4_TACTICAL_CRAFTING -> {
                if (activeTacticalAction != null) {
                    setOf(BoardPosition(3, 3), BoardPosition(3, 4), BoardPosition(3, 5))
                } else emptySet()
            }
        }
    }

    val validSnipePositions = remember(currentStep, selectedIndices, stepSuccess) {
        if (stepSuccess) return@remember emptySet<BoardPosition>()
        if (currentStep == TutorialStep.STEP_3_JACK_SNIPE && 0 in selectedIndices) {
            setOf(BoardPosition(5, 5), BoardPosition(5, 4), BoardPosition(5, 3), BoardPosition(5, 6))
        } else emptySet()
    }

    // Step-by-step strict targeting and ceramic guidance indicators
    val (tutorialEnabledIndices, tutorialGuidedIndices, tutorialCardLabel) = remember(currentStep, selectedIndices, stepSuccess) {
        if (stepSuccess) return@remember Triple(emptySet<Int>(), emptySet<Int>(), null)
        when (currentStep) {
            TutorialStep.STEP_1_SEQUENCE -> {
                Triple(setOf(0), if (0 !in selectedIndices) setOf(0) else emptySet(), "CHỌN 9 CÚC")
            }
            TutorialStep.STEP_2_JACK_WILD -> {
                Triple(setOf(0), if (0 !in selectedIndices) setOf(0) else emptySet(), "PHÓNG BÚT")
            }
            TutorialStep.STEP_3_JACK_SNIPE -> {
                Triple(setOf(0), if (0 !in selectedIndices) setOf(0) else emptySet(), "RẠN MEN")
            }
            TutorialStep.STEP_4_TACTICAL_CRAFTING -> {
                val unpicked = setOf(0, 1) - selectedIndices
                Triple(setOf(0, 1), unpicked, "PHỐI ĐÔI 7")
            }
        }
    }

    val (tutorialGuidedBoardPosition, tutorialBoardLabel) = remember(currentStep, selectedIndices, activeTacticalAction, stepSuccess) {
        if (stepSuccess) return@remember Pair(null, null)
        when (currentStep) {
            TutorialStep.STEP_1_SEQUENCE -> {
                if (0 in selectedIndices) BoardPosition(0, 4) to "HỌA VÀO ĐÂY" else null to null
            }
            TutorialStep.STEP_2_JACK_WILD -> {
                if (0 in selectedIndices) BoardPosition(4, 4) to "HỌA TỰ DO" else null to null
            }
            TutorialStep.STEP_3_JACK_SNIPE -> {
                if (0 in selectedIndices) BoardPosition(5, 5) to "RẠN MEN GỠ QUÂN" else null to null
            }
            TutorialStep.STEP_4_TACTICAL_CRAFTING -> {
                if (activeTacticalAction != null) BoardPosition(3, 4) to "HỌA QUÂN PHỐI" else null to null
            }
        }
    }

    val advanceToNextStep = {
        when (currentStep) {
            TutorialStep.STEP_1_SEQUENCE -> {
                currentStep = TutorialStep.STEP_2_JACK_WILD
                selectedIndices = emptySet()
                activeTacticalAction = null
                stepSuccess = false
                tutorialNotice = null
            }
            TutorialStep.STEP_2_JACK_WILD -> {
                currentStep = TutorialStep.STEP_3_JACK_SNIPE
                selectedIndices = emptySet()
                activeTacticalAction = null
                stepSuccess = false
                tutorialNotice = null
            }
            TutorialStep.STEP_3_JACK_SNIPE -> {
                currentStep = TutorialStep.STEP_4_TACTICAL_CRAFTING
                selectedIndices = emptySet()
                activeTacticalAction = null
                stepSuccess = false
                tutorialNotice = null
            }
            TutorialStep.STEP_4_TACTICAL_CRAFTING -> {
                showCompletionDialog = true
            }
        }
    }

    ChuDauScreenFrame(modifier = modifier, showRimFrame = false) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
        ) {
        val isWide = maxWidth >= 760.dp && maxWidth > maxHeight * 1.05f

        Column(modifier = Modifier.fillMaxSize()) {
            // Native Game Header for 100% visual parity with the real game
            GameHeader(
                gameState = currentGameState,
                isAiThinking = false,
                elapsedSeconds = elapsedSeconds,
                onRestartClick = null,
                onRulesClick = { showRules = true },
                onMenuClick = onFinishTutorial,
                viewerId = bluePlayer.id
            )

            // Floating Coaching HUD Banner
            TutorialCoachingBar(
                step = currentStep,
                isSuccess = stepSuccess,
                onSkip = onFinishTutorial,
                onNextStep = advanceToNextStep
            )

            if (isWide) {
                // Wide landscape layout
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1.3f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.Center
                    ) {
                        BoardGrid(
                            gameState = currentGameState,
                            validPlacementPositions = validPlacementPositions,
                            validSnipePositions = validSnipePositions,
                            guidedPosition = tutorialGuidedBoardPosition,
                            guidedLabel = tutorialBoardLabel,
                            onCellClick = { pos ->
                                handleCellClick(
                                    step = currentStep,
                                    pos = pos,
                                    selectedIndices = selectedIndices,
                                    activeAction = activeTacticalAction,
                                    onSuccess = {
                                        stepSuccess = true
                                        tutorialTurn++
                                        when (currentStep) {
                                            TutorialStep.STEP_1_SEQUENCE -> {
                                                placedChips = placedChips.place(pos, Team.BLUE)
                                                tutorialLastMove = Move.Place(bluePlayer.id, Card(Suit.DIAMONDS, Rank.NINE), pos)
                                                lockedSequences = listOf(
                                                    ChipSequence(
                                                        Team.BLUE,
                                                        listOf(
                                                            BoardPosition(0, 0),
                                                            BoardPosition(0, 1),
                                                            BoardPosition(0, 2),
                                                            BoardPosition(0, 3),
                                                            BoardPosition(0, 4)
                                                        )
                                                    )
                                                )
                                                tutorialNotice = GameNotice(
                                                    id = 1L,
                                                    text = "KẾT MẠCH NGŨ LIÊN! Đã khóa 5 quân liên tiếp",
                                                    accent = CobaltMid,
                                                    icon = LineIcon.Sparkle,
                                                    emphasis = true
                                                )
                                            }
                                            TutorialStep.STEP_2_JACK_WILD -> {
                                                placedChips = placedChips.place(pos, Team.BLUE)
                                                tutorialLastMove = Move.Place(bluePlayer.id, Card(Suit.DIAMONDS, Rank.JACK), pos)
                                                tutorialNotice = GameNotice(
                                                    id = 2L,
                                                    text = "PHÓNG BÚT: Họa quân tự do thành công!",
                                                    accent = CobaltMid,
                                                    icon = LineIcon.Star,
                                                    emphasis = true
                                                )
                                            }
                                            TutorialStep.STEP_3_JACK_SNIPE -> {
                                                placedChips = placedChips.remove(pos)
                                                tutorialLastMove = Move.Remove(bluePlayer.id, Card(Suit.SPADES, Rank.JACK), pos)
                                                tutorialNotice = GameNotice(
                                                    id = 3L,
                                                    text = "RẠN MEN CHUẨN XÁC! Đã gỡ quân Son Đỏ đối thủ",
                                                    accent = TamThaiSon,
                                                    icon = LineIcon.Crosshair,
                                                    emphasis = true
                                                )
                                            }
                                            TutorialStep.STEP_4_TACTICAL_CRAFTING -> {
                                                placedChips = placedChips.place(pos, Team.BLUE)
                                                tutorialLastMove = Move.CraftPlace(bluePlayer.id, Card(Suit.CLUBS, Rank.SEVEN), Card(Suit.HEARTS, Rank.SEVEN), pos)
                                                tutorialNotice = GameNotice(
                                                    id = 4L,
                                                    text = "PHỐI MEN: Ghép đôi 7 thành Phóng Bút thành công!",
                                                    accent = TamThaiLuc,
                                                    icon = LineIcon.KilnFlame,
                                                    emphasis = true
                                                )
                                            }
                                        }
                                    }
                                )
                            }
                        )
                        GameNoticeBanner(
                            notice = tutorialNotice,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 8.dp)
                        )
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .padding(start = 12.dp),
                        verticalArrangement = Arrangement.Center,
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        TacticalCraftingBar(
                            tacticalAction = activeTacticalAction,
                            onTriggerDivineWipe = {}
                        )
                        Spacer(Modifier.height(8.dp))
                        HandView(
                            hand = Hand(handCards),
                            owner = bluePlayer,
                            selectedIndices = selectedIndices,
                            gameState = currentGameState,
                            isInteractive = !stepSuccess,
                            enabledIndices = tutorialEnabledIndices,
                            guidedIndices = tutorialGuidedIndices,
                            guideLabel = tutorialCardLabel,
                            onCardClick = { index ->
                                selectedIndices = toggleSelection(selectedIndices, index, currentStep) { action ->
                                    activeTacticalAction = action
                                }
                            },
                            onSwapDeadCard = {}
                        )
                    }
                }
            } else {
                // Native mobile vertical portrait layout
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        BoardGrid(
                            gameState = currentGameState,
                            validPlacementPositions = validPlacementPositions,
                            validSnipePositions = validSnipePositions,
                            guidedPosition = tutorialGuidedBoardPosition,
                            guidedLabel = tutorialBoardLabel,
                            onCellClick = { pos ->
                                handleCellClick(
                                    step = currentStep,
                                    pos = pos,
                                    selectedIndices = selectedIndices,
                                    activeAction = activeTacticalAction,
                                    onSuccess = {
                                        stepSuccess = true
                                        tutorialTurn++
                                        when (currentStep) {
                                            TutorialStep.STEP_1_SEQUENCE -> {
                                                placedChips = placedChips.place(pos, Team.BLUE)
                                                tutorialLastMove = Move.Place(bluePlayer.id, Card(Suit.DIAMONDS, Rank.NINE), pos)
                                                lockedSequences = listOf(
                                                    ChipSequence(
                                                        Team.BLUE,
                                                        listOf(
                                                            BoardPosition(0, 0),
                                                            BoardPosition(0, 1),
                                                            BoardPosition(0, 2),
                                                            BoardPosition(0, 3),
                                                            BoardPosition(0, 4)
                                                        )
                                                    )
                                                )
                                                tutorialNotice = GameNotice(
                                                    id = 1L,
                                                    text = "KẾT MẠCH NGŨ LIÊN! Đã khóa 5 quân liên tiếp",
                                                    accent = CobaltMid,
                                                    icon = LineIcon.Sparkle,
                                                    emphasis = true
                                                )
                                            }
                                            TutorialStep.STEP_2_JACK_WILD -> {
                                                placedChips = placedChips.place(pos, Team.BLUE)
                                                tutorialLastMove = Move.Place(bluePlayer.id, Card(Suit.DIAMONDS, Rank.JACK), pos)
                                                tutorialNotice = GameNotice(
                                                    id = 2L,
                                                    text = "PHÓNG BÚT: Họa quân tự do thành công!",
                                                    accent = CobaltMid,
                                                    icon = LineIcon.Star,
                                                    emphasis = true
                                                )
                                            }
                                            TutorialStep.STEP_3_JACK_SNIPE -> {
                                                placedChips = placedChips.remove(pos)
                                                tutorialLastMove = Move.Remove(bluePlayer.id, Card(Suit.SPADES, Rank.JACK), pos)
                                                tutorialNotice = GameNotice(
                                                    id = 3L,
                                                    text = "RẠN MEN CHUẨN XÁC! Đã gỡ quân Son Đỏ đối thủ",
                                                    accent = TamThaiSon,
                                                    icon = LineIcon.Crosshair,
                                                    emphasis = true
                                                )
                                            }
                                            TutorialStep.STEP_4_TACTICAL_CRAFTING -> {
                                                placedChips = placedChips.place(pos, Team.BLUE)
                                                tutorialLastMove = Move.CraftPlace(bluePlayer.id, Card(Suit.CLUBS, Rank.SEVEN), Card(Suit.HEARTS, Rank.SEVEN), pos)
                                                tutorialNotice = GameNotice(
                                                    id = 4L,
                                                    text = "PHỐI MEN: Ghép đôi 7 thành Phóng Bút thành công!",
                                                    accent = TamThaiLuc,
                                                    icon = LineIcon.KilnFlame,
                                                    emphasis = true
                                                )
                                            }
                                        }
                                    }
                                )
                            }
                        )
                        GameNoticeBanner(
                            notice = tutorialNotice,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 8.dp)
                        )
                    }

                    TacticalCraftingBar(
                        tacticalAction = activeTacticalAction,
                        onTriggerDivineWipe = {}
                    )

                    Spacer(Modifier.height(2.dp))

                    HandView(
                        hand = Hand(handCards),
                        owner = bluePlayer,
                        selectedIndices = selectedIndices,
                        gameState = currentGameState,
                        isInteractive = !stepSuccess,
                        enabledIndices = tutorialEnabledIndices,
                        guidedIndices = tutorialGuidedIndices,
                        guideLabel = tutorialCardLabel,
                        onCardClick = { index ->
                            selectedIndices = toggleSelection(selectedIndices, index, currentStep) { action ->
                                activeTacticalAction = action
                            }
                        },
                        onSwapDeadCard = {}
                    )
                }
            }
        }
        }
    }

    if (showRules) {
        RulesDialog(onDismiss = { showRules = false })
    }

    if (showCompletionDialog) {
        TutorialCompletionDialog(onFinish = onFinishTutorial)
    }
}

private fun toggleSelection(
    current: Set<Int>,
    tappedIndex: Int,
    step: TutorialStep,
    onTacticalActionChange: (TacticalAction?) -> Unit
): Set<Int> {
    if (step == TutorialStep.STEP_4_TACTICAL_CRAFTING) {
        val next = if (tappedIndex in current) current - tappedIndex else current + tappedIndex
        if (0 in next && 1 in next) {
            onTacticalActionChange(
                TacticalAction.PairWild(
                    Card(Suit.CLUBS, Rank.SEVEN),
                    Card(Suit.HEARTS, Rank.SEVEN)
                )
            )
        } else {
            onTacticalActionChange(null)
        }
        return next
    } else {
        onTacticalActionChange(null)
        return if (tappedIndex in current) emptySet() else setOf(tappedIndex)
    }
}

private fun handleCellClick(
    step: TutorialStep,
    pos: BoardPosition,
    selectedIndices: Set<Int>,
    activeAction: TacticalAction?,
    onSuccess: () -> Unit
) {
    when (step) {
        TutorialStep.STEP_1_SEQUENCE -> {
            if (0 in selectedIndices && pos == BoardPosition(0, 4)) onSuccess()
        }
        TutorialStep.STEP_2_JACK_WILD -> {
            if (0 in selectedIndices && pos in setOf(BoardPosition(4, 4), BoardPosition(4, 5), BoardPosition(3, 4))) {
                onSuccess()
            }
        }
        TutorialStep.STEP_3_JACK_SNIPE -> {
            if (0 in selectedIndices && pos in setOf(BoardPosition(5, 3), BoardPosition(5, 4), BoardPosition(5, 5), BoardPosition(5, 6))) {
                onSuccess()
            }
        }
        TutorialStep.STEP_4_TACTICAL_CRAFTING -> {
            if (activeAction != null && pos in setOf(BoardPosition(3, 3), BoardPosition(3, 4), BoardPosition(3, 5))) {
                onSuccess()
            }
        }
    }
}

@Composable
private fun TutorialCoachingBar(
    step: TutorialStep,
    isSuccess: Boolean,
    onSkip: () -> Unit,
    onNextStep: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isNight = FiveLinksTheme.colors.isNight
    val accent = if (isSuccess) TamThaiLuc else if (isNight) CobaltMist else CobaltMid
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        tonalElevation = 4.dp,
        shadowElevation = 6.dp,
        border = BorderStroke(
            1.2.dp,
            if (isSuccess) TamThaiLuc.copy(alpha = 0.7f) else CobaltMid.copy(alpha = 0.38f)
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(accent.copy(alpha = 0.14f))
                        .border(1.dp, accent.copy(alpha = 0.45f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    LineIconView(
                        icon = if (isSuccess) LineIcon.Sparkle else step.icon,
                        color = accent,
                        modifier = Modifier.size(16.dp)
                    )
                }

                Spacer(Modifier.width(10.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "BÀI ${step.stepIndex}/4",
                            fontSize = 9.5.sp,
                            lineHeight = 12.sp,
                            fontWeight = FontWeight.Black,
                            letterSpacing = 1.sp,
                            color = accent
                        )
                        if (isSuccess) {
                            Text(
                                text = "HOÀN THÀNH",
                                fontSize = 9.5.sp,
                                lineHeight = 12.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 1.sp,
                                color = TamThaiLuc
                            )
                        }
                    }
                    Text(
                        text = if (isSuccess) "Hoàn Thành Bài Học" else step.title,
                        fontFamily = ChuDauCalligraphyFont,
                        fontSize = 20.sp,
                        lineHeight = 25.sp,
                        fontWeight = FontWeight.Normal,
                        color = if (isSuccess) TamThaiLuc else if (isNight) MenTroTrauLight else CobaltInkDeep,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = if (isSuccess) step.successText else step.instruction,
                        fontSize = 11.5.sp,
                        lineHeight = 15.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(Modifier.width(8.dp))

            if (isSuccess) {
                Button(
                    onClick = onNextStep,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = CobaltMid,
                        contentColor = MenTroTrauLight
                    ),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.height(34.dp)
                ) {
                    Text(
                        text = if (step == TutorialStep.STEP_4_TACTICAL_CRAFTING) "Hoàn tất" else "Tiếp tục",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            } else {
                Text(
                    text = "Bỏ qua",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(role = Role.Button, onClick = onSkip)
                        .padding(horizontal = 8.dp, vertical = 6.dp)
                )
            }
        }
    }
}

@Composable
private fun TutorialCompletionDialog(
    onFinish: () -> Unit
) {
    ChuDauDialogFrame(
        onDismiss = onFinish,
        showCloseButton = false,
        maxWidth = 380.dp,
        footer = {
            BoOCartoucheButton(
                title = "Bắt Đầu Ván Đấu",
                style = PorcelainPlaqueStyle.COBALT_PRIMARY,
                onClick = onFinish
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 24.dp, end = 24.dp, top = 26.dp, bottom = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Image(
                painter = painterResource(Res.drawable.chudau_hero_plate),
                contentDescription = "Đĩa gốm Chu Đậu",
                contentScale = ContentScale.Fit,
                modifier = Modifier.size(96.dp)
            )

            Spacer(Modifier.height(12.dp))

            Text(
                text = "Xuất Sắc Nhập Môn",
                fontFamily = ChuDauCalligraphyFont,
                fontSize = 28.sp,
                lineHeight = 34.sp,
                fontWeight = FontWeight.Normal,
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(8.dp))

            Text(
                text = "Bạn đã sẵn sàng khai cuộc trên bàn gốm Họa Men!",
                fontSize = 13.sp,
                lineHeight = 19.sp,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
