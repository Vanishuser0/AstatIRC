package app.astat.irc.feature.settings

import android.content.Context
import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle

enum class SettingsDestination {
    MAIN,
    TRANSLATOR,
    FILTERS,
}

data class SettingsSearchEntry(
    val id: String,
    @param:StringRes val titleRes: Int,
    @param:StringRes val categoryRes: Int,
    val destination: SettingsDestination,
    val targetItemKey: String,
    val keywords: String = "",
)

data class ResolvedSettingsSearchItem(
    val entry: SettingsSearchEntry,
    val title: String,
    val category: String,
)

object SettingsSearchIndex {

    val entries: List<SettingsSearchEntry> = listOf(
        // Appearance
        SettingsSearchEntry(
            id = "theme_mode",
            titleRes = R.string.settings_theme_mode,
            categoryRes = R.string.settings_section_appearance,
            destination = SettingsDestination.MAIN,
            targetItemKey = "theme_card",
            keywords = "dark light system theme appearance 主题 深色 浅色",
        ),
        SettingsSearchEntry(
            id = "dynamic_color",
            titleRes = R.string.settings_dynamic_color,
            categoryRes = R.string.settings_section_appearance,
            destination = SettingsDestination.MAIN,
            targetItemKey = "theme_card",
            keywords = "monet material you wallpaper color 动态取色 壁纸",
        ),
        SettingsSearchEntry(
            id = "reduce_motion",
            titleRes = R.string.settings_reduce_motion,
            categoryRes = R.string.settings_section_appearance,
            destination = SettingsDestination.MAIN,
            targetItemKey = "theme_card",
            keywords = "animation motion spring 动画 减弱动态",
        ),
        SettingsSearchEntry(
            id = "chat_layout",
            titleRes = R.string.settings_chat_layout,
            categoryRes = R.string.settings_section_appearance,
            destination = SettingsDestination.MAIN,
            targetItemKey = "layout_preview_card",
            keywords = "bubble community stream discord telegram 气泡 社区流 排版",
        ),
        // Content & Filters
        SettingsSearchEntry(
            id = "message_filters",
            titleRes = R.string.settings_message_filters_title,
            categoryRes = R.string.settings_section_content_filters,
            destination = SettingsDestination.FILTERS,
            targetItemKey = "filters_master",
            keywords = "regex filter shadowban ignore block spam 正则 过滤 静默 忽略 屏蔽",
        ),
        SettingsSearchEntry(
            id = "zalgo_filter",
            titleRes = R.string.settings_zalgo_filter,
            categoryRes = R.string.settings_section_content_filters,
            destination = SettingsDestination.MAIN,
            targetItemKey = "content_filters_card",
            keywords = "zalgo combining marks unicode 乱码 净化 字符",
        ),
        SettingsSearchEntry(
            id = "pangu_on_send",
            titleRes = R.string.settings_pangu_on_send,
            categoryRes = R.string.settings_section_content_filters,
            destination = SettingsDestination.MAIN,
            targetItemKey = "content_filters_card",
            keywords = "pangu spacing cjk auto space 盘古 中英文 空格 排版",
        ),
        // Chat Interactions
        SettingsSearchEntry(
            id = "hide_keyboard_scroll",
            titleRes = R.string.settings_hide_keyboard_scroll,
            categoryRes = R.string.settings_section_chat_interactions,
            destination = SettingsDestination.MAIN,
            targetItemKey = "chat_interactions_card",
            keywords = "ime keyboard scroll dismiss 键盘 滑动 收起",
        ),
        SettingsSearchEntry(
            id = "confirm_open_link",
            titleRes = R.string.settings_confirm_open_link,
            categoryRes = R.string.settings_section_chat_interactions,
            destination = SettingsDestination.MAIN,
            targetItemKey = "chat_interactions_card",
            keywords = "url link phishing confirm browser 链接 外链 确认 安全",
        ),
        SettingsSearchEntry(
            id = "confirm_send_command",
            titleRes = R.string.settings_confirm_send_command,
            categoryRes = R.string.settings_section_chat_interactions,
            destination = SettingsDestination.MAIN,
            targetItemKey = "chat_interactions_card",
            keywords = "slash command /kick /part confirm 斜杠 命令 确认",
        ),
        SettingsSearchEntry(
            id = "composer_channel_hint",
            titleRes = R.string.settings_composer_channel_hint,
            categoryRes = R.string.settings_section_chat_interactions,
            destination = SettingsDestination.MAIN,
            targetItemKey = "chat_interactions_card",
            keywords = "input hint placeholder channel name 输入框 占位 频道名",
        ),
        SettingsSearchEntry(
            id = "remember_clicked_replies",
            titleRes = R.string.settings_remember_clicked_replies,
            categoryRes = R.string.settings_section_chat_interactions,
            destination = SettingsDestination.MAIN,
            targetItemKey = "chat_interactions_card",
            keywords = "reply jump stack back history 引用 跳转 返回栈",
        ),
        SettingsSearchEntry(
            id = "harmonize_nick_colors",
            titleRes = R.string.settings_harmonize_nick_colors,
            categoryRes = R.string.settings_section_chat_interactions,
            destination = SettingsDestination.MAIN,
            targetItemKey = "chat_interactions_card",
            keywords = "monet harmonize nick sender soften dark 昵称 颜色 协调 柔化",
        ),
        SettingsSearchEntry(
            id = "local_name_overrides",
            titleRes = R.string.settings_local_name_overrides,
            categoryRes = R.string.settings_section_chat_interactions,
            destination = SettingsDestination.MAIN,
            targetItemKey = "chat_interactions_card",
            keywords = "alias rename local override nick channel 备注 别名 重命名",
        ),
        // Privacy & Media
        SettingsSearchEntry(
            id = "media_privacy",
            titleRes = R.string.settings_section_privacy,
            categoryRes = R.string.settings_section_privacy,
            destination = SettingsDestination.MAIN,
            targetItemKey = "privacy_card",
            keywords = "media ip image privacy https 隐私 图片 防探针",
        ),
        // Translation
        SettingsSearchEntry(
            id = "translator_engine",
            titleRes = R.string.translator_title,
            categoryRes = R.string.settings_section_translation,
            destination = SettingsDestination.TRANSLATOR,
            targetItemKey = "general_card",
            keywords = "translate google bing deepl yandex llm ai 翻译 引擎",
        ),
        SettingsSearchEntry(
            id = "translator_llm_context_auto",
            titleRes = R.string.translator_llm_context_auto,
            categoryRes = R.string.settings_section_translation,
            destination = SettingsDestination.TRANSLATOR,
            targetItemKey = "llm_card",
            keywords = "llm ai auto translate context token 自动翻译 上下文",
        ),
        // Network & DNS
        SettingsSearchEntry(
            id = "dns_resolver",
            titleRes = R.string.settings_dns_resolver,
            categoryRes = R.string.settings_section_network_dns,
            destination = SettingsDestination.MAIN,
            targetItemKey = "network_dns_card",
            keywords = "dns doh cloudflare quad9 resolver ipv6 解析 加密",
        ),
        SettingsSearchEntry(
            id = "prefer_ipv6",
            titleRes = R.string.settings_dns_prefer_ipv6,
            categoryRes = R.string.settings_section_network_dns,
            destination = SettingsDestination.MAIN,
            targetItemKey = "network_dns_card",
            keywords = "ipv6 aaaa dual stack network 优先",
        ),
        SettingsSearchEntry(
            id = "keepalive",
            titleRes = R.string.settings_section_network,
            categoryRes = R.string.settings_section_network,
            destination = SettingsDestination.MAIN,
            targetItemKey = "keepalive_card",
            keywords = "foreground service bouncer znc soju keepalive 保活 后台",
        ),
        SettingsSearchEntry(
            id = "servers",
            titleRes = R.string.settings_servers_title,
            categoryRes = R.string.settings_section_network,
            destination = SettingsDestination.MAIN,
            targetItemKey = "servers_header",
            keywords = "irc server host port sasl tls 服务器 节点",
        ),
    )

