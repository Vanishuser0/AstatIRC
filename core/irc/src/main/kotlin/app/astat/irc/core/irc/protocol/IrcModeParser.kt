package app.astat.irc.core.irc.protocol

import app.astat.irc.core.model.ChannelMember

data class PrefixSpec(
    val modeToSymbol: Map<Char, Char>,
    val symbolToPriority: Map<Char, Int>,
) {
    fun priorityForSymbol(symbol: Char): Int = symbolToPriority[symbol] ?: defaultPriority(symbol)

    fun priorityForMode(mode: Char): Int {
        val sym = modeToSymbol[mode] ?: return 5
        return priorityForSymbol(sym)
    }

    companion object {
        val DEFAULT = parseISupportPrefix("(qaohv)~&@%+")

        fun defaultPriority(symbol: Char): Int = when (symbol) {
            '~' -> 0
            '&' -> 1
            '@' -> 2
            '%' -> 3
            '+' -> 4
            else -> 5
        }

        fun parseISupportPrefix(raw: String): PrefixSpec {
            if (!raw.startsWith("(") || ')' !in raw) {
                return DEFAULT
            }
            val closeIdx = raw.indexOf(')')
            val modesPart = raw.substring(1, closeIdx)
            val symbolsPart = raw.substring(closeIdx + 1)
            if (modesPart.isEmpty() || modesPart.length != symbolsPart.length) {
                return DEFAULT
            }
            val modeToSymbol = LinkedHashMap<Char, Char>(modesPart.length)
            val symbolToPriority = LinkedHashMap<Char, Int>(symbolsPart.length)
            for (i in modesPart.indices) {
                val modeChar = modesPart[i]
                val symChar = symbolsPart[i]
                modeToSymbol[modeChar] = symChar
                symbolToPriority[symChar] = when (symChar) {
                    '~' -> 0
                    '&' -> 1
                    '@' -> 2
                    '%' -> 3
                    '+' -> 4
                    else -> i
                }
            }
            return PrefixSpec(modeToSymbol = modeToSymbol, symbolToPriority = symbolToPriority)
        }
    }
}

data class ChanModesSpec(
    val groupA: Set<Char>,
    val groupB: Set<Char>,
    val groupC: Set<Char>,
    val groupD: Set<Char>,
) {
    companion object {
        val DEFAULT = parseISupportChanModes("beIq,k,lfj,imnpstcrMR")

        fun parseISupportChanModes(raw: String): ChanModesSpec {
            val parts = raw.split(',')
            if (parts.size < 4) return DEFAULT
            return ChanModesSpec(
                groupA = parts[0].toSet(),
                groupB = parts[1].toSet(),
                groupC = parts[2].toSet(),
                groupD = parts[3].toSet(),
            )
        }
    }
}

data class MemberModeChange(
    val nick: String,
    val modeChar: Char,
    val prefixSymbol: Char,
    val rolePriority: Int,
    val added: Boolean,
)

data class ParsedChannelModes(
    val addedSimpleModes: Set<Char>,
    val removedSimpleModes: Set<Char>,
    val memberChanges: List<MemberModeChange>,
)

object IrcModeParser {
    /**
     * Parses channel MODE / 324 parameters starting at index 0 = mode flags string
     * (e.g. `+ntk` with trailing `secret` param, or `+o-v+t alice bob`).
     */
    fun parseChannelModes(
        modeParams: List<String>,
        prefixSpec: PrefixSpec = PrefixSpec.DEFAULT,
        chanModesSpec: ChanModesSpec = ChanModesSpec.DEFAULT,
    ): ParsedChannelModes {
        if (modeParams.isEmpty()) {
            return ParsedChannelModes(emptySet(), emptySet(), emptyList())
        }
        val addedSimple = LinkedHashSet<Char>()
        val removedSimple = LinkedHashSet<Char>()
        val memberChanges = mutableListOf<MemberModeChange>()

        var idx = 0
        while (idx < modeParams.size) {
            val modeToken = modeParams[idx]
            idx++
            if (modeToken.isEmpty() || (modeToken[0] != '+' && modeToken[0] != '-' && modeToken.none { it.isLetter() })) {
                continue
            }
            var adding = true
            for (ch in modeToken) {
                when (ch) {
                    '+' -> adding = true
                    '-' -> adding = false
                    else -> {
                        val prefixSym = prefixSpec.modeToSymbol[ch]
                        if (prefixSym != null) {
                            val targetNick = modeParams.getOrNull(idx)
                            if (targetNick != null) {
                                idx++
                                memberChanges += MemberModeChange(
                                    nick = targetNick,
                                    modeChar = ch,
                                    prefixSymbol = prefixSym,
                                    rolePriority = prefixSpec.priorityForSymbol(prefixSym),
                                    added = adding,
                                )
                            }
                            continue
                        }

                        val consumesArg = when {
                            ch in chanModesSpec.groupA -> true
                            ch in chanModesSpec.groupB -> true
                            ch in chanModesSpec.groupC -> adding
                            ch in chanModesSpec.groupD -> false
                            else -> false
                        }
                        if (consumesArg && idx < modeParams.size) {
                            idx++
                        }
                        // Track simple channel modes (excluding list modes in Group A like bans +b/+e/+I)
                        if (ch !in chanModesSpec.groupA) {
                            if (adding) {
                                removedSimple.remove(ch)
                                addedSimple.add(ch)
                            } else {
                                addedSimple.remove(ch)
                                removedSimple.add(ch)
                            }
                        }
                    }
                }
            }
        }
        return ParsedChannelModes(
            addedSimpleModes = addedSimple,
            removedSimpleModes = removedSimple,
            memberChanges = memberChanges,
        )
    }

    fun parseMemberToken(
        token: String,
        prefixSpec: PrefixSpec = PrefixSpec.DEFAULT,
    ): ChannelMember {
        var idx = 0
        val symbols = mutableListOf<Char>()
        while (idx < token.length) {
            val ch = token[idx]
            if (ch !in prefixSpec.symbolToPriority && PrefixSpec.defaultPriority(ch) >= 5) {
                break
            }
            symbols += ch
            idx++
        }
        val nick = token.substring(idx).ifEmpty { token }
        val sorted = symbols.distinct().sortedBy { prefixSpec.priorityForSymbol(it) }
        val bestSymbol = sorted.firstOrNull()?.toString().orEmpty()
        val bestPriority = sorted.minOfOrNull { prefixSpec.priorityForSymbol(it) } ?: 5
        return ChannelMember(
            nick = nick,
            prefixSymbol = bestSymbol,
            rolePriority = bestPriority,
            prefixSymbols = sorted.joinToString(""),
        )
    }

    fun applyMemberModeChanges(
        member: ChannelMember,
        changes: List<MemberModeChange>,
        prefixSpec: PrefixSpec = PrefixSpec.DEFAULT,
    ): ChannelMember {
        val symbols = member.prefixSymbols
            .ifEmpty { member.prefixSymbol }
            .toCollection(linkedSetOf())
        for (change in changes) {
            if (change.added) {
                symbols.add(change.prefixSymbol)
            } else {
                symbols.remove(change.prefixSymbol)
            }
        }
        val sorted = symbols.sortedBy { prefixSpec.priorityForSymbol(it) }
        val bestSymbol = sorted.firstOrNull()?.toString().orEmpty()
        val bestPriority = sorted.minOfOrNull { prefixSpec.priorityForSymbol(it) } ?: 5
        return member.copy(
            prefixSymbol = bestSymbol,
            rolePriority = bestPriority,
            prefixSymbols = sorted.joinToString(""),
        )
    }
}
