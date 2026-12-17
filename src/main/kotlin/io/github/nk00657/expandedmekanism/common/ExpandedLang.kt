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
    JEI_ENERGY_USAGE("jei", "energy_usage"),
    // ADDED: 高温電解槽JEIカテゴリの触媒消費率表示用翻訳キー
    JEI_CATALYST_CHANCE("jei", "catalyst_chance"),
    JEI_CATALYST_NO_CONSUME("jei", "catalyst_no_consume"),
    // ADDED: AirDuct・AirVent用のモード表示および通知メッセージ翻訳キー
    AIR_DUCT_MODE_NORMAL("mode", "air_duct.normal"),
    AIR_DUCT_MODE_PULL("mode", "air_duct.pull"),
    AIR_DUCT_MODE_PUSH("mode", "air_duct.push"),
    AIR_DUCT_MODE_NONE("mode", "air_duct.none"),
    AIR_DUCT_TOGGLE_MODE("message", "air_duct.toggle_mode"),
    AIR_DUCT_VIEW_INFO("message", "air_duct.view_info"),
    AIR_VENT_INFO("message", "air_vent.info"),
    // ADDED: 不安定ガス（UnstableGasAttribute）のツールチップ表示用翻訳キー
    CHEMICAL_ATTRIBUTE_UNSTABLE("chemical_attribute", "unstable"),
    CHEMICAL_ATTRIBUTE_UNSTABLE_BYPRODUCT("chemical_attribute", "unstable.byproduct"),
    CHEMICAL_ATTRIBUTE_UNSTABLE_HEAT("chemical_attribute", "unstable.heat"),
    // ADDED: 真空アーク溶解炉のGUIおよびJEIカテゴリ用翻訳キー
    JEI_MAX_AIR("jei", "max_air"),
    GUI_VACUUM_AIR("gui", "vacuum.air"),
    GUI_VACUUM_STATUS_OK("gui", "vacuum.status_ok"),
    GUI_VACUUM_STATUS_HIGH("gui", "vacuum.status_high"),
    // ADDED: 排気ベントGUI用のステータス・排気レート・消費電力翻訳キー
    GUI_AIR_VENT_STATUS_ACTIVE("gui", "air_vent.status_active"),
    GUI_AIR_VENT_STATUS_NO_POWER("gui", "air_vent.status_no_power"),
    GUI_AIR_VENT_STATUS_IDLE("gui", "air_vent.status_idle"),
    GUI_AIR_VENT_EXHAUST_RATE("gui", "air_vent.exhaust_rate"),
    GUI_AIR_VENT_ENERGY_USAGE("gui", "air_vent.energy_usage"),
    GUI_AIR_VENT_AIR_STORED("gui", "air_vent.air_stored"),
    GUI_AIR_VENT_MAX_RATE("gui", "air_vent.max_rate"),
    GUI_AIR_VENT_TOTAL_EXHAUSTED("gui", "air_vent.total_exhausted");
    //DESCRIPTION_DISTILLATION_CONTROLLER("description","distillation_controller");


    private val key: String = Util.makeDescriptionId(type, ExpandedMekanism.rl(path))
    override fun getTranslationKey(): String = key
}