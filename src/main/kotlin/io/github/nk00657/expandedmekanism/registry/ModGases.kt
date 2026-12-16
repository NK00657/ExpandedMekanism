package io.github.nk00657.expandedmekanism.registry

import io.github.nk00657.expandedmekanism.ExpandedMekanism
import io.github.nk00657.expandedmekanism.dategen.Translation
import mekanism.api.chemical.gas.Gas
import mekanism.api.chemical.gas.attribute.GasAttributes
import mekanism.api.math.FloatingLong
import mekanism.common.registration.impl.GasDeferredRegister
import mekanism.common.registration.impl.GasRegistryObject
import net.minecraftforge.eventbus.api.IEventBus

object ModGases {
    val GASES: GasDeferredRegister = GasDeferredRegister(ExpandedMekanism.MOD_ID)

    inline val Number.floatingLong: FloatingLong
        get() = FloatingLong.create(this.toDouble())

    @Translation(ja = "LPG", en = "LPG")
    val LPG: GasRegistryObject<Gas> = GASES.register("lpg", 0xABABAB, GasAttributes.Fuel(80, 8000.floatingLong))

    @Translation(ja = "ガソリン", en = "Gasoline")
    val GASOLINE: GasRegistryObject<Gas> =
        GASES.register("gasoline", 0xF0E050, GasAttributes.Fuel(5, 100000.floatingLong))

    @Translation(ja = "メタン", en = "Methane")
    val METHANE: GasRegistryObject<Gas> =
        GASES.register("methane", 0xD8E8F0, GasAttributes.Fuel(20, 12000.floatingLong))

    @Translation(ja = "エタン")
    val ETHANE: GasRegistryObject<Gas> = GASES.register("ethane", 0xB8D4E8, GasAttributes.Fuel(25, 22500.floatingLong))

    @Translation(ja = "プロパン")
    val PROPANE: GasRegistryObject<Gas> =
        GASES.register("propane", 0xE8D8A8, GasAttributes.Fuel(30, 36000.floatingLong))

    @Translation(ja = "ブタン")
    val BUTANE: GasRegistryObject<Gas> = GASES.register("butane", 0xE0B070, GasAttributes.Fuel(40, 64000.floatingLong))

    // ADDED: V2減圧・空気輸送システム基盤用の空気ガス（燃料属性などは付与せず汎用レシピにも混ぜない）
    @Translation(ja = "空気", en = "Air")
    val AIR: GasRegistryObject<Gas> = GASES.register("air", 0xCCE8FF)

    fun register(bus: IEventBus) {
        GASES.register(bus)
    }

}