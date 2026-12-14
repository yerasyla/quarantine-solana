package app.quarantine.seeker
import android.app.*
import android.app.job.*
import android.content.*
import android.os.Build
import kotlinx.coroutines.*
import org.json.*

val Context.prefs get()=getSharedPreferences("watch",Context.MODE_PRIVATE)
fun Context.listed()=assets.open("sdn.txt").bufferedReader().use{it.readLines().toSet()}
fun Context.items()=JSONArray(prefs.getString("items","[]")).objects()
fun Context.schedule(on:Boolean){
 val job=getSystemService(JobScheduler::class.java)
 job.cancel(26)
 if(on)job.schedule(JobInfo.Builder(26,ComponentName(this,Watch::class.java)).setPeriodic(15*60*1000L).setPersisted(true).setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY).build())
}
fun Context.alert(text:String){
 val svc=getSystemService(NotificationManager::class.java)
 svc.createNotificationChannel(NotificationChannel("receipts","Incoming transfers",NotificationManager.IMPORTANCE_HIGH))
 val pi=PendingIntent.getActivity(this,0,Intent(this,MainActivity::class.java),PendingIntent.FLAG_IMMUTABLE)
 val n=Notification.Builder(this,"receipts").setSmallIcon(R.drawable.mark).setContentTitle("Quarantine • Review deposit").setVisibility(Notification.VISIBILITY_PRIVATE).setContentText(text).setContentIntent(pi).setAutoCancel(true).build()
 runCatching{svc.notify(34,n)}
}
private val scanLock=java.util.concurrent.atomic.AtomicBoolean()
fun Context.scan():String{
 if(!scanLock.compareAndSet(false,true))return "Scan already running"
 try{
 val owner=prefs.getString("wallet","").orEmpty()
 require(owner.valid(32))
 val accounts=mutableListOf(owner)
 var partial=false
 for(m in listOf(USDC,USDT)){
 try{
 val t=rpc("getTokenAccountsByOwner",owner,json("mint" to m),json("encoding" to "base64","dataSlice" to json("offset" to 0,"length" to 0))) as JSONObject
 val all=t.getJSONArray("value").objects();if(all.size>3)partial=true
 accounts.addAll(all.take(3).map{it.getString("pubkey")})
 }catch(e:Exception){partial=true}
 }
 val seen=prefs.getStringSet("seen",emptySet()).orEmpty().toMutableSet()
 val queue=mutableListOf<JSONObject>()
 for(a in accounts){
 try{
 val rows=(rpc("getSignaturesForAddress",a,json("limit" to 6,"commitment" to "finalized")) as JSONArray).objects()
 queue.addAll(rows.filter{it.isNull("err")&&it.getString("signature") !in seen})
 }catch(e:Exception){partial=true}
 }
 val entries=items().toMutableList()
 val todo=queue.distinctBy{it.getString("signature")}.sortedByDescending{it.optLong("blockTime")}
 var fresh=0
 for(row in todo.take(6)){
 if(prefs.getString("wallet","")!=owner)return "Watch changed"
 val sig=row.getString("signature")
 try{
 val data=lookup(sig);val rec=decode(data)
 val incoming=rec.legs.filter{it.destination==owner&&it.source!=owner&&it.mint in symbols}
 if(incoming.isNotEmpty()){
 val hits=incoming.any{it.source in listed()||it.fromAccount in listed()}
 val status=when{
 hits->"List match"
 rec.complex->"Review routing"
 incoming.any{it.source.isEmpty()}->"Unknown owner"
 prefs.getBoolean("online",false)->runCatching{screen(incoming.first().source)}.getOrDefault("Screen unavailable")
 else->"Local check only"
 }
 if(prefs.getString("wallet","")!=owner)return "Watch changed"
 entries.add(json("data" to data,"status" to status))
 fresh++
 val partialRows=entries.distinctBy{decode(it.getJSONObject("data")).sig}.sortedByDescending{decode(it.getJSONObject("data")).at}.take(25)
 prefs.edit().putString("items",JSONArray(partialRows).toString()).putString("last","Checking recent transfers · $fresh added").apply()
 alert(status+" · "+incoming.first().summary)
 }
 seen.add(sig)
 }catch(e:Exception){partial=true}
 }
 if(prefs.getString("wallet","")!=owner)return "Watch changed"
 val status=(if(partial||todo.size>6)"Partial scan" else "Recent scan")+" · $fresh added · "+time(System.currentTimeMillis()/1000)
 prefs.edit().putStringSet("seen",seen.toList().takeLast(300).toSet()).putString("items",JSONArray(entries.distinctBy{decode(it.getJSONObject("data")).sig}.sortedByDescending{decode(it.getJSONObject("data")).at}.take(25)).toString()).putString("last",status).apply()
 return status
 }finally{scanLock.set(false)}
}
class Watch:JobService(){
 var job:Job?=null
 override fun onStartJob(p:JobParameters):Boolean{
 job=CoroutineScope(Dispatchers.IO).launch{
 val failed=runCatching{scan()}.isFailure
 jobFinished(p,failed)
 };return true
 }
 override fun onStopJob(p:JobParameters):Boolean{job?.cancel();return false}
}
