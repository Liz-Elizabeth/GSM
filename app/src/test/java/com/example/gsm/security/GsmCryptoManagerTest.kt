package com.example.gsm.security

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pruebas unitarias de cifrado autenticado AES-256-GCM en GsmCryptoManager.
 */
class GsmCryptoManagerTest {

    @Test
    fun encryptYDecrypt_roundtripConTildesYCaracteresEspeciales() {
        val secreto = "Servidor ERP caído — Ip: 192.168.10.24 · Prioridad Crítica!"
        val cifrado = GsmCryptoManager.encrypt(secreto)

        assertTrue(cifrado.startsWith("ENC:v1:"))
        assertNotEquals(secreto, cifrado)
        assertEquals(secreto, GsmCryptoManager.decrypt(cifrado))
    }

    @Test
    fun encrypt_generaIvAleatorioPorLlamada() {
        val texto = "Credencial temporal de respaldo"
        val c1 = GsmCryptoManager.encrypt(texto)
        val c2 = GsmCryptoManager.encrypt(texto)

        assertNotEquals(c1, c2)
        assertEquals(texto, GsmCryptoManager.decrypt(c1))
        assertEquals(texto, GsmCryptoManager.decrypt(c2))
    }

    @Test
    fun decrypt_respetaTextoPlanoLegacyYManejaVacioOFormatoInvalido() {
        assertEquals("", GsmCryptoManager.encrypt(null))
        assertEquals("", GsmCryptoManager.encrypt(""))
        assertEquals("", GsmCryptoManager.decrypt(null))
        assertEquals("Ticket legacy sin cifrar", GsmCryptoManager.decrypt("Ticket legacy sin cifrar"))
        assertEquals("ENC:v1:base64-corrupto-$$$", GsmCryptoManager.decrypt("ENC:v1:base64-corrupto-$$$"))
    }
}
