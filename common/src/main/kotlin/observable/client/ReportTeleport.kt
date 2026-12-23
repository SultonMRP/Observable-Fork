package observable.client

import net.minecraft.client.Minecraft
import net.minecraft.core.BlockPos
import net.minecraft.resources.Identifier

object ReportTeleport {
    fun entity(dim: Identifier, entityId: Int) {
        send("observable tp $dim entity $entityId")
    }

    fun position(dim: Identifier, pos: BlockPos) {
        send("observable tp $dim position ${pos.x} ${pos.y} ${pos.z}")
    }

    private fun send(command: String) {
        Minecraft.getInstance().player?.connection?.sendCommand(command)
    }
}
