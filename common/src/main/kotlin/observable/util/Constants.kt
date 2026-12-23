package observable.util

import net.minecraft.ChatFormatting
import net.minecraft.network.chat.Component

const val MOD_URL = "https://observable.tas.sh/"

val MOD_URL_COMPONENT: Component = Component.literal(MOD_URL)
    .withStyle(ChatFormatting.UNDERLINE)
    .withStyle {
        it.withClickEvent(clickOpenUrl(MOD_URL))
    }

fun clickOpenUrl(url: String) = net.minecraft.network.chat.ClickEvent.OpenUrl(java.net.URI.create(url))
fun clickOpenFile(path: String) = net.minecraft.network.chat.ClickEvent.OpenFile(path)
fun clickRunCommand(cmd: String) = net.minecraft.network.chat.ClickEvent.RunCommand(cmd)

fun websiteReportMessage(url: String): Component {
    val link =
        Component.literal(url).withStyle {
            it.withColor(ChatFormatting.AQUA)
                .withUnderlined(true)
                .withClickEvent(clickOpenUrl(url))
        }
    return Component.translatableWithFallback(
        "text.observable.profile_uploaded",
        "Profile uploaded to %s",
        link,
    )
}

fun uploadFailedMessage(): Component =
    Component.translatableWithFallback(
        "text.observable.upload_failed",
        "Profile could not be uploaded",
    )

fun inGameReportLink(): Component =
    Component.translatableWithFallback("text.observable.report_open", "Open in-game report").withStyle {
        it.withColor(ChatFormatting.YELLOW)
            .withUnderlined(true)
            .withClickEvent(clickRunCommand("/observable report"))
    }

fun clientRequiredMessage(): Component =
    Component.translatableWithFallback(
        "text.observable.client_required",
        "Observable is not installed on this client. Use the website report.",
    )

object Constants {
    fun load() {}
}
