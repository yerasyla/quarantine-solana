package app.quarantine.seeker

import android.app.Activity
import android.content.*
import android.net.Uri
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.compose.BackHandler
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.*
import kotlinx.coroutines.*
import org.json.JSONObject

val ink=Color(0xff0b1013)
val slate=Color(0xff172025)
val lime=Color(0xffcbfa70)
val muted=Color(0xffadbbbf)
val amber=Color(0xffffc078)
val red=Color(0xffff907d)
val white=Color(0xfff4f6f1)
val shape=RoundedCornerShape(19.dp)
val fill=Modifier.fillMaxWidth()
data class Demo(val id:String,val title:String,val hint:String,val accent:Color)
val demos=listOf(
 Demo("47jWYy","82,030 USDT","Listed sender",red),
 Demo("vsV5Z6","10 USDT","Listed recipient",red),
 Demo("5pbAqp","0.182786 USDC","Recent payment",lime),
 Demo("5nsKwj","58,950 USDC","Missing owner data",amber),
 Demo("2UrbGS","Freeze instruction","No payment",muted))
@Composable fun Title(s:String,size:Int=28,c:Color=white){Text(s,fontSize=size.sp,fontWeight=FontWeight.Bold,color=c,letterSpacing=(-0.6).sp,lineHeight=(size+5).sp)}
@Composable fun Copy(s:String,c:Color=muted){Text(s,color=c,fontSize=14.sp,lineHeight=20.sp)}
@Composable fun Tag(s:String,c:Color=lime){Text(s.uppercase(),color=c,fontSize=11.sp,fontFamily=FontFamily.Monospace,fontWeight=FontWeight.Bold,letterSpacing=1.sp)}
@Composable fun Panel(color:Color=slate,content:@Composable ColumnScope.()->Unit){
 Column(fill.background(color,shape).padding(18.dp),verticalArrangement=Arrangement.spacedBy(10.dp),content=content)
}
@Composable fun Action(s:String,primary:Boolean=true,onClick:()->Unit){
 Button(onClick,fill.heightIn(min=50.dp),shape=RoundedCornerShape(14.dp),colors=ButtonDefaults.buttonColors(containerColor=if(primary)lime else Color(0xff29363d),contentColor=if(primary)ink else white)){
 Text(s,fontSize=15.sp,fontWeight=FontWeight.Bold)
 }}
