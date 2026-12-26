package ru.tavernmod;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.*;
import net.minecraft.core.registries.*;
import net.minecraft.resources.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.Consumables;
import net.minecraft.world.item.consume_effects.ApplyStatusEffectsConsumeEffect;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.effect.*;
import java.util.*;
public final class Specials implements ModInitializer {
 static final Map<String,Item> menu=new LinkedHashMap<>();
 static void add(String name,Holder<MobEffect> effect,int seconds){
  var id=Identifier.fromNamespaceAndPath("tavern",name);
  var key=ResourceKey.create(Registries.ITEM,id);
  var food=new FoodProperties.Builder().nutrition(2).saturationModifier(.25f).alwaysEdible().build();
  var use=Consumables.defaultDrink().onConsume(new ApplyStatusEffectsConsumeEffect(new MobEffectInstance(effect,seconds*20))).build();
  var item=new Item(new Item.Properties().setId(key).stacksTo(16).food(food,use).usingConvertsTo(Items.GLASS_BOTTLE));
  menu.put(name,Registry.register(BuiltInRegistries.ITEM,id,item));
 }
 public void onInitialize(){
  add("absinthe",MobEffects.NIGHT_VISION,60);
  add("tequila",MobEffects.HASTE,40);
  add("cognac",MobEffects.RESISTANCE,20);
  add("champagne",MobEffects.SLOW_FALLING,25);
  add("mulled_wine",MobEffects.FIRE_RESISTANCE,30);
  add("cherry_beer",MobEffects.REGENERATION,6);
  add("strawberry_lemonade",MobEffects.SPEED,45);
  CreativeModeTabEvents.modifyOutputEvent(ResourceKey.create(Registries.CREATIVE_MODE_TAB,Identifier.fromNamespaceAndPath("tavern","tavern"))).register(out->menu.values().forEach(item->out.accept(item)));
 }
}

