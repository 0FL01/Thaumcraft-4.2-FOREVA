import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Arrays;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLPostInitializationEvent;

@Mod(modid="forevaaddonprobe", name="FOREVA Addon Probe", version="1", acceptableRemoteVersions="*",
     dependencies="required-after:thaumcraft;after:thaumictinkererreborn;after:forbiddenmagicreborn")
public final class ForevaAddonProbe {
    private static final String T="com.reborn.thaumictinkerer.";
    private static final String F="com.reborn.forbidden.";
    private static final String A="thaumcraft.api.";
    private static int failures;
    private static Class<?> cls(String name) throws Exception { return Class.forName(name); }
    private static Object field(Class<?> owner, Object instance, String name) throws Exception {
        return owner.getField(name).get(instance);
    }
    private static Object field(Object o, String name) throws Exception {
        return field(o.getClass(), o, name);
    }
    private static Object call(Object o, String n) throws Exception {
        return o.getClass().getMethod(n).invoke(o);
    }
    private static Object search(String key) throws Exception {
        return cls(A+"research.ResearchCategories").getMethod("getResearch",String.class).invoke(null,key);
    }
    private static void check(String name, boolean success) {
        if (!success) failures++;
        System.out.println("[FOREVA-ADDON-PROBE] "+ name + " " + (success?"PASS":"FAIL"));
    }
    @Mod.EventHandler
    public void test(FMLPostInitializationEvent e) throws Exception {
        if (Loader.isModLoaded("thaumictinkererreborn")) {
            research("ICHOR_POUCH", "ICHOR_CLOTH", "INFUSION_CRAFTING", T+"registry.ModItems", "ichorPouch", 9);
            research("FIRE_TERRA", "FIRE_AER", "CRUCIBLE_CRAFTING", null, null, -1);
            check("kami-awakening-retained", search("KAMI")!=null);
            souls();
        }
        if (Loader.isModLoaded("forbiddenmagicreborn")) {
            research("FOCUSBLINK", null, "INFUSION_CRAFTING", F+"registry.ModItems", "blinkFocus", 3);
            focus();
        }
        System.out.println("[FOREVA-ADDON-PROBE] failures=" + failures);
    }
    private static void research(String key,String parent,String pageType,String itemClass,String itemField,int instability) throws Exception {
        Object node=search(key);
        if(node==null) {check(key,false); return;}
        String[] parents=(String[])field(node,"parents");
        boolean ok=parent==null || (parents!=null && Arrays.asList(parents).contains(parent));
        Object[] pages=(Object[])call(node,"getPages");
        boolean found=false;
        for(Object page: pages) {
            if(!pageType.equals(field(page,"type").toString())) continue;
            if(itemClass==null) {found=true; break;}
            Object recipe=field(page,"recipe");
            Object output=call(recipe,"getRecipeOutput");
            found=call(output,"func_77973_b")==field(cls(itemClass), null, itemField)
                    && Integer.valueOf(instability).equals(call(recipe,"getInstability"));
            if(found) break;
        }
        check(key,ok && found);
    }
    private static void souls() throws Exception {
        Class<?> aspect=cls(A+"aspects.Aspect"), stack=cls("net.minecraft.item.ItemStack"),
                 soul=cls(T+"items.ItemMobAspect");
        Object air=field(aspect,null,"AIR"), fire=field(aspect,null,"FIRE");
        Method make=soul.getMethod("fromAspect",aspect,int.class);
        Object a=make.invoke(null,air,0), f=make.invoke(null,fire,0);
        Method get=cls(A+"ThaumcraftApiHelper").getMethod("getObjectAspects",stack);
        Method amount=cls(A+"aspects.AspectList").getMethod("getAmount",aspect);
        Object aa=get.invoke(null,a), ff=get.invoke(null,f);
        Object[] values={amount.invoke(aa,air),amount.invoke(aa,fire),amount.invoke(ff,air),amount.invoke(ff,fire)};
        System.out.println("[FOREVA-ADDON-PROBE] souls AIR[air,fire],FIRE[air,fire]="+Arrays.toString(values));
        check("separate-nbt-soul-tags",Arrays.equals(values,new Object[]{8,0,0,8}));
    }
    private static void focus() throws Exception {
        thaumcraft.api.wands.ItemFocusBasic blink=(thaumcraft.api.wands.ItemFocusBasic)
                field(cls(F+"registry.ModItems"),null,"blinkFocus");
        for(String upgrade:new String[]{"hellfire","pandemonium"}) {
            net.minecraft.util.ResourceLocation k=new net.minecraft.util.ResourceLocation("forbiddenmagicreborn",upgrade);
            thaumcraft.api.wands.FocusUpgradeType definition=thaumcraft.api.wands.FocusUpgradeType.get(k);
            net.minecraft.item.ItemStack original=new net.minecraft.item.ItemStack(blink);
            boolean applied=blink.applyUpgrade(original,definition,2);
            net.minecraft.nbt.NBTTagCompound data=original.writeToNBT(new net.minecraft.nbt.NBTTagCompound());
            net.minecraft.item.ItemStack loaded=new net.minecraft.item.ItemStack(data);
            check(upgrade+"-nbt-roundtrip",applied && k.equals(blink.getAppliedUpgrades(loaded)[1])
                    && blink.getUpgradeLevel(loaded,definition)==1);
        }
    }
}
