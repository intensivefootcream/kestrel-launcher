package app.kestrel
import org.junit.*
import org.junit.Assert.*
class ToolsTest {
    @Test fun maths(){
        assertEquals("599.4",Expression("12 x 49,95").result())
        assertEquals("14",Expression("2*(3+4)").result())
        assertEquals("0.3",Expression("0.1+0.2").result())
        assertNull(Expression("1/0").result())
        assertNull(Expression("1+2oops").result())
        assertNull(Expression("(".repeat(300)).result())
    }
    @Test fun urls(){
        assertEquals("https://a.com/?id=3#p",cleaned("https://a.com/?utm_test=1&id=3&fbclid=z#p"))
        assertEquals("https://a.com",cleaned("https://a.com?gclid=z"))
        assertEquals("https://a.com#p?x",cleaned("https://a.com#p?x"))
    }
    @Test fun exchange(){
        val fixture="<Cube time='2026-06-12'><Cube currency='DKK' rate='7.46'/></Cube>"
        assertEquals("746.00 DKK",price("100 EUR to DKK",fixture)?.first)
        assertEquals("100.00 EUR",price("746 dkk in eur",fixture)?.first)
        assertNull(price("1 USD to XYZ",fixture))
    }
    @Test fun ranking(){assertTrue(score("calc","Calculator")<score("calc","My Calculator"))}
}
