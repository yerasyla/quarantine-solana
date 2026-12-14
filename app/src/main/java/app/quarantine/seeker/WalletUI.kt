package app.quarantine.seeker
import androidx.compose.foundation.shape.RoundedCornerShape
import android.content.*
import android.widget.Toast
import androidx.compose.runtime.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.text.font.FontWeight
import kotlinx.coroutines.*
import org.json.JSONObject

fun Context.clip(value:String){
 getSystemService(ClipboardManager::class.java).setPrimaryClip(ClipData.newPlainText("Solana public identifier",value))
 if(android.os.Build.VERSION.SDK_INT<33)Toast.makeText(this,"Copied",Toast.LENGTH_SHORT).show()
}
@Composable fun CopyID(value:String){
 val ctx=LocalContext.current
 TextButton(onClick={ctx.clip(value)},contentPadding=PaddingValues(horizontal=9.dp)){Text("Copy",color=lime,fontSize=14.sp)}
}
@Composable fun Example(title:String,sub:String,value:String,color:Color,click:()->Unit){
 Row(fill.background(slate,shape).clickable(onClick=click).padding(start=16.dp,end=7.dp,top=12.dp,bottom=12.dp),verticalAlignment=Alignment.CenterVertically){
 Column(Modifier.weight(1f),verticalArrangement=Arrangement.spacedBy(3.dp)){
 Title(title,18);Copy(sub,color);Text(value.short(),color=muted,fontFamily=androidx.compose.ui.text.font.FontFamily.Monospace,fontSize=12.sp)}
 CopyID(value)
 }}
