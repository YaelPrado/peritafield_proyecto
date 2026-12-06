package com.personal.peritafield.core.fakes

import com.personal.peritafield.core.common.IdGenerator

/** Ids predecibles: id-1, id-2, ... Para el reloj usa java.time.Clock.fixed(...). */
class FakeIdGenerator(private val prefix: String = "id") : IdGenerator {
    private var counter = 0
    override fun newId(): String = "$prefix-${++counter}"
}
