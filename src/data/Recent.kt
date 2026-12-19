package app.kumori.tv.data

import org.json.JSONArray
import org.json.JSONObject

/** Only catalog snapshots seen by this account, and only after a first frame. */
object Recent {
    private const val LIMIT=20
    private fun objects(a:JSONArray)=(0 until a.length()).mapNotNull{a.optJSONObject(it)}
    private fun normalized(s:String)=java.text.Normalizer.normalize(s,java.text.Normalizer.Form.NFD)
        .replace(Regex("\\p{Mn}+"),"").lowercase().replace(Regex("[^a-z0-9]"),"")
    fun add(history:JSONArray,game:JSONObject,variant:String,now:Long):JSONArray {
        val id=game.str("id")
        val stores=objects(game.optJSONArray("variants")?:return history)
        if(id.isBlank() || stores.none{it.str("id")==variant})return history
        val item=JSONObject(game.toString()).put("played",now).put("lastStore",variant)
        return JSONArray((listOf(item)+objects(history).filter{it.str("id")!=id}).take(LIMIT))
    }
    fun insert(rows:JSONArray,catalog:List<JSONObject>,history:JSONArray,label:String):JSONArray {
        val local=objects(history)
        val newest=(catalog+local).filter{it.optLong("played",0)>0 && it.str("id").isNotBlank()}
            .sortedByDescending{it.optLong("played")}.distinctBy{it.str("id")}.take(LIMIT)
        if(newest.isEmpty())return rows
        val fresh=catalog.associateBy{it.str("id")}
        val games=newest.map{entry->
            val latest=fresh[entry.str("id")]?:entry
            JSONObject(latest.toString()).put("lastStore",entry.str("lastStore")).put("played",entry.optLong("played"))
        }
        val items=objects(rows).filterNot{normalized(it.str("title")) in setOf("volteajogar","continuejogando","jumpbackin","continueplaying","playagain","recentlyplayed")}
            .toMutableList()
        val index=items.indexOfFirst{
            val title=normalized(it.str("title"))
            title.contains("quintagfn")||title.contains("quintafeiragfn")||title.contains("gfnthursday")||title.contains("quintageforcenow")
        }
        items.add(if(index<0)0 else index,JSONObject().put("title",label).put("games",JSONArray(games)).put("recent",true))
        return JSONArray(items)
    }
}
