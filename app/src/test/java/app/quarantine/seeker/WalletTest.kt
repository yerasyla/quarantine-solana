package app.quarantine.seeker
import org.junit.Test
import org.junit.Assert.*
import java.io.File
import org.json.JSONObject

class WalletTest {
 val snapshot=JSONObject(File("src/main/assets/wallets.json").readText())
 val demo=snapshot.getJSONArray("ws").objects()
 val local=File("src/main/assets/sdn.txt").readLines().toSet()
 fun inv(i:Int)=sampleInventory(demo[i],snapshot.getJSONObject("prices"))
 @Test fun direct(){
 assertTrue(demo[0].getString("a") in local)
 assertNotNull(parseSignal(demo[0]).designation)
 assertEquals(2,inv(0).frozen.size)
 assertEquals("$0.02",inv(0).value(inv(0).frozen))
 }
 @Test fun exposure(){
 val s=parseSignal(demo[1])
 assertFalse(demo[1].getString("a") in local)
 assertTrue(s.indirect);assertNull(s.designation)
 assertEquals(6,inv(1).frozen.size)
 assertFalse(inv(1).funded.any{it.match(local)})
 }
 @Test fun outgoing(){
 val s=parseSignal(demo[2])
 assertTrue(s.outbound);assertFalse(s.indirect);assertNull(s.designation)
 assertTrue(inv(2).frozen.isEmpty())
 }
 @Test fun emptyCheck(){
 assertNull(parseSignal(JSONObject()).level)
 assertTrue(priceMap(JSONObject()).isEmpty())
 assertNull(Inventory(emptyList(),listOf("SOL"),emptyMap()).value(emptyList()))
 }
 @Test fun url(){
 for(w in demo){
 val a=w.getString("a")
 assertTrue(a.valid(32))
 assertEquals(a,cleanAddress(" https://solscan.io/account/$a?cluster=mainnet "))
 }
 }
}
