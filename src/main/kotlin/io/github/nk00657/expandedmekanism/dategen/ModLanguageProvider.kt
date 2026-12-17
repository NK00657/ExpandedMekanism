package io.github.nk00657.expandedmekanism.dategen

// ADDED: JEI用翻訳キーをDataGenで出力するためExpandedLangをインポート
import io.github.nk00657.expandedmekanism.ExpandedMekanism
import io.github.nk00657.expandedmekanism.common.ExpandedLang
// ADDED: 鉱石5種・スラリー翻訳の自動生成のためOreResourceとModSlurriesをインポート
import io.github.nk00657.expandedmekanism.common.resource.OreResource
import io.github.nk00657.expandedmekanism.registry.ModBlocks
import io.github.nk00657.expandedmekanism.registry.ModFluids
import io.github.nk00657.expandedmekanism.registry.ModGases
import io.github.nk00657.expandedmekanism.registry.ModItems
import io.github.nk00657.expandedmekanism.registry.ModSlurries
import net.minecraft.data.PackOutput
import net.minecraftforge.common.data.LanguageProvider
import net.minecraftforge.registries.ForgeRegistries

/**
 * 各Registryオブジェクトのフィールドに付与された @Translation アノテーションを読み取り、
 * en_us.json と ja_jp.json をそれぞれの言語で自動生成するプロバイダクラス。
 */
