package app.quarantine.seeker

import org.json.JSONArray
import org.json.JSONObject
import java.net.URL
import javax.net.ssl.HttpsURLConnection
import java.math.BigDecimal
import java.time.Instant
import java.util.Locale

const val USDC="EPjFWdd5AufqSSqeM2qN1xzybapC8G4wEGGkZwyTDt1v"
const val USDT="Es9vMFrzaCERmJfrF4H2FYD4KCoNkY11McCe8BenwNYB"
const val SOL="SOL"
val symbols=mapOf(USDC to "USDC",USDT to "USDT",SOL to SOL)
val prices=mapOf(USDC to "usd-coin",USDT to "tether",SOL to "solana")
fun String.short()=if(length>16)take(6)+"…"+takeLast(5) else this
fun String.valid(bytes:Int):Boolean {
 val alphabet="123456789ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz"
 if(length !in bytes..(bytes*1.4).toInt()||any{it !in alphabet})return false
 var n=java.math.BigInteger.ZERO
 for(c in this)n=n*58.toBigInteger()+alphabet.indexOf(c).toBigInteger()
 return (n.bitLength()+7)/8+takeWhile{it=='1'}.length==bytes
}
fun JSONArray?.objects()= (0 until (this?.length()?:0)).mapNotNull{this?.optJSONObject(it)}
fun json(vararg fields:Pair<String,Any>)=JSONObject().apply{fields.forEach{put(it.first,it.second)}}
fun time(t:Long)=Instant.ofEpochSecond(t).toString().replace("T"," ").replace("Z"," UTC")
fun usd(v:Double)=String.format(Locale.US,"$%,.2f",v)
data class Leg(val source:String,val destination:String,val mint:String,val amount:String,val fromAccount:String,val toAccount:String){
 val unit get()=symbols[mint]?:mint.short()
 val summary get()=amount+" "+unit
}
data class Record(val sig:String,val at:Long,val legs:List<Leg>,val complex:Boolean,val freeze:Boolean)
fun decode(d:JSONObject):Record {
 val tx=d.getJSONObject("transaction")
 val meta=d.getJSONObject("meta")
 require(meta.isNull("err")){"Failed transaction. No successful payment."}
 val message=tx.getJSONObject("message")
 val keys=message.getJSONArray("accountKeys").objects().map{it.getString("pubkey")}
 fun tokenMap(field:String)=meta.optJSONArray(field).objects().associateBy{keys[it.getInt("accountIndex")]}
 val pre=tokenMap("preTokenBalances");val post=tokenMap("postTokenBalances")
 val outer=message.getJSONArray("instructions").objects()
 val inner=meta.optJSONArray("innerInstructions").objects().flatMap{it.optJSONArray("instructions").objects()}
 val all=outer+inner
 val legs=all.mapNotNull{ix->
  val parsed=ix.optJSONObject("parsed")?:return@mapNotNull null
  if(parsed.optString("type") !in listOf("transfer","transferChecked","transferCheckedWithFee"))return@mapNotNull null
  val a=parsed.getJSONObject("info");val src=a.optString("source");val dest=a.optString("destination")
  if(ix.optString("program")=="system"&&a.has("lamports"))return@mapNotNull Leg(src,dest,SOL,BigDecimal(a.get("lamports").toString()).movePointLeft(9).stripTrailingZeros().toPlainString(),src,dest)
  if(ix.optString("program") !in listOf("spl-token","spl-token-2022"))return@mapNotNull null
  val x=pre[src];val y=post[dest];val token=a.optJSONObject("tokenAmount")
  val mint=a.optString("mint").ifBlank{x?.optString("mint")?:y?.optString("mint")?:""}
  val decimals=token?.optInt("decimals")?:x?.optJSONObject("uiTokenAmount")?.optInt("decimals")?:y?.optJSONObject("uiTokenAmount")?.optInt("decimals")
  val amount=if(decimals==null)"Unknown" else BigDecimal(token?.getString("amount")?:a.getString("amount")).movePointLeft(decimals).stripTrailingZeros().toPlainString()
  Leg(x?.optString("owner").orEmpty(),y?.optString("owner").orEmpty(),mint,amount,src,dest)
 }
 return Record(tx.getJSONArray("signatures").getString(0),d.optLong("blockTime"),legs,legs.size>1||inner.any{it.optJSONObject("parsed")?.optString("type")?.startsWith("transfer")==true},all.any{it.optJSONObject("parsed")?.optString("type")=="freezeAccount"})
}
fun net(url:String,body:JSONObject?=null):JSONObject{
 val c=URL(url).openConnection() as HttpsURLConnection
 try{
 c.instanceFollowRedirects=false;c.connectTimeout=9000;c.readTimeout=28000
 c.setRequestProperty("Accept","application/json")
 if(body!=null){c.doOutput=true;c.setRequestProperty("Content-Type","application/json");c.outputStream.use{it.write(body.toString().toByteArray())}}
 check(c.responseCode==200){"Service unavailable (HTTP ${c.responseCode}). Try again later."}
 return JSONObject(c.inputStream.bufferedReader().use{it.readText()})
 }finally{c.disconnect()}
}
fun rpc(method:String,vararg params:Any):Any{
 val obj=net("https://api.mainnet-beta.solana.com",json("method" to method,"params" to JSONArray().apply{params.forEach{put(it)}},"jsonrpc" to "2.0","id" to 1))
 check(!obj.isNull("result")){"Solana RPC could not return this record. Check the signature or retry."}
 return obj.get("result")
}
fun lookup(sig:String):JSONObject{
 require(sig.valid(64)){"Enter a Solana transaction signature."}
 val r=rpc("getTransaction",sig,json("encoding" to "jsonParsed","commitment" to "finalized","maxSupportedTransactionVersion" to 1)) as JSONObject
 check(r.getJSONObject("transaction").getJSONArray("signatures").getString(0)==sig)
 return r
}
fun quote(record:Record,leg:Leg,snap:JSONObject):String {
 val id=prices[leg.mint]?:return "No supported market for this mint."
 val q=snap.optJSONArray(record.sig)
 val amount=leg.amount.toDoubleOrNull()?:return "Quantity unavailable"
 val point=if(q!=null) q else {
 val t=record.at
 net("https://api.coingecko.com/api/v3/coins/$id/market_chart/range?vs_currency=usd&from=${t-7200}&to=$t").getJSONArray("prices").let{arr->
 (arr.length()-1 downTo 0).map{arr.getJSONArray(it)}.firstOrNull{it.getLong(0)/1000<=t}
 }}?:return "No historical quote available."
 return usd(amount*point.getDouble(1))+" at "+time(point.getLong(0)/1000)+(if(q!=null)" · saved quote" else "")
}
fun screen(address:String):String{
 require(address.valid(32))
 val r=net("https://intelapi.publicaml.org/v2/enrich",json("addresses" to JSONArray().put(json("wallet_address" to address,"chain" to "SOL"))))
 val e=r.getJSONArray("entities").objects().firstOrNull{it.optString("wallet_address")==address&&it.optString("chain")=="SOL"}?:return "Unknown · no PublicAML record"
 val risk=e.optJSONObject("risk")
 val designation=e.optJSONObject("axes")?.optJSONObject("legal_status")?.optJSONObject("designation")
 if(designation!=null)return "Listed · "+designation.optString("authority")+" · "+designation.optString("entity_name")+" · "+designation.optString("as_of")
 if(risk==null||!risk.optBoolean("scored"))return "Unknown · unscored"
 return risk.optString("level","Unknown")+" · "+risk.optString("scope","limited coverage").replace('_',' ')+" · address signal only"
}
