package br.tv.prisma.cloud

import android.app.AlertDialog
import android.view.KeyEvent
import android.view.InputDevice
import app.kumori.tv.stream.Keymap
import org.json.JSONObject

/** Bind a key delivered by Android to one remote keyboard key. Keep TV navigation available. */
class InputSettings(private val a:Main) {
    private val prefs=a.vault.prefs
    private val map=JSONObject(prefs.getString("gameKeys","{}") ?: "{}")
    private fun label(k:Int)=KeyEvent.keyCodeToString(k).removePrefix("KEYCODE_")
    private fun tr(pt:String,en:String)=a.tr(pt,en)
    private fun store(){prefs.edit().putString("gameKeys",map.toString()).apply()}
    private fun id(e:KeyEvent):String {
        val d=e.device
        val kind=when {
            d?.supportsSource(InputDevice.SOURCE_GAMEPAD)==true -> "Pad"
            d?.keyboardType==InputDevice.KEYBOARD_TYPE_ALPHABETIC -> "KB"
            else -> "TV"
        }
        return "$kind · ${label(e.keyCode)}"
    }
    fun keyboardBack(e:KeyEvent)=e.keyCode==KeyEvent.KEYCODE_BACK &&
        e.device?.keyboardType==InputDevice.KEYBOARD_TYPE_ALPHABETIC &&
        e.device?.supportsSource(InputDevice.SOURCE_GAMEPAD)!=true && e.device?.isVirtual==false
    fun mapped(e:KeyEvent)=if(map.length()==0)null else Keymap.of(map.optInt(id(e),-1))
    fun show(){
        val ids=map.keys().asSequence().sorted().toList()
        val labels=listOf(tr("Adicionar atalho","Add binding"),tr("Voltar do teclado físico","Physical keyboard Back"))+ids.map{"$it → ${label(map.getInt(it))}"}
        AlertDialog.Builder(a).setTitle(tr("Mapear teclas","Key mapping"))
            .setItems(labels.toTypedArray()){_,index->
                when(index){
                    0->listen()
                    1->target("KB · BACK")
                    else->target(ids[index-2])
                }
            }.setNegativeButton(tr("Voltar","Back"),null).show()
    }
    private fun listen(){
        val box=AlertDialog.Builder(a).setTitle(tr("Pressione uma tecla ou botão","Press a key or button"))
            .setMessage(tr("Voltar cancela. Menu e teclas do sistema ficam reservados.","Back cancels. Menu and system keys stay reserved."))
            .create()
        box.setOnKeyListener{_,k,e->
            when(k){
                KeyEvent.KEYCODE_BACK,KeyEvent.KEYCODE_HOME,KeyEvent.KEYCODE_POWER,
                KeyEvent.KEYCODE_VOLUME_DOWN,KeyEvent.KEYCODE_VOLUME_UP,KeyEvent.KEYCODE_VOLUME_MUTE -> false
                KeyEvent.KEYCODE_UNKNOWN,KeyEvent.KEYCODE_MENU,KeyEvent.KEYCODE_BUTTON_MODE -> true
                else -> {
                    if(e.action==KeyEvent.ACTION_DOWN && e.repeatCount==0){
                        val source=id(e)
                        box.dismiss()
                        target(source)
                    }
                    true
                }
            }
        }
        box.show()
    }
    private fun target(source:String){
        val codes=listOf(111,66,62,61,67)+(1..KeyEvent.getMaxKeyCode()).filter{Keymap.of(it)!=null && it !in listOf(111,66,62,61,67)}
        val offset=if(map.has(source))1 else 0
        val labels=(if(offset==1)listOf(tr("Remover","Remove")) else emptyList())+codes.map(::label)
        AlertDialog.Builder(a).setTitle(source).setItems(labels.toTypedArray()){_,i->
            if(i<offset)map.remove(source) else map.put(source,codes[i-offset])
            store()
            show()
        }.setNegativeButton(tr("Cancelar","Cancel"),null).show()
    }
}
