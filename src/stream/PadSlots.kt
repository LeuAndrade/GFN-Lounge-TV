package app.kumori.tv.stream

/** Assignment survives other devices leaving, including player one. */
class PadSlots {
    private val devices=mutableMapOf<Int,Int>()
    var bitmap=0
        private set
    fun lookup(id:Int)=devices[id]
    fun claim(id:Int):Int {
        devices[id]?.let{return it}
        val slot=(0..3).firstOrNull{it !in devices.values}?:return -1
        devices[id]=slot
        return slot
    }
    fun connect(slot:Int){bitmap=bitmap or (0x101 shl slot)}
    fun disconnected(present:(Int)->Boolean)=devices.toList().filterNot{present(it.first)}
    fun release(id:Int){
        val slot=devices.remove(id)?:return
        bitmap=bitmap and (0x101 shl slot).inv()
    }
}
