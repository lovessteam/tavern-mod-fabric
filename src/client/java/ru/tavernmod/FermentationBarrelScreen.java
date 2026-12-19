package ru.tavernmod;

import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

public final class FermentationBarrelScreen extends Screen {
    private static String status = "Загружаю состояние бочки...";
    private final BlockPos pos;
    public FermentationBarrelScreen(BlockPos pos) { super(Component.literal("Бочка брожения")); this.pos = pos.immutable(); }
    public static void receive(String message) {
        status = message;
        if (net.minecraft.client.Minecraft.getInstance().screen instanceof FermentationBarrelScreen s) { s.clearWidgets(); s.init(); }
    }
    private void send(String action) { ClientPlayNetworking.send(new TavernMenuRequest("barrel:" + pos.getX() + ":" + pos.getY() + ":" + pos.getZ() + ":" + action)); }
    @Override protected void init() {
        int x=width/2-140, y=height/2-90;
        addRenderableWidget(Button.builder(Component.literal("Виноград → красное вино (3)"),b->send("grapes")).bounds(x,y+30,280,22).build());
        addRenderableWidget(Button.builder(Component.literal("Ягоды → ягодное вино (3)"),b->send("berries")).bounds(x,y+56,280,22).build());
        addRenderableWidget(Button.builder(Component.literal("Яблоки → сидр (3)"),b->send("apple")).bounds(x,y+82,280,22).build());
        addRenderableWidget(Button.builder(Component.literal("Соты → медовуха (3)"),b->send("honey")).bounds(x,y+108,280,22).build());
        addRenderableWidget(Button.builder(Component.literal("Разлить в бутылку"),b->send("pour")).bounds(x,y+140,135,22).build());
        addRenderableWidget(Button.builder(Component.literal("Обновить"),b->send("status")).bounds(x+145,y+140,135,22).build());
        addRenderableWidget(Button.builder(Component.literal("Закрыть"),b->onClose()).bounds(x,y+168,280,20).build());
        send("status");
    }
    @Override public void extractRenderState(GuiGraphicsExtractor g,int mx,int my,float pt) {
        extractBackground(g,mx,my,pt);
        int x=width/2-150,y=height/2-100;
        g.fill(x,y,x+300,y+205,0xF01B2925); g.fill(x,y,x+300,y+3,0xFFD09A55);
        super.extractRenderState(g,mx,my,pt);
        g.centeredText(font,"БОЧКА БРОЖЕНИЯ",width/2,y+12,0xFFFFD58A);
        g.centeredText(font,status,width/2,y+24,0xFFFFFFFF);
    }
    @Override public boolean isPauseScreen(){return false;}
}
