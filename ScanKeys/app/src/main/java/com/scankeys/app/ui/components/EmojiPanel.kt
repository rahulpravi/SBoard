package com.scankeys.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.SpaceBar
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.scankeys.app.ui.theme.SBoardTheme

private enum class EmojiCategory(val title: String, val badge: String) {
    RECENT("Recent", "🕒"),
    SMILEYS("Smileys", "😀"),
    GESTURES("Gestures", "👍"),
    HEARTS("Hearts", "❤️"),
    OBJECTS("Objects", "📦"),
    SYMBOLS("Symbols", "✅")
}

private val EMOJI_MAP: Map<EmojiCategory, List<String>> = mapOf(
    EmojiCategory.SMILEYS to listOf(
        "😀", "😃", "😄", "😁", "😆", "😅", "😂", "🤣",
        "😊", "😇", "🙂", "🙃", "😉", "😌", "😍", "🥰",
        "😘", "😗", "😋", "😛", "😜", "🤪", "🤨", "🧐",
        "🤓", "😎", "🤩", "🥳", "😏", "😒", "😞", "😔",
        "😟", "😕", "🙁", "😣", "😖", "😫", "😩", "🥺",
        "😢", "😭", "😤", "😠", "😡", "🤬", "🤯", "😳",
        "🥵", "🥶", "😱", "😨", "😰", "🤔", "🤭", "🤫",
        "🤥", "😶", "😐", "😑", "😬", "🙄", "😴", "🤧"
    ),
    EmojiCategory.GESTURES to listOf(
        "👍", "👎", "👌", "🤌", "🤏", "✌️", "🤞", "🤟",
        "🤘", "🤙", "👈", "👉", "👆", "👇", "☝️", "👋",
        "🤚", "🖐️", "✋", "🖖", "👏", "🙌", "🫶", "🤲",
        "🤝", "🙏", "✍️", "💪", "🦾", "👀", "👁️", "🧠"
    ),
    EmojiCategory.HEARTS to listOf(
        "❤️", "🧡", "💛", "💚", "💙", "💜", "🖤", "🤍",
        "🤎", "💔", "❤️‍🔥", "💕", "💞", "💓", "💗", "💖",
        "💘", "💝", "💟", "💌", "💐", "🌹", "🌸", "✨"
    ),
    EmojiCategory.OBJECTS to listOf(
        "📦", "📫", "📝", "📋", "📌", "📎", "📏", "✂️",
        "📱", "💻", "⌨️", "🖨️", "📷", "🔦", "🔋", "🔌",
        "🛒", "🛍️", "💳", "🧾", "💰", "💵", "🏷️", "🔑",
        "🔒", "🔓", "🚚", "✈️", "🚗", "🏠", "🏢", "⏱️"
    ),
    EmojiCategory.SYMBOLS to listOf(
        "✅", "❌", "⚠️", "🚫", "❓", "❗", "💯", "🔥",
        "⭐", "🌟", "⚡", "🎉", "🎊", "🔔", "🔕", "🔍",
        "➕", "➖", "✖️", "➗", "➡️", "⬅️", "⬆️", "⬇️",
        "🔄", "☑️", "🔴", "🟠", "🟡", "🟢", "🔵", "🟣"
    )
)

/**
 * Compact 100% offline emoji picker with category tabs, persistent Recent emojis,
 * ABC return button, Spacebar, and repeatable Backspace.
 */
@Composable
fun EmojiPanel(
    recentEmojis: List<String>,
    onEmojiClick: (String) -> Unit,
    onCategoryClick: () -> Unit = {},
    onAbcClick: () -> Unit,
    onSpaceClick: () -> Unit,
    onBackspaceClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = SBoardTheme.colors
    var selectedCategory by remember {
        mutableStateOf(if (recentEmojis.isNotEmpty()) EmojiCategory.RECENT else EmojiCategory.SMILEYS)
    }

    val activeEmojis = remember(selectedCategory, recentEmojis) {
        if (selectedCategory == EmojiCategory.RECENT) {
            recentEmojis
        } else {
            EMOJI_MAP[selectedCategory].orEmpty()
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .height(225.dp)
            .background(colors.background)
            .padding(horizontal = 6.dp, vertical = 4.dp)
    ) {
        // Category tabs
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            EmojiCategory.entries.forEach { category ->
                val selected = selectedCategory == category
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (selected) colors.keyPressed else colors.background)
                        .clickable {
                            selectedCategory = category
                            onCategoryClick()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(text = category.badge, fontSize = 15.sp)
                        if (selected) {
                            Spacer(
                                modifier = Modifier
                                    .fillMaxWidth(0.55f)
                                    .height(2.dp)
                                    .background(colors.accent, RoundedCornerShape(50))
                            )
                        }
                    }
                }
            }
        }

        // Emoji grid
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(vertical = 4.dp),
            contentAlignment = Alignment.Center
        ) {
            if (activeEmojis.isEmpty()) {
                Text(
                    text = "Tap any emoji to build your Recent list.",
                    color = colors.textSecondary,
                    fontSize = 13.sp,
                    textAlign = TextAlign.Center
                )
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Fixed(8),
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    items(activeEmojis) { emoji ->
                        Box(
                            modifier = Modifier
                                .height(38.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onEmojiClick(emoji) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = emoji, fontSize = 22.sp)
                        }
                    }
                }
            }
        }

        // Bottom control row: ABC | Space | Backspace
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                onClick = onAbcClick,
                shape = RoundedCornerShape(8.dp),
                color = colors.secondaryKey,
                modifier = Modifier
                    .weight(1.4f)
                    .fillMaxHeight()
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "ABC",
                        color = colors.textPrimary,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium
                    )
                }
            }

            IconKey(
                icon = Icons.Rounded.SpaceBar,
                contentDescription = "Space",
                containerColor = colors.keySurface,
                iconTint = colors.textPrimary,
                onClick = onSpaceClick,
                modifier = Modifier
                    .weight(4.5f)
                    .fillMaxHeight()
            )

            RepeatableBackspaceKey(
                onDelete = onBackspaceClick,
                modifier = Modifier
                    .weight(1.45f)
                    .fillMaxHeight()
            )
        }
    }
}
