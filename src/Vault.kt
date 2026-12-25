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
    // Scope the encrypted value to this provider and profile. Without a stable
    // subject, only reuse it during the current sign-in.
    private fun ageKey(owner:String):String {
        if(owner.isBlank())return "age.current"
        val digest=java.security.MessageDigest.getInstance("SHA-256").digest(owner.toByteArray())
        return "age."+Base64.encodeToString(digest,Base64.NO_WRAP)
    }
    fun age(owner:String):Int?=runCatching {
        val name=ageKey(owner)
        val bytes=Base64.decode(prefs.getString(name,null)?:return null,Base64.DEFAULT)
        val cipher=Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE,key(),GCMParameterSpec(128,bytes,0,12))
        cipher.updateAAD(name.toByteArray())
        cipher.doFinal(bytes,12,bytes.size-12).single().toInt().takeIf{it in 1..125}
    }.getOrNull()
    fun saveAge(owner:String,years:Int?) {
        val name=ageKey(owner)
        if(years==null){prefs.edit().remove(name).apply();return}
        require(years in 1..125)
        val cipher=Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE,key())
        cipher.updateAAD(name.toByteArray())
        val bytes=cipher.iv+cipher.doFinal(byteArrayOf(years.toByte()))
        prefs.edit().putString(name,Base64.encodeToString(bytes,Base64.NO_WRAP)).apply()
    }
    fun clear(){prefs.edit().remove("age.current").remove("session").remove("provider").remove("historyOwner").remove("recent").remove("lastZone").apply()}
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