@Composable fun Field(s:String,hint:String,set:(String)->Unit){
 OutlinedTextField(s,set,fill,placeholder={Text(hint,fontSize=14.sp)},maxLines=3,shape=RoundedCornerShape(14.dp),textStyle=LocalTextStyle.current.copy(fontFamily=FontFamily.Monospace,fontSize=13.sp))
}
fun Activity.open(url:String){runCatching{startActivity(Intent(Intent.ACTION_VIEW,Uri.parse(url)))}}
const val APP_SITE = "https://quarantine-solana.web.app/"
class MainActivity:ComponentActivity(){
 override fun onCreate(savedInstanceState:Bundle?){
 super.onCreate(savedInstanceState);enableEdgeToEdge(statusBarStyle=androidx.activity.SystemBarStyle.dark(android.graphics.Color.TRANSPARENT))
 setContent{MaterialTheme(colorScheme=darkColorScheme(primary=lime,background=ink,surface=slate,onSurface=white)){
 Surface(Modifier.fillMaxSize(),color=ink){
  var accepted by remember { mutableStateOf(prefs.getBoolean("terms_20261215",false)) }
  if(accepted) App() else Column(Modifier.safeDrawingPadding().verticalScroll(rememberScrollState()).padding(24.dp),verticalArrangement=Arrangement.spacedBy(16.dp)){
   Tag("Solana • Quarantine")
   Title("Before you start",32)
   Copy("Review public Solana payments. Results are partial and may be outdated. Quarantine cannot freeze funds or determine legal status.",white)
   Panel {
    Title("What leaves your phone",20)
    Copy("Live checks share public addresses and transaction identifiers with Solana RPC. PublicAML receives wallet addresses for live wallet reports and optional owner or mint checks. CoinGecko receives asset and time queries.")
    Copy("Watch can check a public address in the background. Saved examples work offline. Wallet verification is optional and signs a message only.")
   }
   LegalLinks()
   Copy("By tapping Agree and continue, you accept the Terms of Use and acknowledge the Privacy Policy.")
   Action("Agree and continue"){ prefs.edit().putBoolean("terms_20261215",true).apply(); accepted=true }
   Action("Exit",false){finish()}
  }
 }
 }}
 }
 @Composable fun LegalLinks(){
  Action("Privacy Policy ↗",false){open(APP_SITE+"privacy.html")}
  Action("Terms of Use ↗",false){open(APP_SITE+"terms.html")}
  Copy("Yerasyl Amanbek · yeamanbek@gmail.com")
 }
 @Composable fun App(){
 val scope=rememberCoroutineScope()
 val samples=remember{demos.associate{a->a.id to decode(JSONObject(assets.open(a.id+".json").bufferedReader().use{it.readText()}))}}
 var tab by remember{mutableIntStateOf(0)}
 val snapshots=remember{JSONObject(assets.open("wallets.json").bufferedReader().use{it.readText()})}
 val examples=remember{snapshots.getJSONArray("ws").objects()}
 var address by remember{mutableStateOf("")}
 var lookupAddress by remember{mutableStateOf("")}
 var demonstration by remember{mutableStateOf(false)}
 var input by remember{mutableStateOf("")}
 var wallet by remember{mutableStateOf(prefs.getString("wallet","").orEmpty())}
 var pending by remember{mutableStateOf("")}
 var online by remember{mutableStateOf(false)}
 var detail by remember{mutableStateOf<Record?>(null)}
 var saved by remember{mutableStateOf(false)}
 var busy by remember{mutableStateOf(false)}
 var flags by remember{mutableStateOf(prefs.getStringSet("flags",emptySet()).orEmpty().toSet())}
 var error by remember{mutableStateOf("")}
 var inbox by remember{mutableStateOf(items())}
 var last by remember{mutableStateOf(prefs.getString("last","").orEmpty())}
 var confirm by remember{mutableStateOf(false)}
 fun runTask(task:suspend ()->Unit){
 if(busy)return
 scope.launch{busy=true;error=""
 try{task()}catch(e:Exception){error=e.message?.take(145)?:"Unavailable. Try again."}finally{busy=false}}
 }
 fun refresh(){runTask{last=withContext(Dispatchers.IO){applicationContext.scan()};inbox=items()}}
 fun show(r:Record,fromCache:Boolean){saved=fromCache;detail=r;error=""}
 fun lookupInput(){
 val sig=cleanAddress(input)
 if(sig.valid(32)){error="This is an address. Use Wallet instead.";return}
 val known=samples.values.find{it.sig==sig}
 if(known!=null){show(known,true);return}
 runTask{show(withContext(Dispatchers.IO){decode(lookup(sig))},false)}
 }
 LaunchedEffect(tab,wallet,detail){if(tab==2&&wallet.isNotEmpty()&&detail==null){while(true){delay(5000);val status=prefs.getString("last","").orEmpty();if(last!=status){last=status;inbox=items()}}}}
 fun back(){if(detail!=null)detail=null else lookupAddress="";error=""}
 BackHandler(detail!=null||lookupAddress!=""){back()}
 if(confirm)AlertDialog(onDismissRequest={confirm=false},title={Text("Stop watching?")},text={Text("Remove the address and local inbox on this device. This never changes your wallet.")},confirmButton={TextButton({schedule(false);prefs.edit().remove("wallet").remove("items").remove("online").remove("last").remove("seen").apply();wallet="";last="";inbox=emptyList();confirm=false}){Text("Stop & clear")}},dismissButton={TextButton({confirm=false}){Text("Cancel")}})
 Column(Modifier.fillMaxSize().safeDrawingPadding().imePadding()){
 Row(fill.padding(horizontal=19.dp,vertical=13.dp),verticalAlignment=Alignment.CenterVertically){
 if(detail!=null||lookupAddress!="")TextButton({back()}){Text("‹  Back",color=lime,fontSize=17.sp)}
 else {Image(painterResource(R.drawable.mark),null,Modifier.size(32.dp));Spacer(Modifier.width(6.dp));Title("Quarantine",21)}
 Spacer(Modifier.weight(1f));Tag("● Solana   /   read only",muted)
 }
 if(detail==null&&lookupAddress.isEmpty())Row(fill.padding(horizontal=18.dp).background(slate,shape).padding(4.dp)){
 listOf("Wallet","Transaction","Watch","Info").forEachIndexed{i,s->Box(Modifier.weight(listOf(1f,1.46f,0.94f,0.69f)[i]).background(if(tab==i)lime else Color.Transparent,shape).clickable{tab=i;error=""}.padding(vertical=11.dp),contentAlignment=Alignment.Center){Text(s,fontSize=13.sp,color=if(tab==i)ink else muted,fontWeight=FontWeight.Bold)}}
 }
 if(busy)LinearProgressIndicator(fill)
 if(error!="")Text(error,color=red,modifier=fill.padding(15.dp))
 key(tab,detail?.sig,lookupAddress){
 Column(Modifier.weight(1f).verticalScroll(rememberScrollState()).padding(horizontal=19.dp,vertical=22.dp),verticalArrangement=Arrangement.spacedBy(14.dp)){
 val r=detail
 if(r!=null)Report(r,saved,r.sig in flags){
 flags=if(r.sig in flags)flags-r.sig else flags+r.sig
 prefs.edit().putStringSet("flags",flags).apply()
 }
 else if(lookupAddress.isNotEmpty()){
 WalletResult(lookupAddress,if(demonstration)examples.firstOrNull{it.getString("a")==lookupAddress} else null,snapshots.getJSONObject("prices"),{show(samples.getValue(it),true)},if(wallet.isEmpty()&&!demonstration)({pending=it;lookupAddress="";tab=2}) else null)
 }
 else when(tab){
 0->WalletStart(address,examples,{address=it;error=""}){raw,sample->
 val a=cleanAddress(raw)
 if(a.valid(32)){
 error="";lookupAddress=a;demonstration=sample
 }else error=if(a.valid(64))"This is a signature. Use Transaction instead." else "Enter a Solana wallet address or account link."
 }
 1->{
 Title("Check a payment",30)
 Copy("Inspect a finalized transfer before you move funds.")
 Panel{
 PasteField(input,"Transaction  /  mainnet","Signature or Solscan link"){input=it}
 Action("Inspect transfer  →"){lookupInput()}
 }
 if(flags.isNotEmpty()){
 Tag("Flagged for review  /  "+flags.size,amber)
 flags.forEach{sig->Action(sig.short()+"   ·   View record",false){
 val existing=inbox.map{decode(it.getJSONObject("data"))}.find{it.sig==sig}
 if(existing!=null)show(existing,true) else {input=sig;lookupInput()}
 }}
 }
 Spacer(Modifier.height(3.dp))
 Tag("Try it!   /   Real transfers")
 Copy("Tap to replay a saved mainnet record. Copy the signature to verify it independently.")
 demos.forEach{a->
 val sample=samples.getValue(a.id)
 Example(a.title,a.hint,sample.sig,a.accent){show(sample,true)}
 }
 Copy("No transactions are signed or broadcast.")
 }
 2->{
 Title("Deposit inbox",30)
 if(wallet==""){
 Copy("Use a separate receiving wallet you already control to keep payments apart from spending funds. Never enter a seed phrase.")
 Panel{

 PasteField(pending,"Address","Solana address only"){pending=it}
 Row(verticalAlignment=Alignment.CenterVertically){Checkbox(online,{online=it});Copy("Also send single-transfer sender addresses to PublicAML for screening.")}
 Action("Start watching"){val x=pending.trim()
 if(!x.valid(32))error="Enter a valid Solana public address." else{
 prefs.edit().putString("wallet",x).putBoolean("online",online).apply()
 wallet=x;pending="";schedule(true)
 if(android.os.Build.VERSION.SDK_INT>=33)requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS),42)
 refresh()}}
 }
 }else{
 Panel{
 Tag("Watching  ·  "+if(prefs.getBoolean("online",false))"PublicAML + local" else "Local list")
 SelectionContainer{Title(wallet.short(),22)}
 Copy(last.ifBlank{"Waiting for first scan"})
 Action("Scan now"){refresh()}
 Action("Stop watching",false){confirm=true}
 }
 Tag("Needs review  /  "+inbox.size)
 if(inbox.isEmpty())Copy("No supported payments in the latest scan yet.")
 inbox.forEach{item->
 val rec=decode(item.getJSONObject("data"))
 Column(fill.background(slate,shape).clickable{show(rec,true)}.padding(16.dp)){
 Title(rec.legs.firstOrNull{it.destination==wallet}?.summary?:"Deposit",18)
 Copy((if(rec.sig in flags)"Flagged · " else "")+item.optString("status"),amber);Copy(time(rec.at))
 }}
 }
 Copy("Android schedules checks roughly every 15 minutes and may delay them. Uses public Solana RPC. Each pass checks the latest six signatures per address for the wallet and up to three accounts per stablecoin, processing up to six unseen transactions. SOL, USDC and USDT only. Busy wallets and routed payments can be missed.")
 Copy("The inbox is a review queue. It cannot lock, separate or move funds in your wallet.",amber)
 }
 else->{
 Title("How checks work")
 LegalLinks()
 Panel{Tag("01   /   Source");Copy("Solana mainnet RPC resolves the source and destination token accounts to their recorded owners. A fee payer is not necessarily a sender. Unknown owners stay unresolved.");Action("Solana RPC docs",false){open("https://solana.com/docs/rpc/http/gettransaction")}}
 Panel{Tag("02   /   Lists");Copy("Exact address matches only. Wallet checks also compare funded account addresses and token mints. The separate online mint button sends just the mint to PublicAML. A frozen account can have other causes. Three SOL addresses from the OFAC SDN list and supplemental comments, downloaded 14 Dec 2026. Static snapshot. No match does not certify funds. PublicAML has partial Solana coverage and may not have a record.");Action("View OFAC source",false){open("https://ofac.treasury.gov/sanctions-list-service")};Action("PublicAML documentation",false){open("https://publicaml.org/api/")}}
 Panel{Tag("03   /   Market data");Copy("Wallet reports price SOL, USDC and USDT using CoinGecko spot quotes. Transfers use historical USD observations. Estimates are market context only. No API key is stored in the app.");Action("Data provided by CoinGecko",false){open("https://www.coingecko.com/en/api")}}
 Copy("The watch address, flagged signatures and up to 25 recent records stay in local app storage. Clear individual flags in Transaction. RPC queries disclose public identifiers. CoinGecko gets the asset and time range. Only use the optional online check if you agree to send addresses to PublicAML.")
 }
 }
 Spacer(Modifier.height(18.dp))
 }
 }
 }
 }
 @Composable fun Report(r:Record,saved:Boolean,flagged:Boolean,toggle:()->Unit){
 val wallet=prefs.getString("wallet","").orEmpty()
 val list=remember{listed()}
 val legs=r.legs.sortedByDescending{it.source in list||it.fromAccount in list||it.destination in list||it.toAccount in list}
 val hits=legs.any{it.source in list||it.fromAccount in list}
 val touched=legs.any{it.destination in list||it.toAccount in list}
 val color=when{hits||touched->red;else->amber}
 val status=when{
 hits->"Listed sender"
 touched->"Listed recipient"
 legs.isEmpty()->"No transfer found"
 r.complex->"Review routing"
 legs.any{it.source.isBlank()||it.destination.isBlank()}->"Owner unknown"
 else->"No local match"
 }
 var online by remember{mutableStateOf(mapOf<String,String>())}
 var quotes by remember{mutableStateOf(mapOf<Int,String>())}
 var busy by remember{mutableStateOf(false)}
 val scope=rememberCoroutineScope()
 val addrs=legs.flatMap{listOf(it.source,it.destination)}.filter{it.valid(32)}.distinct().take(6)
 LaunchedEffect(r.sig){
 val snap=JSONObject(assets.open("quotes.json").bufferedReader().use{it.readText()})
 for((i,l) in legs.take(4).withIndex()){
 val q=withContext(Dispatchers.IO){runCatching{quote(r,l,snap)}.getOrDefault("Historical price unavailable")}
 quotes=quotes+(i to q)
 }}
 Tag(if(saved)"Saved mainnet record" else "Finalized  /  mainnet")
 Panel(if(hits||touched)Color(0xff381f20) else Color(0xff30281a)){
 Tag("Local list  ·  14 Dec 2026",color)
 Title(status,29,color)
 Copy(when{
 hits||touched->"Exact address match. Pause and review before moving funds. This reflects a later list snapshot and does not establish wrongdoing at the time."
 legs.isEmpty()->if(r.freeze)"This instruction freezes a token account. It does not send a payment." else "No supported transfer instruction. Other balance changes may exist."
 r.complex->"Multiple legs or program calls. Pool accounts and intermediaries may appear instead of the original payer."
 else->"Origin is unverified. Absence from the three-address snapshot does not establish safety."
 },white)
 }
 Copy(time(r.at)+"  ·  Solana mainnet")
 Action(if(flagged)"Remove local flag" else "Flag for review",false){toggle()}
 if(flagged) Copy("Flagged in Transaction. Only a local reminder — your funds remain movable.",amber)
 if(addrs.isNotEmpty()){
 Panel{
 Tag("Additional screening")
 Copy("Checks up to six owner addresses with PublicAML. A missing record means unknown.")
 Action(if(busy)"Checking…" else "Check owners online"){if(!busy)scope.launch{
 busy=true
 for(a in addrs){online=online+(a to withContext(Dispatchers.IO){runCatching{screen(a)}.getOrDefault("Unavailable · retry")})}
 busy=false
 }}
 online.forEach{(a,v)->Copy(a.short()+"  "+v,if(v.startsWith("Listed")||v.startsWith("CRITICAL")||v.startsWith("HIGH"))red else amber)}
 }}
 legs.forEachIndexed{i,l->
 Panel{
 Tag(if(l.destination==wallet&&wallet.isNotBlank())"Watched receipt" else "Transfer "+(i+1),muted)
 Title(l.summary,24)
 Copy(quotes[i]?:if(i<4)"Checking CoinGecko…" else "No valuation",lime)
 if(quotes[i]!=null)Attribution()
 for((role,address,acct) in listOf(Triple("From",l.source,l.fromAccount),Triple("To",l.destination,l.toAccount))){
 HorizontalDivider(color=Color(0xff354044))
 val flag=address in list||acct in list
 Tag(role+(if(flag)"  /  OFAC match" else "  /  owner"),if(flag)red else muted)
 SelectionContainer{Copy(address.ifBlank{"Owner unavailable"},white)}
 if(acct!=address)SelectionContainer{Copy("Token account  "+acct.short())}
 }
 if(l.mint!=SOL)SelectionContainer{Copy("Mint  "+l.mint)}
 }}
 Panel{Row(verticalAlignment=Alignment.CenterVertically){Tag("Signature");Spacer(Modifier.weight(1f));CopyID(r.sig)};SelectionContainer{Copy(r.sig)};Action("Verify on Solscan  ↗",false){open("https://solscan.io/tx/"+r.sig)}
 Action("Share evidence",false){
 val text=buildString{
 appendLine("Quarantine · Solana · "+time(r.at));appendLine("Local OFAC snapshot 2026-12-14 · "+status)
 legs.forEachIndexed{i,l->appendLine(l.summary+" · "+l.source.ifBlank{"unknown"}+" → "+l.destination.ifBlank{"unknown"});appendLine("Asset "+l.mint);quotes[i]?.let{appendLine("CoinGecko "+it)}}
 online.forEach{(a,v)->appendLine("PublicAML $a · $v")}
 appendLine("Incomplete screening. No determination of legality or safety.")
 appendLine("https://solscan.io/tx/"+r.sig)}
 startActivity(Intent.createChooser(Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT,text),"Share public record"))
 }}
 Copy("Data by CoinGecko. Estimates exclude fees. This app does not freeze funds.")
 }
}
