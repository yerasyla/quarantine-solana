package app.quarantine.seeker

import org.json.JSONObject
import org.json.JSONArray
import java.math.BigDecimal
import kotlinx.coroutines.*

data class Position(val key:String,val mint:String,val qty:BigDecimal,val frozen:Boolean){
 fun match(list:Set<String>)=key in list||mint in list
 val amount get()=qty.stripTrailingZeros().toPlainString()
 val symbol get()=symbols[mint]?:mint.short()
}
data class Inventory(val accounts:List<Position>,val missing:List<String>,val price:Map<String,Double>){
 val funded=accounts.filter{it.qty.signum()>0}
 val frozen=funded.filter{it.frozen}
 val priced=funded.filter{price.containsKey(it.mint)}
 fun value(rows:List<Position>)=rows.filter{price.containsKey(it.mint)}.takeIf{it.isNotEmpty()}?.let{usd(it.sumOf{p->p.qty.toDouble()*price.getValue(p.mint)})}
}
data class Signal(val designation:String?,val level:String?,val indirect:Boolean,val outbound:Boolean,val scope:String)
fun parseSignal(e:JSONObject):Signal {
 val legal=e.optJSONObject("axes")?.optJSONObject("legal_status")
 val designation=legal?.optJSONObject("designation")
 val risk=e.optJSONObject("risk")
 val details=risk?.optJSONObject("breakdown")
 return Signal(if(legal?.optString("category")=="sanction")designation?.let{
 listOf(it.optString("authority"),it.optString("entity_name"),it.optString("as_of")).filter{v->v.isNotBlank()}.joinToString(" · ")}?:"Sanctions category" else null,
 risk?.takeIf{it.optBoolean("scored")}?.optString("level"),(details?.optDouble("indirect_exposure")?:0.0)>0,
 (details?.optJSONObject("outbound_exposure")?.optInt("count")?:0)>0,
 risk?.optString("scope")?.replace('_',' ').orEmpty())
}
fun fetchSignal(address:String):Signal? {
 require(address.valid(32))
 val arr=JSONArray().put(json("wallet_address" to address,"chain" to "SOL"))
 val entity=net("https://intelapi.publicaml.org/v2/enrich",json("addresses" to arr))
 .getJSONArray("entities").objects().firstOrNull{it.optString("wallet_address")==address&&it.optString("chain")=="SOL"}
 return entity?.let(::parseSignal)
}
fun sol(address:String,v:Long)=Position(address,SOL,BigDecimal.valueOf(v,9),false)
fun priceMap(r:JSONObject)=prices.mapNotNull{(mint,id)->
 val price=r.optJSONObject(id)?.optDouble("usd")?:return@mapNotNull null
 if(price.isFinite()&&price>0)mint to price else null
}.toMap()
fun sampleInventory(w:JSONObject,p:JSONObject)=Inventory(w.getJSONArray("accounts").objects().map{
 Position(it.getString("key"),it.getString("mint"),it.getString("qty").toBigDecimal(),it.getString("state")=="frozen")
}+sol(w.getString("a"),w.getLong("bal")),emptyList(),priceMap(p))
fun liveAccounts(a:String,program:String):List<Position>{
 val result=rpc("getTokenAccountsByOwner",a,json("programId" to program),json("encoding" to "jsonParsed","commitment" to "finalized")) as JSONObject
 return result.getJSONArray("value").objects().map{
 val info=it.getJSONObject("account").getJSONObject("data").getJSONObject("parsed").getJSONObject("info")
 require(info.getString("owner")==a)
 val t=info.getJSONObject("tokenAmount")
 Position(it.getString("pubkey"),info.getString("mint"),t.getString("amount").toBigDecimal().movePointLeft(t.getInt("decimals")),info.getString("state")=="frozen")
 }
}
suspend fun inventory(a:String):Inventory=coroutineScope{
 val jobs=mapOf("SPL" to "TokenkegQfeZyiNwAJbNbGKPFXCWuBvf9Ss623VQ5DA","Token-2022" to "TokenzQdBNbLqP5VEhdkAS6EPFLC1PHnBqCXEpPxuEb","SOL" to "").mapValues{(_,program)->
 async(Dispatchers.IO){runCatching{
 if(program.isEmpty())listOf(sol(a,(rpc("getBalance",a,json("commitment" to "finalized")) as JSONObject).getLong("value"))) else liveAccounts(a,program)
 }.getOrNull()}}
 val quote=async(Dispatchers.IO){runCatching{priceMap(net("https://api.coingecko.com/api/v3/simple/price?ids=solana,tether,usd-coin&vs_currencies=usd&include_last_updated_at=true"))}.getOrDefault(emptyMap())}
 val results=jobs.mapValues{it.value.await()}
 Inventory(results.values.filterNotNull().flatten(),results.filterValues{it==null}.keys.toList(),quote.await())
}
fun cleanAddress(raw:String)=raw.trim().substringBefore('?').trimEnd('/').substringAfterLast('/').removePrefix("solana:").trim()
