package br.tv.prisma.cloud

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties.*
import android.util.Base64
import javax.crypto.*
import java.security.KeyStore
import javax.crypto.spec.GCMParameterSpec
import app.kumori.tv.data.Nvidia
import org.json.JSONObject

class Vault(ctx:Context) {
    val prefs=ctx.getSharedPreferences("account",0)
    private val alias="prisma.session"
    private fun key():SecretKey {
        val s=KeyStore.getInstance("AndroidKeyStore").apply{load(null)}
        return (s.getKey(alias,null) as? SecretKey) ?: KeyGenerator.getInstance(KEY_ALGORITHM_AES,"AndroidKeyStore").apply{
            init(KeyGenParameterSpec.Builder(alias,PURPOSE_ENCRYPT or PURPOSE_DECRYPT).setBlockModes(BLOCK_MODE_GCM).setEncryptionPaddings(ENCRYPTION_PADDING_NONE).build())
        }.generateKey()
    }
    fun clear(){prefs.edit().remove("session").remove("provider").remove("historyOwner").remove("recent").remove("lastZone").apply()}
    fun save(t:Nvidia.Tokens,provider:String) {
        val c=Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.ENCRYPT_MODE,key())
        val bytes=JSONObject().put("a",t.access).put("r",t.refresh).put("i",t.id).put("e",t.expiresAtMs).put("c",t.client).put("d",t.clientExpiresAtMs).toString().toByteArray()
        prefs.edit().putString("session",Base64.encodeToString(c.iv+c.doFinal(bytes),Base64.NO_WRAP)).putString("provider",provider).apply()
    }
    fun load():Nvidia.Tokens?=runCatching {
        val b=Base64.decode(prefs.getString("session",null)?:return null,Base64.DEFAULT)
        val c=Cipher.getInstance("AES/GCM/NoPadding")
        c.init(Cipher.DECRYPT_MODE,key(),GCMParameterSpec(128,b,0,12))
        val j=JSONObject(String(c.doFinal(b,12,b.size-12)))
        Nvidia.Tokens(j.getString("a"),j.optString("r").ifBlank{null},j.optString("i").ifBlank{null},j.getLong("e"),j.optString("c").ifBlank{null},j.optLong("d"))
    }.getOrNull()
}
