package br.com.heydjow.netblock.vpn

import android.content.Context
import android.os.ParcelFileDescriptor
import br.com.heydjow.netblock.vpn.parser.IpPacketParser
import java.io.FileInputStream
import java.io.FileOutputStream
import java.io.InterruptedIOException

class TunLoop(
    private val ctx: Context,
    tun: ParcelFileDescriptor
) : Runnable {

    private val input = FileInputStream(tun.fileDescriptor)
    private val output = FileOutputStream(tun.fileDescriptor)

    @Volatile
    private var running = true

    fun stop() {
        running = false
        try {
            input.close()
        } catch (_: Exception) {}
        try {
            output.close()
        } catch (_: Exception) {}
    }

    /**
     * Filtragem rápida nos bytes brutos antes de qualquer parsing completo.
     * Retorna true apenas para pacotes IPv4 TCP/UDP com porta 53 (origem ou destino).
     * Não aloca objetos: lê direto do buffer bruto.
     */
    private fun isDnsFastPath(buffer: ByteArray, len: Int): Boolean {
        if (len < 20) return false

        val versionIhl = buffer[0].toInt() and 0xFF
        if (versionIhl shr 4 != 4) return false // não é IPv4

        val ihl = (versionIhl and 0x0F) * 4 // tamanho do cabeçalho IP em bytes
        if (len < ihl + 4) return false // não há espaço para as duas portas

        val protocol = buffer[9].toInt() and 0xFF
        if (protocol != IpPacketParser.PROTO_TCP && protocol != IpPacketParser.PROTO_UDP) {
            return false // não é TCP nem UDP: descarta sem parse
        }

        // portas em big-endian: origem em ihl, destino em ihl + 2
        val srcPort = ((buffer[ihl].toInt() and 0xFF) shl 8) or (buffer[ihl + 1].toInt() and 0xFF)
        val dstPort = ((buffer[ihl + 2].toInt() and 0xFF) shl 8) or (buffer[ihl + 3].toInt() and 0xFF)

        return srcPort == 53 || dstPort == 53
    }

    override fun run() {
        val buffer = ByteArray(32767)

        try {
            while (running && !Thread.currentThread().isInterrupted) {
                val len = input.read(buffer) // bloqueante, não é busy-wait
                if (len > 0 && isDnsFastPath(buffer, len)) {
                    output.write(buffer, 0, len) // repasse direto, sem alocar PacketInfo
                }
                // pacotes que não são DNS (porta 53) são descartados
            }
        } catch (e: InterruptedIOException) {
            // ✅ encerramento normal da VPN
        } catch (e: Exception) {
            e.printStackTrace()
        } finally {
            stop()
        }
    }
}