    fun search(context: Context, query: String): List<ResolvedSettingsSearchItem> {
        val tokens = query.trim().lowercase().split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (tokens.isEmpty()) return emptyList()
        return entries.mapNotNull { entry ->
            val title = context.getString(entry.titleRes)
            val category = context.getString(entry.categoryRes)
            val haystack = "$title $category ${entry.keywords}".lowercase()
            if (tokens.all { haystack.contains(it) }) {
                ResolvedSettingsSearchItem(entry = entry, title = title, category = category)
            } else {
                null
            }
        }
    }

    fun highlightMatches(
        text: String,
        query: String,
        highlightColor: Color,
    ): AnnotatedString {
        val tokens = query.trim().lowercase().split(Regex("\\s+")).filter { it.isNotEmpty() }
        if (tokens.isEmpty()) return AnnotatedString(text)
        val lower = text.lowercase()
        val matchedFlags = BooleanArray(text.length)
        for (token in tokens) {
            var idx = 0
            while (true) {
                val found = lower.indexOf(token, idx)
                if (found == -1) break
                for (p in found until (found + token.length).coerceAtMost(text.length)) {
                    matchedFlags[p] = true
                }
                idx = found + token.length
            }
        }
        return buildAnnotatedString {
            var i = 0
            while (i < text.length) {
                val isMatch = matchedFlags[i]
                val start = i
                while (i < text.length && matchedFlags[i] == isMatch) i++
                val seg = text.substring(start, i)
                if (isMatch) {
                    withStyle(SpanStyle(color = highlightColor, fontWeight = FontWeight.Bold)) {
                        append(seg)
                    }
                } else {
                    append(seg)
                }
            }
        }
    }
}