@Composable fun PasteField(value:String,label:String,hint:String,change:(String)->Unit){
 val ctx=LocalContext.current
 Row(fill,verticalAlignment=Alignment.CenterVertically){
 Tag(label)
 Spacer(Modifier.weight(1f))
 TextButton(onClick={
 if(value.isNotEmpty())change("") else {
 val text=ctx.getSystemService(ClipboardManager::class.java).primaryClip?.getItemAt(0)?.text?.toString()?.trim()
 if(text.isNullOrEmpty()||text.length>350||text.any{it.isWhitespace()})Toast.makeText(ctx,"Copy a public address or signature first",Toast.LENGTH_SHORT).show() else change(text)
 }
 },contentPadding=PaddingValues(0.dp),modifier=Modifier.height(30.dp)){Text(if(value.isEmpty())"Paste" else "Clear",color=lime)}
 }
 Field(value,hint){change(it.take(350))}
}
val walletTitles=listOf("Direct list match","Linked, not directly listed","An outgoing payment")
val walletHints=listOf("Listed owner · frozen stablecoins","Incoming exposure · frozen balances","Paid a now-listed address")
@Composable fun WalletStart(raw:String,examples:List<JSONObject>,change:(String)->Unit,go:(String,Boolean)->Unit){
 Title("Check a wallet",31)
 Copy("Look up your own address or check a sender before accepting a payment.")
 Panel{
 PasteField(raw,"Public address","Wallet address or Solscan link",change)
 Action("Screen wallet  →"){go(raw,false)}
 VerifyMine {change(it)}
 Copy("Shares the address with Solana RPC and PublicAML. No wallet connection needed.")
 }
 Tag("Try it!   /   Real wallets")
 Copy("Tap an example for a saved report, or copy its address for a live check.")
 examples.forEachIndexed{i,w->
 val a=w.getString("a")
 Example(walletTitles[i],walletHints[i],a,listOf(red,amber,muted)[i]){go(a,true)}
 }
 Copy("Only paste public addresses. Never send funds to example wallets.")
}
@Composable fun MainActivity.WalletResult(a:String,w:JSONObject?,p:JSONObject,tx:(String)->Unit,watch:((String)->Unit)?){
 val list=remember{listed()}
 var cached by remember{mutableStateOf(w!=null)}
 var refresh by remember{mutableIntStateOf(0)}
 var signal by remember{mutableStateOf(w?.let(::parseSignal))}
 var inv by remember{mutableStateOf(w?.let{sampleInventory(it,p)})}
 var pending by remember{mutableStateOf(!cached)}
 var failed by remember{mutableStateOf(false)}
 var page by remember{mutableIntStateOf(8)}
 var filter by remember{mutableStateOf("")}
 LaunchedEffect(refresh){
 if(!cached){
 pending=true;failed=false;signal=null;inv=null
 launch{
 val r=withContext(Dispatchers.IO){runCatching{fetchSignal(a)}}
 signal=r.getOrNull();failed=r.isFailure;pending=false
 }
 inv=inventory(a)
 }}
 val sig=signal
 val direct=a in list||sig?.designation!=null
 val flagged=sig?.level in listOf("CRITICAL","HIGH","SEVERE")||sig?.indirect==true||sig?.outbound==true
 Row(fill,verticalAlignment=Alignment.CenterVertically){
 Column(Modifier.weight(1f)){Tag(if(cached)"Example  /  14 Dec 2026" else "Live lookup  /  mainnet");Title(a.short(),23)}
 CopyID(a)}
 Row(fill, horizontalArrangement=Arrangement.spacedBy(6.dp)){
 val x=inv
 val summary=listOf(
 "Address" to when{direct->"Match";pending->"…";failed||sig==null->"Limited";else->"No hit"},
 "Risk signal" to if(pending)"…" else sig?.level?:"Unknown",
 "Frozen" to if(x==null)"…" else x.frozen.size.toString()+if(x.missing.isEmpty())"" else "+"
 )
 summary.forEachIndexed{i,pair->
 Column(Modifier.weight(1f).background(slate,RoundedCornerShape(12.dp)).padding(11.dp)){
 Text(pair.first,color=muted,fontSize=12.sp)
 Title(pair.second,16,when{i==0&&direct->red;i==1&&(flagged||direct)||i==2&&x?.frozen?.isNotEmpty()==true->amber;else->white})
 }
 }
 }
 Panel(if(direct)Color(0xff381f20) else slate){
 Tag("01   Direct address check",if(direct)red else muted)
 Title(when{direct->"List match";pending->"Checking address…";else->"No local match"},26,if(direct)red else white)
 Copy(if(a in list)"Exact OFAC address match · 14 Dec 2026" else "No match in the three SOL entries in our OFAC snapshot.")
 if(sig?.designation!=null)Copy("PublicAML · "+sig.designation,red)
 else if(!pending)Copy(when{failed->"PublicAML unavailable. Coverage is incomplete.";sig==null->"PublicAML has no record. Risk unknown.";else->"PublicAML returned no direct sanctions designation."},if(failed||sig==null)amber else muted)
 Copy("Only the address is checked. A missing match cannot certify funds.")
 if(a in list)TextButton({open("https://ofac.treasury.gov/sanctions-list-service")}){Text("Check OFAC source ↗",color=lime)}
 }
 Panel{
 Tag("02   Exposure  /  PublicAML",if(flagged)amber else muted)
 if(pending)LinearProgressIndicator(fill)
 else if(sig==null)Copy("Exposure unknown. Retry the live check.",amber)
 else {
 Title(sig.level?.let{"$it risk signal"}?:"Unscored",21,if(flagged||direct)amber else white)
 if(sig.indirect)Copy("Inbound exposure reported. A connection to a listed wallet does not put this wallet on the list.",amber)
 if(sig.outbound)Copy("An outbound link was reported separately from the inbound score.",amber)
 if(!sig.indirect&&!sig.outbound)Copy(if(direct)"The direct listing is a reason to review this wallet." else "No separate transfer signal returned in these fields.")
 Copy("Coverage · "+sig.scope.ifBlank{"unspecified"}+". This is not a full audit of the wallet’s history.")
 }
 if(cached){
 val first=a.startsWith("42RLP")
 val sent=a.startsWith("FPN77")
 Copy(if(sent)"In 2021 this wallet sent 10 USDT to a now-listed address." else "In 2021 this wallet "+(if(first)"sent" else "received")+" 82,030 USDT. The transfer predates the designation.",white)
 Action("See the transfer  →",false){tx(if(sent)"vsV5Z6" else "47jWYy")}
 }}
 if(!pending&&inv!=null){
 Action(if(cached)"Check live  →" else "Refresh live report",false){cached=false;refresh++}
 if(cached)Copy("A live check sends this address to Solana RPC and PublicAML.")
 }
 val x=inv
 Panel{
 Tag("03   Holdings  /  Solana")
 if(x==null){Copy("Reading SOL, SPL and Token-2022 accounts…");LinearProgressIndicator(fill)}
 else{
 val matched=x.funded.filter{it.mint!=SOL&&it.match(list)}
 val partial=x.missing.isNotEmpty()
 if(partial)Copy("Incomplete scan · unavailable: "+x.missing.joinToString(),amber)
 Title(if(x.frozen.isEmpty()&&partial)"Freeze check incomplete" else "${x.frozen.size} frozen "+if(x.frozen.size==1)"balance" else "balances",23,if(x.frozen.isNotEmpty())amber else white)
 Copy("Checked ${x.funded.count{it.mint!=SOL}} nonzero token accounts. ${matched.size} direct mint or token-account matches in the local list.",if(matched.isEmpty())muted else red)
 Copy("A freeze restricts a token account. It doesn’t prove the token or holder is sanctioned. We cannot trace individual units.")
 HorizontalDivider(color=Color(0xff364044))
 Attribution()
 Title(x.value(x.priced)?.let{"$it priced"}?:"No priced balances",22)
 Copy("${x.priced.size} of ${x.funded.size} balances valued"+(if(cached)" at snapshot prices." else " at current quotes.")+" Other assets are excluded.")
 x.value(x.frozen)?.let{Copy("$it in priced frozen balances",amber)}
 }}
 if(x!=null&&x.funded.isNotEmpty()){
 val positions=remember(x){x.funded.sortedBy{when{it.match(list)->0;it.frozen->1;it.mint in symbols->2;else->3}}}
 Tag("Balances  /  flagged first")
 if(positions.size>8)Field(filter,"Search by mint or token account"){filter=it.trim();page=8}
 val visible=positions.filter{it.mint.contains(filter)||it.key.contains(filter)||it.symbol.contains(filter,true)}
 visible.take(page).forEach{l->key(l.key){Panel{
 Row(fill,verticalAlignment=Alignment.CenterVertically){Column(Modifier.weight(1f)){
 Title(l.symbol,18)
 Copy(l.amount+" units"+(x.value(listOf(l))?.let{" · $it"}?:""))
 };if(l.mint!=SOL)CopyID(l.mint)}
 if(l.frozen)Tag("Frozen account",amber)
 if(l.mint!=SOL){
 if(l.match(list))Tag(if(l.mint in list)"Listed mint" else "Listed token account",red)
 SelectionContainer{Copy("Mint  "+l.mint)}
 MintCheck(l.mint)
 TextButton({open("https://solscan.io/account/"+l.key)}){Text("Verify account ↗",color=lime)}
 }
 }}}
 if(visible.size>page)Action("Show more balances",false){page+=12}
 if(visible.isEmpty())Copy("No matching funded accounts.")
 }
 if(watch!=null)Action("Set up watch for this address",false){watch(a)}
 Action("View wallet on Solscan ↗",false){open("https://solscan.io/account/"+a)}
}

@Composable fun MintCheck(mint:String){
 val scope=rememberCoroutineScope()
 var checking by remember{mutableStateOf(false)}
 var result by remember{mutableStateOf<String?>(null)}
 TextButton(enabled=!checking,onClick={
 checking=true
 scope.launch{
 val response=withContext(Dispatchers.IO){runCatching{fetchSignal(mint)}}
 val designation=response.getOrNull()?.designation
 result=when{
 response.isFailure->"Unavailable · retry later."
 designation!=null->"Designation reported for mint address · $designation. Verify with the original list."
 response.getOrNull()==null->"Unknown · no PublicAML record for the mint address."
 else->"No direct designation returned for this mint address. Issuer and token history are unverified."
 }
 checking=false
 }
 }){Text(if(checking)"Checking mint…" else "Check mint with PublicAML",color=lime)}
 result?.let{Copy(it,amber)}
}

@Composable fun Attribution(){
 val ctx=LocalContext.current
 Text("Data provided by CoinGecko ↗",color=lime,fontSize=13.sp,
 modifier=Modifier.clickable{ctx.startActivity(Intent(Intent.ACTION_VIEW,android.net.Uri.parse("https://www.coingecko.com/en/api")))}.padding(vertical=4.dp))
}