class ModLanguageProvider(
    output: PackOutput,
    locale: String
) : LanguageProvider(output, ExpandedMekanism.MOD_ID, locale) {

    // 出力対象が日本語（ja_jp）かどうかを判定するフラグ
    private val isJapanese: Boolean = locale == "ja_jp"

    override fun addTranslations() {
        // 【追加点】各レジストリクラスから、登録オブジェクトのインスタンスと @Translation の対応マップを収集
        val blockAnnotations = collectAnnotations(ModBlocks::class.java)
        val itemAnnotations = collectAnnotations(ModItems::class.java)
        val fluidAnnotations = collectAnnotations(ModFluids::class.java)
        val gasAnnotations = collectAnnotations(ModGases::class.java)

        // 1. クリエイティブタブの翻訳キー登録
        add("itemGroup.${ExpandedMekanism.MOD_ID}", "Expanded Mekanism")
        add("itemGroup.${ExpandedMekanism.MOD_ID}.main", "Expanded Mekanism")

        // 2. ブロックと説明文（Shift + N）の翻訳生成
        ModBlocks.BLOCKS.allBlocks.forEach { blockProvider ->
            // ADDED: OreResourceで一括登録したブロックは専用メソッド側で翻訳生成するためスキップ
            if (blockProvider in ModBlocks.ORE_RESOURCE_BLOCKS) return@forEach

            val block = blockProvider.block
            val path = ForgeRegistries.BLOCKS.getKey(block)?.path ?: return@forEach
            val defaultEn = toTitleCase(path)
            val annotation = blockAnnotations[blockProvider]

            // アノテーションがあればその言語の文字列を使い、無ければ自動英語名にフォールバック
            val blockName = if (isJapanese) {
                annotation?.ja?.ifEmpty { defaultEn } ?: defaultEn
            } else {
                annotation?.en?.ifEmpty { defaultEn } ?: defaultEn
            }
            add(block, blockName)

            // 説明文（description.expandedmekanism.xxx）の生成
            val defaultDescEn = "Description for $defaultEn"
            val descText = if (isJapanese) {
                annotation?.descJa?.ifEmpty { defaultDescEn } ?: defaultDescEn
            } else {
                annotation?.descEn?.ifEmpty { defaultDescEn } ?: defaultDescEn
            }
            add("description.${ExpandedMekanism.MOD_ID}.$path", descText)
        }

        // 3. 通常アイテム（石油コークス等）の翻訳生成
        ModItems.ITEMS.entries.forEach { itemRO ->
            // ADDED: OreResourceで一括登録したアイテムは専用メソッド側で翻訳生成するためスキップ
            if (itemRO in ModItems.ORE_RESOURCE_ITEMS) return@forEach

            val item = itemRO.get()
            val defaultEn = toTitleCase(itemRO.id.path)
            val annotation = itemAnnotations[itemRO]

            val itemName = if (isJapanese) {
                annotation?.ja?.ifEmpty { defaultEn } ?: defaultEn
            } else {
                annotation?.en?.ifEmpty { defaultEn } ?: defaultEn
            }
            add(item, itemName)
        }

        // 4. 流体・液体ブロック・バケツの翻訳生成
        ModFluids.FLUIDS.allFluids.forEach { fluidRO ->
            val fluidBlock = fluidRO.block
            val path = ForgeRegistries.BLOCKS.getKey(fluidBlock)?.path ?: return@forEach
            val defaultEn = toTitleCase(path)
            val annotation = fluidAnnotations[fluidRO]

            val fluidName = if (isJapanese) {
                annotation?.ja?.ifEmpty { defaultEn } ?: defaultEn
            } else {
                annotation?.en?.ifEmpty { defaultEn } ?: defaultEn
            }

            // バケツ名（日本語でbucketJaが未指定の場合は「{流体名}入りバケツ」を自動生成）
            val bucketName = if (isJapanese) {
                when {
                    annotation == null -> "$defaultEn Bucket"
                    annotation.bucketJa.isNotEmpty() -> annotation.bucketJa
                    else -> "${annotation.ja}入りバケツ"
                }
            } else {
                "${annotation?.en?.ifEmpty { defaultEn } ?: defaultEn} Bucket"
            }

            add(fluidBlock, fluidName)
            add("fluid.${ExpandedMekanism.MOD_ID}.$path", fluidName)
            add(fluidRO.bucket, bucketName)
        }

        // 5. ガスの翻訳生成
        gasAnnotations.forEach { (instance, annotation) ->
            // フィールドが GasRegistryObject 型であることを確認して取り出す
            val gasRO = instance as? mekanism.common.registration.impl.GasRegistryObject<*> ?: return@forEach
            val path = gasRO.internalRegistryName
            val defaultEn = toTitleCase(path)

            val gasName = if (isJapanese) {
                annotation.ja.ifEmpty { defaultEn }
            } else {
                annotation.en.ifEmpty { defaultEn }
            }
            // MekanismのGas翻訳キー規則（"gas.<modid>.<path>"）に合わせて登録
            add("gas.${ExpandedMekanism.MOD_ID}.$path", gasName)
        }

        // ADDED: JEIレシピカテゴリ上で表示するラベルの翻訳生成
        addJeiTranslations()

        // ADDED: AirDuct・AirVent用のモード表示および通知メッセージ翻訳生成
        addAirDuctTranslations()

        // ADDED: 不安定ガス属性（UnstableGasAttribute）のツールチップ用翻訳生成
        addUnstableGasTranslations()

        // ADDED: 真空アーク溶解炉GUI用の翻訳生成
        addVacuumGuiTranslations()

        // ADDED: 排気ベントGUI用の翻訳生成
        addAirVentGuiTranslations()

        // ADDED: 新鉱石5種（ブロック・アイテム・スラリー）の翻訳一括生成
        addOreTranslations()
    }

    /**
     * OreResource に定義された新鉱石5種（ブロック4種・アイテム8種・スラリー2種）の翻訳を一括登録する。
     */
    private fun addOreTranslations() {
        OreResource.entries.forEach { resource ->
            val ja = resource.jaName
            val en = resource.enName

            // 1. ブロック4種 + Shift+N説明文
            addOreBlockTranslation(ModBlocks.ORES.getValue(resource).block, "${ja}鉱石", "$en Ore")
            addOreBlockTranslation(ModBlocks.DEEPSLATE_ORES.getValue(resource).block, "深層${ja}鉱石", "Deepslate $en Ore")
            addOreBlockTranslation(ModBlocks.RAW_BLOCKS.getValue(resource).block, "${ja}の原石ブロック", "Block of Raw $en")
            addOreBlockTranslation(ModBlocks.STORAGE_BLOCKS.getValue(resource).block, "${ja}ブロック", "Block of $en")

            // 2. アイテム8種（Mekanism準拠の日本語・英語表記）
            add(ModItems.RAW_ORES.getValue(resource).get(), if (isJapanese) "${ja}の原石" else "Raw $en")
            add(ModItems.INGOTS.getValue(resource).get(), if (isJapanese) "${ja}インゴット" else "$en Ingot")
            add(ModItems.NUGGETS.getValue(resource).get(), if (isJapanese) "${ja}塊" else "$en Nugget")
            add(ModItems.DUSTS.getValue(resource).get(), if (isJapanese) "${ja}の粉" else "$en Dust")
            add(ModItems.DIRTY_DUSTS.getValue(resource).get(), if (isJapanese) "汚れた${ja}の粉" else "Dirty $en Dust")
            add(ModItems.CLUMPS.getValue(resource).get(), if (isJapanese) "${ja}の凝塊" else "$en Clump")
            add(ModItems.SHARDS.getValue(resource).get(), if (isJapanese) "${ja}の欠片" else "$en Shard")
            add(ModItems.CRYSTALS.getValue(resource).get(), if (isJapanese) "${ja}の結晶" else "$en Crystal")

            // 3. スラリー2種（Slurry.getDefaultTranslationKey() の slurry.<modid>.<path> 形式に準拠）
            val slurryRO = ModSlurries.ORE_SLURRIES.getValue(resource)
            add(slurryRO.dirtySlurry.translationKey, if (isJapanese) "汚れた${ja}の懸濁液" else "Dirty $en Slurry")
            add(slurryRO.cleanSlurry.translationKey, if (isJapanese) "純粋な${ja}の懸濁液" else "Clean $en Slurry")
        }
    }

    private fun addOreBlockTranslation(block: net.minecraft.world.level.block.Block, jaName: String, enName: String) {
        val path = ForgeRegistries.BLOCKS.getKey(block)?.path ?: return
        add(block, if (isJapanese) jaName else enName)
        add("description.${ExpandedMekanism.MOD_ID}.$path", if (isJapanese) jaName else enName)
    }

    /**
     * JEIレシピカテゴリ内で使用する補助テキスト（温度帯・消費熱量・処理時間・消費電力）を言語ごとに登録する。
     */
    private fun addJeiTranslations() {
        if (isJapanese) {
            add(ExpandedLang.JEI_TEMPERATURE_RANGE.translationKey, "必要温度: %1\$s 〜 %2\$s")
            add(ExpandedLang.JEI_TEMPERATURE_MIN.translationKey, "必要温度: %1\$s 以上")
            add(ExpandedLang.JEI_HEAT_CONSUMPTION.translationKey, "消費熱量: %1\$s")
            add(ExpandedLang.JEI_DURATION.translationKey, "所要時間: %1\$s tick (%2\$s秒)")
            add(ExpandedLang.JEI_ENERGY_USAGE.translationKey, "消費電力: %1\$s/t (計 %2\$s)")
            add(ExpandedLang.JEI_MAX_AIR.translationKey, "真空条件: 空気残量 %1\$s mB 以下")
            add(ExpandedLang.JEI_CATALYST_CHANCE.translationKey, "触媒消費率: %1\$s%%")
            add(ExpandedLang.JEI_CATALYST_NO_CONSUME.translationKey, "触媒: 消費なし")
        } else {
            add(ExpandedLang.JEI_TEMPERATURE_RANGE.translationKey, "Temp: %1\$s - %2\$s")
            add(ExpandedLang.JEI_TEMPERATURE_MIN.translationKey, "Min Temp: >= %1\$s")
            add(ExpandedLang.JEI_HEAT_CONSUMPTION.translationKey, "Heat: %1\$s")
            add(ExpandedLang.JEI_DURATION.translationKey, "Time: %1\$s ticks (%2\$ss)")
            add(ExpandedLang.JEI_ENERGY_USAGE.translationKey, "Energy: %1\$s/t (Total %2\$s)")
            add(ExpandedLang.JEI_MAX_AIR.translationKey, "Vacuum: Air <= %1\$s mB")
            add(ExpandedLang.JEI_CATALYST_CHANCE.translationKey, "Catalyst Consume: %1\$s%%")
            add(ExpandedLang.JEI_CATALYST_NO_CONSUME.translationKey, "Catalyst: Not Consumed")
        }
    }

    /**
     * AirDuctおよびAirVentの操作時に表示するモード名・アクションバーメッセージの翻訳を登録する。
     */
    private fun addAirDuctTranslations() {
        if (isJapanese) {
            add(ExpandedLang.AIR_DUCT_MODE_NORMAL.translationKey, "通常")
            add(ExpandedLang.AIR_DUCT_MODE_PULL.translationKey, "吸い出し (PULL)")
            add(ExpandedLang.AIR_DUCT_MODE_PUSH.translationKey, "押し出し (PUSH)")
            add(ExpandedLang.AIR_DUCT_MODE_NONE.translationKey, "遮断 (NONE)")
            add(ExpandedLang.AIR_DUCT_TOGGLE_MODE.translationKey, "空気ダクト [%1\$s]: %2\$s")
            add(ExpandedLang.AIR_DUCT_VIEW_INFO.translationKey, "空気ダクト [%1\$s]: %2\$s (%3\$s / %4\$s mB)")
            add(ExpandedLang.AIR_VENT_INFO.translationKey, "排気ベント 累計排気量: %1\$s mB")
        } else {
            add(ExpandedLang.AIR_DUCT_MODE_NORMAL.translationKey, "Normal")
            add(ExpandedLang.AIR_DUCT_MODE_PULL.translationKey, "Pull")
            add(ExpandedLang.AIR_DUCT_MODE_PUSH.translationKey, "Push")
            add(ExpandedLang.AIR_DUCT_MODE_NONE.translationKey, "None")
            add(ExpandedLang.AIR_DUCT_TOGGLE_MODE.translationKey, "Air Duct [%1\$s]: %2\$s")
            add(ExpandedLang.AIR_DUCT_VIEW_INFO.translationKey, "Air Duct [%1\$s]: %2\$s (%3\$s / %4\$s mB)")
            add(ExpandedLang.AIR_VENT_INFO.translationKey, "Air Vent Total Exhausted: %1\$s mB")
        }
    }

    /**
     * 不安定ガス（UnstableGasAttribute）のツールチップ用翻訳を登録する。
     */
    private fun addUnstableGasTranslations() {
        if (isJapanese) {
            add(ExpandedLang.CHEMICAL_ATTRIBUTE_UNSTABLE.translationKey, "不安定ガス: 最大 %1\$s/tick で分解（貯蔵率に比例）")
            add(ExpandedLang.CHEMICAL_ATTRIBUTE_UNSTABLE_BYPRODUCT.translationKey, "分解副産物: %1\$s")
            add(ExpandedLang.CHEMICAL_ATTRIBUTE_UNSTABLE_HEAT.translationKey, "分解廃熱: %1\$s")
        } else {
            add(ExpandedLang.CHEMICAL_ATTRIBUTE_UNSTABLE.translationKey, "Unstable: Decays up to %1\$s/tick by tank fill")
            add(ExpandedLang.CHEMICAL_ATTRIBUTE_UNSTABLE_BYPRODUCT.translationKey, "Decay Byproduct: %1\$s")
            add(ExpandedLang.CHEMICAL_ATTRIBUTE_UNSTABLE_HEAT.translationKey, "Decay Heat: %1\$s")
        }
    }


    /**
     * 真空アーク溶解炉のGUI表示用翻訳を登録する。
     */
    private fun addVacuumGuiTranslations() {
        if (isJapanese) {
            add(ExpandedLang.GUI_VACUUM_AIR.translationKey, "空気: %1\$s / <= %2\$s mB")
            add(ExpandedLang.GUI_VACUUM_STATUS_OK.translationKey, "状態: 真空OK")
            add(ExpandedLang.GUI_VACUUM_STATUS_HIGH.translationKey, "状態: 排気不足")
        } else {
            add(ExpandedLang.GUI_VACUUM_AIR.translationKey, "Air: %1\$s / <= %2\$s mB")
            add(ExpandedLang.GUI_VACUUM_STATUS_OK.translationKey, "Vacuum: OK")
            add(ExpandedLang.GUI_VACUUM_STATUS_HIGH.translationKey, "Vacuum: LOW")
        }
    }

    /**
     * 排気ベントのGUI表示用翻訳を登録する。
     */
    private fun addAirVentGuiTranslations() {
        if (isJapanese) {
            add("container.${ExpandedMekanism.MOD_ID}.air_vent", "排気ベント")
            add(ExpandedLang.GUI_AIR_VENT_STATUS_ACTIVE.translationKey, "状態: 稼働中")
            add(ExpandedLang.GUI_AIR_VENT_STATUS_NO_POWER.translationKey, "状態: 電力不足")
            add(ExpandedLang.GUI_AIR_VENT_STATUS_IDLE.translationKey, "状態: 待機中")
            add(ExpandedLang.GUI_AIR_VENT_EXHAUST_RATE.translationKey, "排気: %1\$s mB/t")
            add(ExpandedLang.GUI_AIR_VENT_ENERGY_USAGE.translationKey, "消費: %1\$s/t")
            add(ExpandedLang.GUI_AIR_VENT_AIR_STORED.translationKey, "空気: %1\$s / %2\$s mB")
            add(ExpandedLang.GUI_AIR_VENT_MAX_RATE.translationKey, "最大排気レート: %1\$s mB/t")
            add(ExpandedLang.GUI_AIR_VENT_TOTAL_EXHAUSTED.translationKey, "累計排気量: %1\$s mB")
        } else {
            add("container.${ExpandedMekanism.MOD_ID}.air_vent", "Air Vent")
            add(ExpandedLang.GUI_AIR_VENT_STATUS_ACTIVE.translationKey, "Status: Active")
            add(ExpandedLang.GUI_AIR_VENT_STATUS_NO_POWER.translationKey, "Status: No Power")
            add(ExpandedLang.GUI_AIR_VENT_STATUS_IDLE.translationKey, "Status: Idle")
            add(ExpandedLang.GUI_AIR_VENT_EXHAUST_RATE.translationKey, "Exhaust: %1\$s mB/t")
            add(ExpandedLang.GUI_AIR_VENT_ENERGY_USAGE.translationKey, "Power: %1\$s/t")
            add(ExpandedLang.GUI_AIR_VENT_AIR_STORED.translationKey, "Air: %1\$s / %2\$s mB")
            add(ExpandedLang.GUI_AIR_VENT_MAX_RATE.translationKey, "Max Exhaust Rate: %1\$s mB/t")
            add(ExpandedLang.GUI_AIR_VENT_TOTAL_EXHAUSTED.translationKey, "Total Exhausted: %1\$s mB")
        }
    }

    /**
     * 指定されたオブジェクトクラス（ModBlocks等）の全フィールドをリフレクションで走査し、
     * 「フィールドが保持しているRegistryObjectインスタンス」をキー、「@Translation」を値とするマップを返す関数。
     */
    private fun collectAnnotations(registryClass: Class<*>): Map<Any, Translation> {
        val map = mutableMapOf<Any, Translation>()
        for (field in registryClass.declaredFields) {
            val annotation = field.getAnnotation(Translation::class.java) ?: continue
            field.isAccessible = true
            // Kotlinの object のフィールドは static なので get(null) でインスタンスを取得できる
            val instance = field.get(null) ?: continue
            map[instance] = annotation
        }
        return map
    }

    /**
     * スネークケースの文字列（例: "crude_oil"）をスペース区切りのTitle Case（例: "Crude Oil"）に変換する関数。
     */
    private fun toTitleCase(registryPath: String): String {
        return registryPath.split("_")
            .filter { it.isNotEmpty() }
            .joinToString(" ") { word ->
                word.replaceFirstChar { char -> char.uppercaseChar() }
            }
    }
}
//by-GEMINI