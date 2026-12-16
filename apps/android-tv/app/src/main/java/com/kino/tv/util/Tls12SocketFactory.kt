package com.kino.tv.util

import android.os.Build
import android.util.Log
import java.io.IOException
import java.net.InetAddress
import java.net.Socket
import javax.net.ssl.SSLContext
import javax.net.ssl.SSLSocket
import javax.net.ssl.SSLSocketFactory

class Tls12SocketFactory(private val delegate: SSLSocketFactory) : SSLSocketFactory() {

    override fun getDefaultCipherSuites(): Array<String> = delegate.defaultCipherSuites
    override fun getSupportedCipherSuites(): Array<String> = delegate.supportedCipherSuites

    @Throws(IOException::class)
    override fun createSocket(): Socket = delegate.createSocket().patch()

    @Throws(IOException::class)
    override fun createSocket(s: Socket, host: String, port: Int, autoClose: Boolean): Socket =
        delegate.createSocket(s, host, port, autoClose).patch()

    @Throws(IOException::class)
    override fun createSocket(host: String, port: Int): Socket =
        delegate.createSocket(host, port).patch()

    @Throws(IOException::class)
    override fun createSocket(host: String, port: Int, localHost: InetAddress, localPort: Int): Socket =
        delegate.createSocket(host, port, localHost, localPort).patch()

    @Throws(IOException::class)
    override fun createSocket(host: InetAddress, port: Int): Socket =
        delegate.createSocket(host, port).patch()

    @Throws(IOException::class)
    override fun createSocket(address: InetAddress, port: Int, localAddress: InetAddress, localPort: Int): Socket =
        delegate.createSocket(address, port, localAddress, localPort).patch()

    private fun Socket.patch(): Socket {
        if (this is SSLSocket) {
            try {
                val supported = enabledProtocols
                val targetProtocols = mutableListOf("TLSv1.2", "TLSv1.1")
                supported?.filterTo(targetProtocols) { it != "TLSv1.2" && it != "TLSv1.1" }
                enabledProtocols = targetProtocols.toTypedArray()
            } catch (e: Exception) {
                Log.w("Tls12SocketFactory", "Error enabling TLS 1.2: ${e.message}")
            }
        }
        return this
    }

    companion object {
        fun enableTls12() {
            if (Build.VERSION.SDK_INT in 16..22) {
                try {
                    val sslContext = SSLContext.getInstance("TLSv1.2")
                    sslContext.init(null, null, null)
                    sslContext.createSSLEngine()
                } catch (e: Exception) {
                    Log.e("Tls12SocketFactory", "Error enabling TLS 1.2: ${e.message}")
                }
            }
        }
    }
}
