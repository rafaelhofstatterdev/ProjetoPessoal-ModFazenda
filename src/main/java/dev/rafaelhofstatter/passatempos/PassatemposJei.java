package dev.rafaelhofstatter.passatempos;

import java.util.ArrayList;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;

@JeiPlugin
public final class PassatemposJei implements IModPlugin {
    @Override public Identifier getPluginUid() {
        return Identifier.fromNamespaceAndPath("passatempos", "sales");
    }

    @Override public void registerRecipes(IRecipeRegistration registration) {
        var seeds = Component.translatable("sales.passatempos.seeds");
        var rate = Component.translatable("sales.passatempos.rate");
        registration.addIngredientInfo(SeedShop.BOX.get(), rate,
            Component.translatable("sales.passatempos.raw"),
            Component.translatable("sales.passatempos.food"), seeds, Component.translatable("sales.passatempos.coffee"));
        var animal = Component.translatable("sales.passatempos.animal");
        registration.addIngredientInfo(SeedShop.BOX.get(), animal);
        for (var product : Livestock.products()) registration.addIngredientInfo(product, animal);
        for (var seed : SeedShop.seeds()) registration.addIngredientInfo(seed, rate, seeds);
        var foods = new ArrayList<Item>();
        foods.addAll(java.util.List.of(Items.WHEAT, Items.CARROT, Items.POTATO, Items.BEETROOT,
            Items.PUMPKIN, Garden.GROUND.get(), Garden.ROASTED_COFFEE.get(), Garden.BREW.get(),
            Garden.ESPRESSO.get(), Garden.LATTE.get(), Garden.MOCHA.get(), Garden.BEER.get(), Garden.ROASTED.get(), Garden.SALAD.get()));
        for (var crop : Garden.CROPS) foods.add(crop.produce().get());
        for (var food : foods) registration.addIngredientInfo(food,
            Component.translatable("sales.passatempos.lot", SalesBoxEntity.price(food.getDefaultInstance())));
    }
}
