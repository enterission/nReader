package no.mangareader.app

import org.junit.Assert.*
import org.junit.Test
import java.net.InetAddress

class MediaAddressPolicyTest {
    private fun address(vararg octets:Int)=InetAddress.getByAddress(octets.map{it.toByte()}.toByteArray())
    @Test fun rejectsLocalAndSpecialUseV4(){
        for(ip in listOf(address(127,0,0,1),address(10,1,2,3),address(172,16,0,1),address(192,168,0,1),
            address(169,254,169,254),address(100,64,0,1),address(0,0,0,0),address(192,0,2,1),
            address(198,18,0,1),address(224,0,0,1),address(255,255,255,255))) assertFalse(ip.hostAddress,MediaAddressPolicy.permitted(ip))
    }
    @Test fun acceptsPublicV4(){assertTrue(MediaAddressPolicy.permitted(address(8,8,8,8)))}
    @Test fun rejectsLocalAndMappedV6(){
        val ula=address(0xfc,0,0,0,0,0,0,0,0,0,0,0,0,0,0,1)
        val loopback=address(0,0,0,0,0,0,0,0,0,0,0,0,0,0,0,1)
        val mapped=address(0,0,0,0,0,0,0,0,0,0,255,255,192,168,0,1)
        val nat64Local=address(0,0x64,0xff,0x9b,0,0,0,0,0,0,0,0,192,168,0,1)
        listOf(ula,loopback,mapped,nat64Local).forEach{assertFalse(it.hostAddress,MediaAddressPolicy.permitted(it))}
        val global=address(0x20,1,0x48,0x60,0,0,0,0,0,0,0,0,0,0,0x88,0x88)
        assertTrue(MediaAddressPolicy.permitted(global))
    }
}
