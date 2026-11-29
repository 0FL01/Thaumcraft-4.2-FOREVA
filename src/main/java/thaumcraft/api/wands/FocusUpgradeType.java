package thaumcraft.api.wands;

import net.minecraft.util.ResourceLocation;
import net.minecraft.util.text.translation.I18n;
import net.minecraftforge.fml.common.registry.GameRegistry;
import net.minecraftforge.registries.IForgeRegistry;
import net.minecraftforge.registries.IForgeRegistryEntry;
import java.util.Objects;
import java.util.regex.Pattern;
import thaumcraft.api.aspects.Aspect;
import thaumcraft.api.aspects.AspectList;

/** A named definition. Construct during loading, register in RegistryEvent.Register<FocusUpgradeType>. */
public class FocusUpgradeType extends IForgeRegistryEntry.Impl<FocusUpgradeType> {
    private static final Pattern KEY_PATTERN = Pattern.compile("[a-z0-9_.-]+:[a-z0-9/._-]+");
    public final ResourceLocation icon;
    public final String name;
    public final String text;
    public final AspectList aspects;
    public static final FocusUpgradeType potency = new FocusUpgradeType(new ResourceLocation("thaumcraft:potency"), new ResourceLocation("thaumcraft", "textures/foci/potency.png"), "focus.upgrade.potency.name", "focus.upgrade.potency.text", new AspectList().add(Aspect.WEAPON, 1));
    public static final FocusUpgradeType frugal = new FocusUpgradeType(new ResourceLocation("thaumcraft:frugal"), new ResourceLocation("thaumcraft", "textures/foci/frugal.png"), "focus.upgrade.frugal.name", "focus.upgrade.frugal.text", new AspectList().add(Aspect.HUNGER, 1));
    public static final FocusUpgradeType treasure = new FocusUpgradeType(new ResourceLocation("thaumcraft:treasure"), new ResourceLocation("thaumcraft", "textures/foci/treasure.png"), "focus.upgrade.treasure.name", "focus.upgrade.treasure.text", new AspectList().add(Aspect.GREED, 1));
    public static final FocusUpgradeType enlarge = new FocusUpgradeType(new ResourceLocation("thaumcraft:enlarge"), new ResourceLocation("thaumcraft", "textures/foci/enlarge.png"), "focus.upgrade.enlarge.name", "focus.upgrade.enlarge.text", new AspectList().add(Aspect.TRAVEL, 1));
    public static final FocusUpgradeType alchemistsfire = new FocusUpgradeType(new ResourceLocation("thaumcraft:alchemistsfire"), new ResourceLocation("thaumcraft", "textures/foci/alchemistsfire.png"), "focus.upgrade.alchemistsfire.name", "focus.upgrade.alchemistsfire.text", new AspectList().add(Aspect.ENERGY, 1).add(Aspect.SLIME, 1));
    public static final FocusUpgradeType alchemistsfrost = new FocusUpgradeType(new ResourceLocation("thaumcraft:alchemistsfrost"), new ResourceLocation("thaumcraft", "textures/foci/alchemistsfrost.png"), "focus.upgrade.alchemistsfrost.name", "focus.upgrade.alchemistsfrost.text", new AspectList().add(Aspect.COLD, 1).add(Aspect.TRAP, 1));
    public static final FocusUpgradeType architect = new FocusUpgradeType(new ResourceLocation("thaumcraft:architect"), new ResourceLocation("thaumcraft", "textures/foci/architect.png"), "focus.upgrade.architect.name", "focus.upgrade.architect.text", new AspectList().add(Aspect.CRAFT, 1));
    public static final FocusUpgradeType extend = new FocusUpgradeType(new ResourceLocation("thaumcraft:extend"), new ResourceLocation("thaumcraft", "textures/foci/extend.png"), "focus.upgrade.extend.name", "focus.upgrade.extend.text", new AspectList().add(Aspect.EXCHANGE, 1));
    public static final FocusUpgradeType silktouch = new FocusUpgradeType(new ResourceLocation("thaumcraft:silktouch"), new ResourceLocation("thaumcraft", "textures/foci/silktouch.png"), "focus.upgrade.silktouch.name", "focus.upgrade.silktouch.text", new AspectList().add(Aspect.GREED, 1));

    public FocusUpgradeType(ResourceLocation key, ResourceLocation icon, String name, String text, AspectList aspects) {
        if (key == null || parseKey(key.toString()) == null) throw new IllegalArgumentException("Invalid focus upgrade key: " + key);
        this.setRegistryName(Objects.requireNonNull(key, "key"));
        this.icon = Objects.requireNonNull(icon, "icon");
        this.name = Objects.requireNonNull(name, "name");
        this.text = Objects.requireNonNull(text, "text");
        this.aspects = Objects.requireNonNull(aspects, "aspects");
        if (aspects.size() == 0) throw new IllegalArgumentException("Focus upgrade requires a positive vis cost: " + key);
        for (Aspect aspect : aspects.getAspects()) {
            if (aspects.getAmount(aspect) <= 0) throw new IllegalArgumentException("Non-positive focus upgrade cost: " + key);
        }
    }

    public static FocusUpgradeType get(ResourceLocation key) {
        if (key == null) return null;
        IForgeRegistry<FocusUpgradeType> registry = GameRegistry.findRegistry(FocusUpgradeType.class);
        return registry == null ? null : registry.getValue(key);
    }

    /** Canonical, explicitly namespaced wire/save keys only. No default namespace or case folding. */
    public static ResourceLocation parseKey(String value) {
        if (value == null || value.length() > 256 || !KEY_PATTERN.matcher(value).matches()) return null;
        return new ResourceLocation(value);
    }

    /** Only registered definitions explicitly advertised by this focus/rank may be selected. */
    public static FocusUpgradeType find(FocusUpgradeType[] options, ResourceLocation key) {
        FocusUpgradeType registered = get(key);
        if (registered != null && options != null) {
            for (FocusUpgradeType option : options) if (option == registered) return registered;
        }
        return null;
    }

    public String getLocalizedName() {
        return I18n.translateToLocal((String)this.name);
    }

    public String getLocalizedText() {
        return I18n.translateToLocal((String)this.text);
    }

}
