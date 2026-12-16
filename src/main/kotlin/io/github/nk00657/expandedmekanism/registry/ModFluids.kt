package io.github.nk00657.expandedmekanism.registry

import io.github.nk00657.expandedmekanism.ExpandedMekanism
import io.github.nk00657.expandedmekanism.dategen.Translation
import mekanism.common.registration.impl.FluidDeferredRegister
import net.minecraft.sounds.SoundEvents
import net.minecraftforge.common.SoundActions
import net.minecraftforge.eventbus.api.IEventBus

object ModFluids {
    val FLUIDS: FluidDeferredRegister = FluidDeferredRegister(ExpandedMekanism.MOD_ID)

    @Translation(ja = "原油", en = "Crude Oil")
    val CRUDE_OIL = FLUIDS.register(
        "crude_oil",
        { properties ->
            properties
                .density(800)
                .viscosity(1000)
                .sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL)
                .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY)
        },
        { renderProperties ->
            renderProperties.tint(0xFF1E1E1E.toInt())
        }
    )

    @Translation(ja = "アスファルト", en = "Asphalt")
    val ASPHALT = FLUIDS.register(
        "asphalt",
        { properties ->
            properties
                .density(1200)
                .viscosity(1500)
                .sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL)
                .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY)
        },
        { renderProperties ->
            renderProperties.tint(0xFF2B2B2B.toInt())
        }
    )

    @Translation(ja = "重油", en = "Heavy Oil")
    val HEAVY_OIL = FLUIDS.register(
        "heavy_oil",
        { properties ->
            properties
                .density(900)
                .viscosity(1200)
                .sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL)
                .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY)
        },
        { renderProperties ->
            renderProperties.tint(0xFF3A3226.toInt())
        }
    )

    val LIGHT_OIL = FLUIDS.register(
        "light_oil",
        { properties ->
            properties
                .density(700)
                .viscosity(800)
                .sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL)
                .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY)
        },
        { renderProperties ->
            renderProperties.tint(0xFFE0C759.toInt())
        }
    )

    val NAPHTHA = FLUIDS.register(
        "naphtha",
        { properties ->
            properties
                .density(600)
                .viscosity(700)
                .sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL)
                .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY)
        },
        { renderProperties ->
            renderProperties.tint(0xFFD4D8B8.toInt())
        }
    )

    val KEROSENE = FLUIDS.register(
        "kerosene",
        { properties ->
            properties
                .density(650)
                .viscosity(750)
                .sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL)
                .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY)
        },
        { renderProperties ->
            renderProperties.tint(0xFFC7E2E8.toInt())
        }
    )

    val GASOLINE = FLUIDS.register(
        "gasoline",
        { properties ->
            properties
                .density(550)
                .viscosity(600)
                .sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL)
                .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY)
        },
        { renderProperties ->
            renderProperties.tint(0xFFF0E050.toInt())
        }
    )

    // ADDED: チタン精錬（クロール法）で使用する四塩化チタン流体（淡黄色）を登録
    @Translation(ja = "四塩化チタン", en = "Titanium Tetrachloride")
    val TITANIUM_TETRACHLORIDE = FLUIDS.register(
        "titanium_tetrachloride",
        { properties ->
            properties
                // 1730: 四塩化チタン(TiCl4)の実測密度約1.73g/cm3に対応、1000: 水と同等の標準粘度
                .density(1730)
                .viscosity(1000)
                .sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL)
                .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY)
        },
        { renderProperties ->
            // 0xFFF5E6A0: 四塩化チタンの淡黄色（ARGB形式）
            renderProperties.tint(0xFFF5E6A0.toInt())
        }
    )

    // ADDED: 粗四塩化チタンガスの凝縮液（蒸留塔への供給流体）
    @Translation(ja = "液体粗四塩化チタン", en = "Liquid Crude Titanium Tetrachloride")
    val LIQUID_CRUDE_TITANIUM_TETRACHLORIDE = FLUIDS.register(
        "liquid_crude_titanium_tetrachloride",
        { properties ->
            properties
                // 1750: 不純物を含む粗TiCl4の密度、1050: やや粘性の高い液体設定
                .density(1750)
                .viscosity(1050)
                .sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL)
                .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY)
        },
        { renderProperties ->
            // 0xFFE2D07A: 粗四塩化チタンの黄褐色ティント（ARGB形式）
            renderProperties.tint(0xFFE2D07A.toInt())
        }
    )

    // ADDED: 蒸留塔による精製後の液体精製四塩化チタン
    @Translation(ja = "液体精製四塩化チタン", en = "Liquid Purified Titanium Tetrachloride")
    val LIQUID_PURIFIED_TITANIUM_TETRACHLORIDE = FLUIDS.register(
        "liquid_purified_titanium_tetrachloride",
        { properties ->
            properties
                // 1730: 純粋TiCl4の密度約1.73g/cm3、950: 精製後の低粘度設定
                .density(1730)
                .viscosity(950)
                .sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL)
                .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY)
        },
        { renderProperties ->
            // 0xFFFAF0B0: 精製四塩化チタンの淡黄色ティント（ARGB形式）
            renderProperties.tint(0xFFFAF0B0.toInt())
        }
    )

    // ADDED: 溶融炉で生成し、還元炉のクロール法還元剤として使用する溶融マグネシウム
    @Translation(ja = "溶融マグネシウム", en = "Molten Magnesium")
    val MOLTEN_MAGNESIUM = FLUIDS.register(
        "molten_magnesium",
        { properties ->
            properties
                // 1580: 溶融マグネシウムの実測密度約1.58g/cm3、1200: 溶融金属の粘度、923: 融点付近の温度(K)
                .density(1580)
                .viscosity(1200)
                .temperature(923)
                .sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL_LAVA)
                .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY_LAVA)
        },
        { renderProperties ->
            // 0xFFDCE4F0: 白熱した溶融マグネシウムの銀白色ティント（ARGB形式）
            renderProperties.tint(0xFFDCE4F0.toInt())
        }
    )

    // ADDED: 還元炉でのクロール法反応で副生し、回収工程へ送る溶融塩化マグネシウム
    @Translation(ja = "溶融塩化マグネシウム", en = "Molten Magnesium Chloride")
    val MOLTEN_MAGNESIUM_CHLORIDE = FLUIDS.register(
        "molten_magnesium_chloride",
        { properties ->
            properties
                // 1680: 溶融塩化マグネシウム(MgCl2)の密度約1.68g/cm3、1400: 溶融塩の粘度、987: 融点付近の温度(K)
                .density(1680)
                .viscosity(1400)
                .temperature(987)
                .sound(SoundActions.BUCKET_FILL, SoundEvents.BUCKET_FILL_LAVA)
                .sound(SoundActions.BUCKET_EMPTY, SoundEvents.BUCKET_EMPTY_LAVA)
        },
        { renderProperties ->
            // 0xFFE6EAD8: 溶融塩化マグネシウムの乳白色ティント（ARGB形式）
            renderProperties.tint(0xFFE6EAD8.toInt())
        }
    )

    fun register(bus: IEventBus) {
        FLUIDS.register(bus)
    }
}