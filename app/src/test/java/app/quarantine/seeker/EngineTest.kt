package app.quarantine.seeker
import org.junit.Assert.*
import org.junit.Test
import org.json.JSONObject
import java.io.File
class EngineTest{
 fun raw(n:String)=File("src/main/assets/$n").readText()
 fun record(id:String)=decode(JSONObject(raw("$id.json")))
 val listed=raw("sdn.txt").lines()
 @Test fun sender(){
 val r=record("47jWYy");val l=r.legs.single()
 assertTrue(r.sig.valid(64));assertTrue(l.source.valid(32));assertTrue(l.source in listed)
 assertFalse(l.destination in listed);assertEquals("82030 USDT",l.summary)
 assertTrue(quote(r,l,JSONObject(raw("quotes.json"))).contains("82,069.06"))
 }
 @Test fun recipient(){
 val t=record("vsV5Z6").legs.first{it.mint==USDT}
 assertEquals("10 USDT",t.summary);assertTrue(t.destination in listed);assertFalse(t.source in listed)
 }
 @Test fun unsupported(){
 assertTrue(record("2UrbGS").freeze);assertTrue(record("2UrbGS").legs.isEmpty())
 assertEquals("",record("5nsKwj").legs.single().source)
 assertFalse("this is a seed phrase".valid(32))
 }
 @Test fun normal(){
 val t=record("5pbAqp").legs.single()
 assertEquals("0.182786 USDC",t.summary);assertTrue(t.source.valid(32));assertFalse(t.source in listed)
 }
}
