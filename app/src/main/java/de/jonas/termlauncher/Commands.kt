package de.jonas.termlauncher

data class Command(val name: String, val args: String, val help: String) {
    val needsArg get() = args.isNotEmpty()
    val usage get() = if (args.isEmpty()) ":$name" else ":$name $args"
}

object Commands {
    val all = listOf(
        Command("theme", "<tokyo|cat|gruv|mono>", "farben wechseln"),
        Command("timer", "<min>", "timer stellen"),
        Command("wlan", "", "wlan-panel"),
        Command("bt", "", "bluetooth"),
        Command("name", "<name>", "prompt-name"),
        Command("strip", "<on|off>", "buchstabenleiste"),
        Command("settings", "", "android-einstellungen"),
        Command("launcher", "", "standard-launcher wählen"),
    )

    fun matching(query: String): List<Command> {
        val name = query.removePrefix(":").substringBefore(' ').lowercase()
        return all.filter { it.name.startsWith(name) }
    }

    fun ghost(query: String): String {
        if (query.contains(' ')) return ""
        val match = matching(query).firstOrNull() ?: return ""
        return match.name.substring(query.length - 1)
    }
}
