package io.github.nk00657.expandedmekanism.registry

import io.github.nk00657.expandedmekanism.ExpandedMekanism
// ADDED: 不安定ガス属性付与のためUnstableGasAttributeとMekanism標準ガスをインポート
import io.github.nk00657.expandedmekanism.common.chemical.UnstableGasAttribute
import io.github.nk00657.expandedmekanism.dategen.Translation
import mekanism.api.chemical.gas.Gas
import mekanism.api.chemical.gas.attribute.GasAttributes
import mekanism.api.math.FloatingLong
import mekanism.common.registration.impl.GasDeferredRegister
import mekanism.common.registration.impl.GasRegistryObject
import mekanism.common.registries.MekanismGases
import net.minecraftforge.eventbus.api.IEventBus
import java.util.function.Supplier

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

    // ADDED: V2チタン精錬の最初の不安定中間体（四塩化チタン：淡黄色 0xFFF4B8）
    // 0.002: タンク満タン時 0.2%/tick 減衰（10,000mB満タンで20mB/t、パイプ直結相当の低貯蔵率では実質0）
    // 2.5: 分解 1mB あたりに発生する廃熱量(J)
    // 0.25: 減衰量4mBに対して平均1mBの塩化水素ガスを微量副生する係数
    @Translation(ja = "四塩化チタン", en = "Titanium Tetrachloride")
    val TITANIUM_TETRACHLORIDE: GasRegistryObject<Gas> = GASES.register(
        "titanium_tetrachloride",
        0xFFF4B8,
        UnstableGasAttribute(
            baseDecayRate = 0.002,
            byproductGas = Supplier { MekanismGases.HYDROGEN_CHLORIDE.get() },
            heatPerDecay = 2.5,
            byproductRatio = 0.25
        )
    )

    // ADDED: 塩化反応炉で生成される粗四塩化チタンガス（不安定ガス・不純物を含み減衰率が高い）
    // 0xE2D07A: 不純物を含む黄褐色のティント
    // 0.003: タンク満タン時 0.3%/tick 減衰、2.5: 分解1mBあたり廃熱(J)、0.30: 塩化水素副生比率
    @Translation(ja = "粗四塩化チタンガス", en = "Crude Titanium Tetrachloride")
    val CRUDE_TITANIUM_TETRACHLORIDE: GasRegistryObject<Gas> = GASES.register(
        "crude_titanium_tetrachloride",
        0xE2D07A,
        UnstableGasAttribute(
            baseDecayRate = 0.003,
            byproductGas = Supplier { MekanismGases.HYDROGEN_CHLORIDE.get() },
            heatPerDecay = 2.5,
            byproductRatio = 0.30
        )
    )

    // ADDED: 蒸留精製後の精製四塩化チタンガス（不安定ガス・粗製より減衰率が低い）
    // 0xFAF0B0: 高純度四塩化チタンの淡黄色ティント
    // 0.0012: タンク満タン時 0.12%/tick 減衰（粗製より安定）、1.5: 分解1mBあたり廃熱(J)、0.20: 塩化水素副生比率
    @Translation(ja = "精製四塩化チタンガス", en = "Purified Titanium Tetrachloride")
    val PURIFIED_TITANIUM_TETRACHLORIDE: GasRegistryObject<Gas> = GASES.register(
        "purified_titanium_tetrachloride",
        0xFAF0B0,
        UnstableGasAttribute(
            baseDecayRate = 0.0012,
            byproductGas = Supplier { MekanismGases.HYDROGEN_CHLORIDE.get() },
            heatPerDecay = 1.5,
            byproductRatio = 0.20
        )
    )

    // ADDED: 塩化反応炉での炭素還元塩化工程から副生する一酸化炭素ガス
    // 0x9CA6B0: 淡灰色のティント
    @Translation(ja = "一酸化炭素", en = "Carbon Monoxide")
    val CARBON_MONOXIDE: GasRegistryObject<Gas> = GASES.register("carbon_monoxide", 0x9CA6B0)

    fun register(bus: IEventBus) {
        GASES.register(bus)
    }

}