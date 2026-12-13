package io.github.nk00657.expandedmekanism.common

import io.github.nk00657.expandedmekanism.ExpandedMekanism
import mekanism.api.text.ILangEntry
import net.minecraft.Util

enum class ExpandedLang(
    type: String,
    path: String
) : ILangEntry{
    DESCRIPTION_OIL_PUMPJACK("description", "oil_pumpjack"),
    DESCRIPTION_KEROSENE_HEATER("description", "kerosene_heater"),
    DESCRIPTION_WELL_CASING("description", "well_casing"),
    // ADDED: JEIレシピカテゴリ上の付随テキスト（温度・熱量・時間・消費電力）用の翻訳キー
    JEI_TEMPERATURE_RANGE("jei", "temperature_range"),
    JEI_TEMPERATURE_MIN("jei", "temperature_min"),
    JEI_HEAT_CONSUMPTION("jei", "heat_consumption"),
    JEI_DURATION("jei", "duration"),
    JEI_ENERGY_USAGE("jei", "energy_usage");
    //DESCRIPTION_DISTILLATION_CONTROLLER("description","distillation_controller");


    private val key: String = Util.makeDescriptionId(type, ExpandedMekanism.rl(path))
    override fun getTranslationKey(): String = key
}