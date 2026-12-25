package dev.rafaelhofstatter.passatempos

import com.mojang.serialization.JsonOps
import dev.rafaelhofstatter.passatempos.FarmRegistry.Action.*
import dev.rafaelhofstatter.passatempos.FarmRegistry.Person
import java.util.UUID
import org.junit.jupiter.api.Assertions.*
import org.junit.jupiter.api.Test

class FarmRegistryTest {
    private val founder = Person(UUID.randomUUID(), "Lua")
    private val other = Person(UUID.randomUUID(), "Sol")
    private val guest = Person(UUID.randomUUID(), "Mel")
    private val data = FarmRegistry(emptyList())
    private val id get() = data.current(founder.id()).id()

    private fun create() {
        assertEquals("", data.apply(founder, CREATE, null, null, " Girassol ", 2))
    }
    private fun join() {
        create()
        assertEquals("", data.apply(founder, INVITE, id, guest, "", 0))
        assertEquals("", data.apply(guest, ACCEPT, id, null, "", 0))
    }

    @Test fun invitationIsRequiredAndMembershipIsExclusive() {
        create()
        assertEquals("expired", data.apply(guest, ACCEPT, id, null, "", 0))
        assertEquals("taken", data.apply(other, CREATE, null, null, "girassol", 0))
        assertEquals("", data.apply(other, CREATE, null, null, "Aurora", 0))
        val second = data.current(other.id()).id()
        assertEquals("", data.apply(other, INVITE, second, guest, "", 0))
        assertEquals("", data.apply(founder, INVITE, id, guest, "", 0))
        assertEquals("", data.apply(guest, ACCEPT, id, null, "", 0))
        assertTrue(data.invitations(guest.id()).isEmpty())
        assertEquals("expired", data.apply(guest, ACCEPT, second, null, "", 0))
        assertEquals("joined", data.apply(guest, CREATE, null, null, "Terra", 0))
        assertEquals("", data.apply(guest, LEAVE, id, null, "", 0))
        assertNull(data.current(guest.id()))
        assertEquals("", data.apply(guest, CREATE, null, null, "Terra", 0))
    }

    @Test fun onlyFounderCanManageAndTransfer() {
        join()
        for (action in listOf(EDIT,INVITE,REMOVE,REVOKE,TRANSFER,CLOSE))
            assertEquals("denied", data.apply(guest, action, id, other, "Campo", 1))
        assertEquals("occupied", data.apply(founder,CLOSE,id,null,"",0))
        assertEquals("", data.apply(founder,TRANSFER,id,guest,"",0))
        assertEquals("denied", data.apply(founder,EDIT,id,null,"Campo",1))
        assertEquals("", data.apply(guest,EDIT,id,null,"Campo",1))
        val farmId = id
        assertEquals("", data.apply(guest,REMOVE,farmId,founder,"",0))
        assertNull(data.current(founder.id()))
        assertEquals("", data.apply(guest,CLOSE,farmId,null,"",0))
        assertNull(data.current(guest.id()))
    }

    @Test fun recordsAndPendingInvitesSurviveReload() {
        join()
        assertEquals("", data.apply(founder,INVITE,id,other,"",0))
        val json = FarmRegistry.CODEC.encodeStart(JsonOps.INSTANCE,data).orThrow
        val restored = FarmRegistry.CODEC.parse(JsonOps.INSTANCE,json).orThrow
        assertEquals(data.current(founder.id()), restored.current(guest.id()))
        assertEquals(id, restored.invitations(other.id()).single().id())
        assertEquals("", restored.apply(founder,REVOKE,id,other,"",0))
        assertEquals("expired", restored.apply(other,ACCEPT,id,null,"",0))
        assertEquals("", restored.apply(founder,INVITE,id,other,"",0))
        assertEquals("", restored.apply(other,DECLINE,id,null,"",0))
        assertTrue(restored.invitations(other.id()).isEmpty())
    }

    @Test fun invalidIdentityIsRejected() {
        for (name in listOf("  ", "§aFarm", "a\nb", "x".repeat(25)))
            assertEquals("invalid",data.apply(founder,CREATE,null,null,name,0))
        assertEquals("invalid",data.apply(founder,CREATE,null,null,"Test",6))
    }
}
